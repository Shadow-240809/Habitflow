package com.habitflow.app.data.backup

import android.content.Context
import android.net.Uri
import com.habitflow.app.data.StreakCalculator
import com.habitflow.app.data.db.CompletionEntity
import com.habitflow.app.data.db.HabitEntity
import com.habitflow.app.data.db.HabitIntervalType
import com.habitflow.app.data.db.HabitKind
import com.habitflow.app.data.db.HabitNoteEntity
import com.habitflow.app.ui.theme.SEED_COLOR_PRESETS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.io.ByteArrayInputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipInputStream

/**
 * Offline multi-format importer supporting CSV (long & matrix formats), Loop Habit Tracker
 * ZIP/CSV exports, HabitKit JSON, and HabitBull CSV files without any network access.
 */
object HabitDataImporter {

    data class ImportResult(
        val habits: List<HabitEntity>,
        val completions: List<CompletionEntity>,
        val notes: List<HabitNoteEntity>,
        val sourceLabel: String,
        val skippedEntries: Int
    )

    private data class DraftHabit(
        val id: String = UUID.randomUUID().toString(),
        val name: String,
        val colorArgb: Long,
        val description: String = "",
        val kind: HabitKind = HabitKind.POSITIVE,
        val target: Double = 1.0,
        val unit: String = "",
        val interval: HabitIntervalType = HabitIntervalType.DAILY,
        val frequency: Int = 7,
        val isArchived: Boolean = false,
        val dayAmounts: MutableMap<String, Double> = mutableMapOf(),
        val dayNotes: MutableMap<String, String> = mutableMapOf()
    )

    suspend fun importFromUri(context: Context, uri: Uri): Result<ImportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalArgumentException("Could not open selected import file.")
            if (bytes.size > 15 * 1024 * 1024) {
                throw IllegalArgumentException("Import file is larger than the 15 MB safety limit.")
            }
            parseBytes(bytes)
        }
    }

    fun parseBytes(bytes: ByteArray): ImportResult {
        if (bytes.size >= 16 && bytes.copyOfRange(0, 16).decodeToString().startsWith("SQLite format 3")) {
            throw IllegalArgumentException("SQLite database files cannot be imported directly. Export as CSV/JSON first.")
        }

        // 1. Check ZIP (Loop Habit Tracker CSV export zip)
        if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
            parseLoopZip(bytes)?.let { return it }
            throw IllegalArgumentException("ZIP file does not contain recognized Habits.csv / Checkmarks.csv.")
        }

        val text = bytes.toString(Charsets.UTF_8).trimStart('\uFEFF').trim()
        if (text.isEmpty()) throw IllegalArgumentException("Selected file is empty.")

        // 2. JSON formats (HabitKit JSON / JSON array)
        if (text.startsWith("{") || text.startsWith("[")) {
            parseJsonImport(text)?.let { return it }
        }

        // 3. CSV / TSV
        val delimiter = detectDelimiter(text)
        val rows = parseCsvRows(text, delimiter).filter { row -> row.any { it.isNotBlank() } }
        if (rows.size < 2) {
            throw IllegalArgumentException("File has too few rows. Expected a CSV with header and data rows.")
        }

        val header = rows.first().map { it.trim() }
        val lowerHeader = header.map { it.lowercase(Locale.US) }

        if ("habitname" in lowerHeader && "date" in lowerHeader) {
            return parseLongCsv(header, lowerHeader, rows.drop(1), "HabitBull CSV")
        }
        val habitIdx = indexOfAny(lowerHeader, listOf("habit", "name", "habitname", "title"))
        val dateIdx = indexOfAny(lowerHeader, listOf("date", "day", "fecha", "timestamp"))
        if (habitIdx != null && dateIdx != null && habitIdx != dateIdx) {
            return parseLongCsv(header, lowerHeader, rows.drop(1), "CSV")
        }

        return parseMatrixCsv(header, rows.drop(1), "Matrix CSV")
    }

    private fun parseLoopZip(bytes: ByteArray): ImportResult? {
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.lowercase(Locale.US).endsWith(".csv")) {
                    entries[entry.name.lowercase(Locale.US)] = zis.readBytes().toString(Charsets.UTF_8)
                }
                entry = zis.nextEntry
            }
        }
        if (entries.isEmpty()) return null

        val habitsCsv = entries.entries.firstOrNull { it.key.endsWith("habits.csv") }?.value
        val checkmarksCsv = entries.entries.firstOrNull { it.key.endsWith("checkmarks.csv") }?.value

        if (habitsCsv != null && checkmarksCsv != null) {
            val habitRows = parseCsvRows(habitsCsv, ',').filter { r -> r.any { it.isNotBlank() } }
            val checkRows = parseCsvRows(checkmarksCsv, ',').filter { r -> r.any { it.isNotBlank() } }
            if (habitRows.size >= 2 && checkRows.size >= 2) {
                val hHead = habitRows.first().map { it.trim().lowercase(Locale.US) }
                val nameCol = indexOfAny(hHead, listOf("name", "habit", "title")) ?: 1
                val descCol = indexOfAny(hHead, listOf("question", "description"))
                val targetCol = indexOfAny(hHead, listOf("target value", "target"))
                val unitCol = indexOfAny(hHead, listOf("unit"))
                val archivedCol = indexOfAny(hHead, listOf("archived"))

                val drafts = linkedMapOf<String, DraftHabit>()
                habitRows.drop(1).forEachIndexed { idx, r ->
                    val name = r.getOrNull(nameCol)?.trim().orEmpty()
                    if (name.isEmpty()) return@forEachIndexed
                    val target = targetCol?.let { r.getOrNull(it)?.trim()?.toDoubleOrNull() } ?: 1.0
                    val unit = unitCol?.let { r.getOrNull(it)?.trim() }.orEmpty()
                    val isQuant = unit.isNotEmpty() || target > 1.0
                    drafts[name.lowercase(Locale.US)] = DraftHabit(
                        name = name,
                        colorArgb = SEED_COLOR_PRESETS[idx % SEED_COLOR_PRESETS.size].argb,
                        description = descCol?.let { r.getOrNull(it)?.trim() }.orEmpty(),
                        kind = if (isQuant) HabitKind.QUANTITATIVE else HabitKind.POSITIVE,
                        target = if (isQuant) target.coerceAtLeast(1.0) else 1.0,
                        unit = unit,
                        isArchived = archivedCol?.let { r.getOrNull(it)?.trim()?.equals("true", true) } == true
                    )
                }

                // Matrix checkmarks.csv OR long checkmarks.csv
                val cHead = checkRows.first().map { it.trim() }
                var skipped = 0
                checkRows.drop(1).forEach { row ->
                    val date = normalizeDateString(row.getOrNull(0).orEmpty())
                    if (date == null) {
                        skipped++
                        return@forEach
                    }
                    for (col in 1 until minOf(cHead.size, row.size)) {
                        val habitName = cHead[col].trim()
                        val rawVal = row[col].trim().toDoubleOrNull() ?: 0.0
                        val draft = drafts[habitName.lowercase(Locale.US)]
                        if (draft != null && rawVal > 0.0) {
                            val normalized = if (rawVal >= 1000.0 && draft.kind == HabitKind.QUANTITATIVE) rawVal / 1000.0 else if (draft.kind == HabitKind.QUANTITATIVE) rawVal else 1.0
                            draft.dayAmounts[date] = maxOf(draft.dayAmounts[date] ?: 0.0, normalized)
                        }
                    }
                }
                return finalizeImport(drafts.values.toList(), "Loop Habit Tracker", skipped)
            }
        }

        // Fall back to first CSV inside ZIP
        val firstCsv = entries.values.first()
        return parseBytes(firstCsv.toByteArray(Charsets.UTF_8))
    }

    private fun parseJsonImport(rawText: String): ImportResult? {
        return runCatching {
            val element = Json.parseToJsonElement(rawText)
            when (element) {
                is JsonObject -> {
                    val habitsArr = element["habits"] as? JsonArray ?: return null
                    parseJsonHabitArray(habitsArr, "JSON Import")
                }
                is JsonArray -> parseJsonHabitArray(element, "JSON List")
                else -> null
            }
        }.getOrNull()
    }

    private fun parseJsonHabitArray(habitsArr: JsonArray, sourceLabel: String): ImportResult? {
        val drafts = mutableListOf<DraftHabit>()
        var skipped = 0
        habitsArr.forEachIndexed { idx, entry ->
            val obj = entry as? JsonObject ?: return@forEachIndexed
            val name = ((obj["name"] as? JsonPrimitive)?.contentOrNull
                ?: (obj["title"] as? JsonPrimitive)?.contentOrNull
                ?: "").trim()
            if (name.isEmpty()) return@forEachIndexed
            val description = (obj["description"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val draft = DraftHabit(
                name = name,
                colorArgb = SEED_COLOR_PRESETS[idx % SEED_COLOR_PRESETS.size].argb,
                description = description
            )
            val compArr = (obj["completions"] as? JsonArray) ?: (obj["dates"] as? JsonArray)
            compArr?.forEach { item ->
                val rawDate = when (item) {
                    is JsonPrimitive -> item.contentOrNull
                    is JsonObject -> ((item["date"] as? JsonPrimitive)?.contentOrNull
                        ?: (item["dateString"] as? JsonPrimitive)?.contentOrNull)
                    else -> null
                }.orEmpty()
                val dateStr = normalizeDateString(rawDate)
                if (dateStr != null) draft.dayAmounts[dateStr] = 1.0 else skipped++
            }
            drafts.add(draft)
        }
        return if (drafts.isNotEmpty()) finalizeImport(drafts, sourceLabel, skipped) else null
    }

    private fun parseLongCsv(
        header: List<String>,
        lower: List<String>,
        rows: List<List<String>>,
        source: String
    ): ImportResult {
        val habitIdx = indexOfAny(lower, listOf("habitname", "habit", "name", "title")) ?: 0
        val dateIdx = indexOfAny(lower, listOf("date", "day", "fecha", "timestamp")) ?: 1
        val countIdx = indexOfAny(lower, listOf("value", "count", "amount", "status", "completed"))
        val noteIdx = indexOfAny(lower, listOf("note", "notes", "comment"))

        val map = linkedMapOf<String, DraftHabit>()
        var skipped = 0
        rows.forEach { row ->
            val hName = row.getOrNull(habitIdx)?.trim().orEmpty()
            val dRaw = row.getOrNull(dateIdx)?.trim().orEmpty()
            val normDate = normalizeDateString(dRaw)
            if (hName.isEmpty() || normDate == null) {
                skipped++
                return@forEach
            }
            val rawStatus = countIdx?.let { row.getOrNull(it)?.trim() }.orEmpty().lowercase(Locale.US)
            val isCompleted = when {
                rawStatus.isEmpty() -> true
                rawStatus in setOf("0", "false", "no", "skip", "missed", "fail") -> false
                rawStatus in setOf("true", "yes", "done", "completed", "checked") -> true
                else -> (rawStatus.toDoubleOrNull() ?: 1.0) > 0.0
            }
            val amt = rawStatus.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0
            val draft = map.getOrPut(hName.lowercase(Locale.US)) {
                DraftHabit(
                    name = hName,
                    colorArgb = SEED_COLOR_PRESETS[map.size % SEED_COLOR_PRESETS.size].argb
                )
            }
            if (isCompleted) {
                draft.dayAmounts[normDate] = maxOf(draft.dayAmounts[normDate] ?: 0.0, amt)
            }
            val noteText = noteIdx?.let { row.getOrNull(it)?.trim() }.orEmpty()
            if (noteText.isNotEmpty()) {
                draft.dayNotes[normDate] = noteText
            }
        }
        return finalizeImport(map.values.toList(), source, skipped)
    }

    private fun parseMatrixCsv(
        header: List<String>,
        rows: List<List<String>>,
        source: String
    ): ImportResult {
        val drafts = (1 until header.size).mapNotNull { col ->
            val title = header[col].trim()
            if (title.isEmpty()) null else col to DraftHabit(
                name = title,
                colorArgb = SEED_COLOR_PRESETS[(col - 1) % SEED_COLOR_PRESETS.size].argb
            )
        }.toMap()
        if (drafts.isEmpty()) throw IllegalArgumentException("No habit columns found in CSV header.")

        var skipped = 0
        rows.forEach { row ->
            val date = normalizeDateString(row.getOrNull(0).orEmpty())
            if (date == null) {
                skipped++
                return@forEach
            }
            drafts.forEach { (col, draft) ->
                val raw = row.getOrNull(col)?.trim().orEmpty().lowercase(Locale.US)
                if (raw.isEmpty() || raw in setOf("0", "false", "no", "-")) return@forEach
                val amount = raw.toDoubleOrNull()?.takeIf { it > 0.0 }
                    ?: if (raw in setOf("true", "yes", "x", "done", "✓")) 1.0 else null
                if (amount != null) {
                    draft.dayAmounts[date] = maxOf(draft.dayAmounts[date] ?: 0.0, amount)
                }
            }
        }
        return finalizeImport(drafts.values.toList(), source, skipped)
    }

    private fun finalizeImport(
        drafts: List<DraftHabit>,
        sourceLabel: String,
        skipped: Int
    ): ImportResult {
        val habits = mutableListOf<HabitEntity>()
        val completions = mutableListOf<CompletionEntity>()
        val notes = mutableListOf<HabitNoteEntity>()
        val now = System.currentTimeMillis()

        drafts.forEachIndexed { idx, draft ->
            habits += HabitEntity(
                id = draft.id,
                title = draft.name,
                colorArgb = draft.colorArgb,
                frequencyPerWeek = draft.frequency.coerceIn(1, 7),
                sortOrder = idx,
                createdAt = now,
                description = draft.description,
                habitKind = draft.kind.name,
                intervalType = draft.interval.name,
                perDayTarget = draft.target,
                unitLabel = draft.unit,
                isArchived = draft.isArchived
            )
            draft.dayAmounts.forEach { (date, amount) ->
                completions += CompletionEntity(
                    habitId = draft.id,
                    dateString = date,
                    amount = amount,
                    loggedAtMillis = now
                )
            }
            draft.dayNotes.forEach { (date, text) ->
                notes += HabitNoteEntity(
                    habitId = draft.id,
                    dateString = date,
                    type = "NOTE",
                    text = text,
                    createdAt = now
                )
            }
        }
        return ImportResult(
            habits = habits,
            completions = completions,
            notes = notes,
            sourceLabel = sourceLabel,
            skippedEntries = skipped
        )
    }

    private fun normalizeDateString(raw: String): String? {
        val clean = raw.trim().substringBefore("T").substringBefore(" ")
        if (clean.isEmpty()) return null
        if (Regex("""^\d{4}-\d{2}-\d{2}$""").matches(clean) && StreakCalculator.toEpochDay(clean) != null) {
            return clean
        }
        // Check epoch millis or seconds
        clean.toLongOrNull()?.let { num ->
            val millis = if (num < 10_000_000_000L) num * 1000L else num
            if (millis > 0L) return StreakCalculator.dateStringFromMillis(millis)
        }
        // Check DD-MM-YYYY / DD/MM/YYYY / MM/DD/YYYY / YYYY/MM/DD
        val formats = listOf("dd-MM-yyyy", "dd/MM/yyyy", "MM/dd/yyyy", "yyyy/MM/dd", "MM-dd-yyyy")
        for (pattern in formats) {
            val sdf = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
            val parsed = runCatching { sdf.parse(clean) }.getOrNull()
            if (parsed != null) {
                return StreakCalculator.dateStringFromMillis(parsed.time)
            }
        }
        return null
    }

    private fun indexOfAny(header: List<String>, candidates: List<String>): Int? =
        candidates.firstNotNullOfOrNull { c -> header.indexOf(c).takeIf { it >= 0 } }

    private fun detectDelimiter(sample: String): Char {
        val firstLine = sample.lineSequence().firstOrNull().orEmpty()
        val commas = firstLine.count { it == ',' }
        val semis = firstLine.count { it == ';' }
        val tabs = firstLine.count { it == '\t' }
        return when {
            tabs >= commas && tabs >= semis && tabs > 0 -> '\t'
            semis > commas -> ';'
            else -> ','
        }
    }

    private fun parseCsvRows(text: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            cell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        cell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == delimiter -> {
                    currentRow.add(cell.toString())
                    cell.setLength(0)
                }
                ch == '\n' || ch == '\r' -> {
                    if (ch == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    currentRow.add(cell.toString())
                    rows.add(currentRow)
                    currentRow = mutableListOf()
                    cell.setLength(0)
                }
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString())
            rows.add(currentRow)
        }
        return rows
    }
}

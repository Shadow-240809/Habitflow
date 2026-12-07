package com.habitflow.app.ui.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.habitflow.app.R
import com.habitflow.app.ui.theme.WallpaperConfig
import com.habitflow.app.ui.theme.WallpaperSourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Immutable
data class CuratedArtWallpaper(
    val id: String,
    val name: String,
    val mood: String,
    @DrawableRes val drawableRes: Int,
    val accentSeedArgb: Long
)

@Immutable
data class MeshGradientWallpaper(
    val id: String,
    val name: String,
    val lightColors: List<Color>,
    val darkColors: List<Color>,
    val accentSeedArgb: Long
)

@Immutable
data class GeometricPatternWallpaper(
    val id: String,
    val name: String,
    val lightBase: Color,
    val lightAccent: Color,
    val darkBase: Color,
    val darkAccent: Color,
    val accentSeedArgb: Long
)

@Immutable
data class SolidToneWallpaper(
    val id: String,
    val name: String,
    val argb: Long,
    val accentSeedArgb: Long
)

data class ImportedWallpaper(
    val filePath: String,
    val extractedSeedArgb: Long
)

object WallpaperCatalog {

    val curatedArt: List<CuratedArtWallpaper> = listOf(
        CuratedArtWallpaper(
            id = "alpine_mist",
            name = "Alpine Mist",
            mood = "Dawn Indigo",
            drawableRes = R.drawable.img_wallpaper_alpine_mist_1796568482781,
            accentSeedArgb = 0xFF3B4CCAL
        ),
        CuratedArtWallpaper(
            id = "botanical_canopy",
            name = "Botanical Canopy",
            mood = "Morning Sage",
            drawableRes = R.drawable.img_wallpaper_botanical_canopy_1796568483533,
            accentSeedArgb = 0xFF1E7B56L
        ),
        CuratedArtWallpaper(
            id = "terracotta_dunes",
            name = "Terracotta Dunes",
            mood = "Golden Dusk",
            drawableRes = R.drawable.img_wallpaper_terracotta_dunes_1796568483287,
            accentSeedArgb = 0xFFA65233L
        ),
        CuratedArtWallpaper(
            id = "midnight_silk",
            name = "Midnight Silk",
            mood = "Nocturnal Cobalt",
            drawableRes = R.drawable.img_wallpaper_midnight_silk_1796568483652,
            accentSeedArgb = 0xFF4B47B8L
        )
    )

    val meshGradients: List<MeshGradientWallpaper> = listOf(
        MeshGradientWallpaper(
            id = "mesh_aurora",
            name = "Nordic Aurora",
            lightColors = listOf(Color(0xFFEEF2FF), Color(0xFFC7D2FE), Color(0xFFB5E8DF), Color(0xFFE0D4FC)),
            darkColors = listOf(Color(0xFF0B1020), Color(0xFF1E2D5C), Color(0xFF123D42), Color(0xFF2B1F54)),
            accentSeedArgb = 0xFF3B4CCAL
        ),
        MeshGradientWallpaper(
            id = "mesh_dawn",
            name = "Warm Dawn",
            lightColors = listOf(Color(0xFFFFF5EE), Color(0xFFFCD8C0), Color(0xFFF3C6D3), Color(0xFFFDE8B8)),
            darkColors = listOf(Color(0xFF1C1210), Color(0xFF4A251B), Color(0xFF421D32), Color(0xFF473014)),
            accentSeedArgb = 0xFFA65233L
        ),
        MeshGradientWallpaper(
            id = "mesh_sage",
            name = "Botanical Mist",
            lightColors = listOf(Color(0xFFF1F7F4), Color(0xFFC5E5D6), Color(0xFFD6E5F3), Color(0xFFE2ECD5)),
            darkColors = listOf(Color(0xFF0C1713), Color(0xFF173D2F), Color(0xFF172C3D), Color(0xFF24381E)),
            accentSeedArgb = 0xFF1E7B56L
        ),
        MeshGradientWallpaper(
            id = "mesh_ocean",
            name = "Deep Tide",
            lightColors = listOf(Color(0xFFEDF6FA), Color(0xFFB7DFF0), Color(0xFFC4D7F5), Color(0xFFB8EAE2)),
            darkColors = listOf(Color(0xFF07131C), Color(0xFF0F3B52), Color(0xFF162C54), Color(0xFF0C3D3D)),
            accentSeedArgb = 0xFF1F6E9CL
        ),
        MeshGradientWallpaper(
            id = "mesh_velvet",
            name = "Plum Velvet",
            lightColors = listOf(Color(0xFFF8F1F7), Color(0xFFE8C6DF), Color(0xFFD5CCF2), Color(0xFFF2D2C9)),
            darkColors = listOf(Color(0xFF170D17), Color(0xFF451C3A), Color(0xFF2B2052), Color(0xFF422126)),
            accentSeedArgb = 0xFF8C3B68L
        ),
        MeshGradientWallpaper(
            id = "mesh_graphite",
            name = "Studio Slate",
            lightColors = listOf(Color(0xFFF2F4F7), Color(0xFFD5DCE6), Color(0xFFE1E5EE), Color(0xFFC8D4E0)),
            darkColors = listOf(Color(0xFF0E1116), Color(0xFF232C3B), Color(0xFF1C2029), Color(0xFF2A3442)),
            accentSeedArgb = 0xFF425263L
        )
    )

    val geometricPatterns: List<GeometricPatternWallpaper> = listOf(
        GeometricPatternWallpaper(
            id = "pattern_topo",
            name = "Topographic",
            lightBase = Color(0xFFF4F6FA),
            lightAccent = Color(0xFF3B4CCA),
            darkBase = Color(0xFF0F131C),
            darkAccent = Color(0xFF8CA4FF),
            accentSeedArgb = 0xFF3B4CCAL
        ),
        GeometricPatternWallpaper(
            id = "pattern_dots",
            name = "Dot Matrix",
            lightBase = Color(0xFFF5F7F5),
            lightAccent = Color(0xFF1E7B56),
            darkBase = Color(0xFF0E1512),
            darkAccent = Color(0xFF7AD6AE),
            accentSeedArgb = 0xFF1E7B56L
        ),
        GeometricPatternWallpaper(
            id = "pattern_iso",
            name = "Isometric Grid",
            lightBase = Color(0xFFF6F4FA),
            lightAccent = Color(0xFF6B4EC4),
            darkBase = Color(0xFF13101D),
            darkAccent = Color(0xFFBBA4FF),
            accentSeedArgb = 0xFF6B4EC4L
        ),
        GeometricPatternWallpaper(
            id = "pattern_ripples",
            name = "Ripples",
            lightBase = Color(0xFFF0F7FA),
            lightAccent = Color(0xFF006874),
            darkBase = Color(0xFF091519),
            darkAccent = Color(0xFF6BD8E8),
            accentSeedArgb = 0xFF006874L
        ),
        GeometricPatternWallpaper(
            id = "pattern_ribbons",
            name = "Silk Ribbons",
            lightBase = Color(0xFFFAF4F0),
            lightAccent = Color(0xFFA65233),
            darkBase = Color(0xFF1A120F),
            darkAccent = Color(0xFFF2AA8B),
            accentSeedArgb = 0xFFA65233L
        )
    )

    val solidTones: List<SolidToneWallpaper> = listOf(
        SolidToneWallpaper("solid_porcelain", "Porcelain", 0xFFF4F3EF, 0xFF425263L),
        SolidToneWallpaper("solid_linen", "Warm Linen", 0xFFF3EAE0, 0xFFA66316L),
        SolidToneWallpaper("solid_mist_sage", "Mist Sage", 0xFFE6EFEA, 0xFF1E7B56L),
        SolidToneWallpaper("solid_cool_fog", "Cool Fog", 0xFFE8EEF7, 0xFF3B4CCAL),
        SolidToneWallpaper("solid_slate_ink", "Slate Ink", 0xFF1D2633, 0xFF425263L),
        SolidToneWallpaper("solid_midnight", "Midnight Indigo", 0xFF12182B, 0xFF3B4CCAL),
        SolidToneWallpaper("solid_deep_pine", "Deep Pine", 0xFF12241E, 0xFF1E7B56L),
        SolidToneWallpaper("solid_obsidian", "Obsidian", 0xFF111216, 0xFF6B4EC4L)
    )

    fun findArt(id: String): CuratedArtWallpaper =
        curatedArt.firstOrNull { it.id == id } ?: curatedArt.first()

    fun findMesh(id: String): MeshGradientWallpaper =
        meshGradients.firstOrNull { it.id == id } ?: meshGradients.first()

    fun findPattern(id: String): GeometricPatternWallpaper =
        geometricPatterns.firstOrNull { it.id == id } ?: geometricPatterns.first()

    fun findSolid(id: String): SolidToneWallpaper =
        solidTones.firstOrNull { it.id == id } ?: solidTones.first()
}

object WallpaperStorage {
    private const val WALLPAPER_DIR = "wallpapers"
    private const val MAX_DIMENSION_PX = 1440

    /**
     * Copies and downsamples a user-selected Photo Picker URI into app-private storage so no
     * broad storage permission or fragile temporary URI grant is ever needed.
     */
    suspend fun importPhotoFromUri(context: Context, uri: Uri): Result<ImportedWallpaper> =
        withContext(Dispatchers.IO) {
            var stagingFile: File? = null
            try {
                Result.success(
                    run {
                        val resolver = context.contentResolver
                        stagingFile = File.createTempFile("wp_stage_", ".tmp", context.cacheDir)
                        val staged = stagingFile!!

                        // Copy the picked URI in a single read pass so one-shot / cloud Picker URIs never fail on re-open
                        val copiedBytes = (resolver.openInputStream(uri) ?: resolver.openAssetFileDescriptor(uri, "r")?.createInputStream())?.use { input ->
                            FileOutputStream(staged).use { output ->
                                input.copyTo(output)
                            }
                        } ?: error("Unable to open selected photo")

                        if (copiedBytes <= 0L || staged.length() <= 0L) {
                            error("Selected photo file was empty")
                        }

                        val decodedRaw = decodeStagedBitmap(staged, MAX_DIMENSION_PX)
                            ?: error("Selected file is not a supported image")

                        val orientation = runCatching {
                            ExifInterface(staged.absolutePath).getAttributeInt(
                                ExifInterface.TAG_ORIENTATION,
                                ExifInterface.ORIENTATION_NORMAL
                            )
                        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

                        val oriented = applyExifOrientation(decodedRaw, orientation)
                        val finalBitmap = scaleDownIfNeeded(oriented, MAX_DIMENSION_PX)
                        val accentSeed = WallpaperColorExtractor.extractDominantAccentColor(finalBitmap)

                        val dir = File(context.filesDir, WALLPAPER_DIR).apply { mkdirs() }
                        val outFile = File(dir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
                        FileOutputStream(outFile).use { fos ->
                            if (!finalBitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)) {
                                error("Failed to save wallpaper image")
                            }
                            fos.fd.sync()
                        }

                        // Remove older custom wallpaper files after the new one has been written safely
                        dir.listFiles()?.forEach { old ->
                            if (old.absolutePath != outFile.absolutePath) {
                                runCatching { old.delete() }
                            }
                        }

                        if (finalBitmap !== oriented) finalBitmap.recycle()
                        if (oriented !== decodedRaw) oriented.recycle()
                        decodedRaw.recycle()

                        ImportedWallpaper(
                            filePath = outFile.absolutePath,
                            extractedSeedArgb = accentSeed
                        )
                    }
                )
            } catch (t: Throwable) {
                Result.failure(t)
            } finally {
                runCatching { stagingFile?.delete() }
            }
        }

    private fun decodeStagedBitmap(file: File, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)?.let { return it }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return runCatching {
                val source = ImageDecoder.createSource(file)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val largest = max(w, h)
                    if (largest > maxDim && largest > 0) {
                        val ratio = maxDim.toFloat() / largest.toFloat()
                        decoder.setTargetSize(
                            (w * ratio).roundToInt().coerceAtLeast(1),
                            (h * ratio).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
        }
        return null
    }

    fun deleteCustomPhoto(context: Context, path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val dir = File(context.filesDir, WALLPAPER_DIR).canonicalFile
            val target = File(path).canonicalFile
            if (target.path.startsWith(dir.path) && target.exists()) {
                target.delete()
            }
        }
    }

    suspend fun loadPhotoBitmap(path: String?, maxDim: Int = MAX_DIMENSION_PX): Bitmap? =
        withContext(Dispatchers.IO) {
            if (path.isNullOrBlank()) return@withContext null
            val file = File(path)
            if (!file.exists() || !file.isFile) return@withContext null
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeFile(file.absolutePath, opts)
            }.getOrNull()
        }

    suspend fun loadDrawableBitmap(context: Context, @DrawableRes resId: Int, maxDim: Int = 1080): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(context.resources, resId, bounds)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                        calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                    } else {
                        1
                    }
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeResource(context.resources, resId, opts)
            }.getOrNull()
        }

    /**
     * Lightweight downsampled 2-pass separable box blur for Android 7-11 (API 24-30) where
     * Compose's hardware `Modifier.blur()` is unavailable.
     */
    suspend fun blurBitmapCompat(source: Bitmap, radiusDp: Float): Bitmap =
        withContext(Dispatchers.Default) {
            if (radiusDp <= 0.5f) return@withContext source
            val scale = 0.22f
            val w = (source.width * scale).roundToInt().coerceIn(16, 360)
            val h = (source.height * scale).roundToInt().coerceIn(16, 640)
            val small = Bitmap.createScaledBitmap(source, w, h, true)
            val radius = (radiusDp * 0.55f).roundToInt().coerceIn(1, 14)

            val pixels = IntArray(w * h)
            val temp = IntArray(w * h)
            small.getPixels(pixels, 0, w, 0, 0, w, h)

            repeat(2) {
                // Horizontal pass
                for (y in 0 until h) {
                    val rowStart = y * w
                    for (x in 0 until w) {
                        var rSum = 0
                        var gSum = 0
                        var bSum = 0
                        var count = 0
                        val xStart = max(0, x - radius)
                        val xEnd = min(w - 1, x + radius)
                        for (ix in xStart..xEnd) {
                            val c = pixels[rowStart + ix]
                            rSum += (c shr 16) and 0xFF
                            gSum += (c shr 8) and 0xFF
                            bSum += c and 0xFF
                            count++
                        }
                        temp[rowStart + x] = (0xFF shl 24) or
                            ((rSum / count) shl 16) or
                            ((gSum / count) shl 8) or
                            (bSum / count)
                    }
                }
                // Vertical pass
                for (x in 0 until w) {
                    for (y in 0 until h) {
                        var rSum = 0
                        var gSum = 0
                        var bSum = 0
                        var count = 0
                        val yStart = max(0, y - radius)
                        val yEnd = min(h - 1, y + radius)
                        for (iy in yStart..yEnd) {
                            val c = temp[iy * w + x]
                            rSum += (c shr 16) and 0xFF
                            gSum += (c shr 8) and 0xFF
                            bSum += c and 0xFF
                            count++
                        }
                        pixels[y * w + x] = (0xFF shl 24) or
                            ((rSum / count) shl 16) or
                            ((gSum / count) shl 8) or
                            (bSum / count)
                    }
                }
            }

            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            out.setPixels(pixels, 0, w, 0, 0, w, h)
            if (small !== source) small.recycle()
            out
        }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        var w = width
        var h = height
        while (max(w, h) > maxDim * 2) {
            sample *= 2
            w /= 2
            h /= 2
        }
        return sample.coerceAtLeast(1)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

/**
 * Pure-Kotlin on-device dominant accent color extractor calibrated for Material 3 HCT seed colors.
 */
object WallpaperColorExtractor {

    fun extractDominantAccentColor(bitmap: Bitmap): Long {
        val thumbW = min(48, bitmap.width).coerceAtLeast(1)
        val thumbH = min(48, bitmap.height).coerceAtLeast(1)
        val scaled = if (bitmap.width > 48 || bitmap.height > 48) {
            Bitmap.createScaledBitmap(bitmap, thumbW, thumbH, true)
        } else {
            bitmap
        }
        val pixels = IntArray(thumbW * thumbH)
        scaled.getPixels(pixels, 0, thumbW, 0, 0, thumbW, thumbH)
        if (scaled !== bitmap) scaled.recycle()

        return extractDominantAccentFromPixels(pixels)
    }

    /**
     * Pure JVM-testable quantization over raw ARGB pixel integers.
     * Buckets pixels into 24 hue bins weighted by chroma & mid-tone luminance so washed-out whites,
     * deep blacks, and muddy grays do not overpower the true visual accent of a wallpaper.
     */
    fun extractDominantAccentFromPixels(pixels: IntArray): Long {
        if (pixels.isEmpty()) return 0xFF3B4CCAL

        val binCount = 24
        val binWeights = FloatArray(binCount)
        val binR = FloatArray(binCount)
        val binG = FloatArray(binCount)
        val binB = FloatArray(binCount)
        val hsv = FloatArray(3)

        var fallbackR = 0L
        var fallbackG = 0L
        var fallbackB = 0L

        for (argb in pixels) {
            val r = (argb shr 16) and 0xFF
            val g = (argb shr 8) and 0xFF
            val b = argb and 0xFF
            fallbackR += r
            fallbackG += g
            fallbackB += b

            rgbToHsv(r, g, b, hsv)
            val hue = hsv[0]
            val sat = hsv[1]
            val value = hsv[2]

            if (value < 0.14f || (value > 0.94f && sat < 0.14f) || sat < 0.10f) continue

            val luminanceBalance = 1f - kotlin.math.abs(value - 0.56f) * 0.9f
            val weight = (sat * sat * 1.4f + 0.15f) * luminanceBalance.coerceAtLeast(0.2f)
            val bin = ((hue / 360f) * binCount).toInt().coerceIn(0, binCount - 1)
            binWeights[bin] += weight
            binR[bin] += r * weight
            binG[bin] += g * weight
            binB[bin] += b * weight
        }

        var bestBin = -1
        var bestWeight = 0f
        for (i in 0 until binCount) {
            if (binWeights[i] > bestWeight) {
                bestWeight = binWeights[i]
                bestBin = i
            }
        }

        val rawR: Int
        val rawG: Int
        val rawB: Int
        if (bestBin >= 0 && bestWeight > 0f) {
            rawR = (binR[bestBin] / bestWeight).roundToInt().coerceIn(0, 255)
            rawG = (binG[bestBin] / bestWeight).roundToInt().coerceIn(0, 255)
            rawB = (binB[bestBin] / bestWeight).roundToInt().coerceIn(0, 255)
        } else {
            val n = pixels.size.coerceAtLeast(1)
            rawR = (fallbackR / n).toInt().coerceIn(0, 255)
            rawG = (fallbackG / n).toInt().coerceIn(0, 255)
            rawB = (fallbackB / n).toInt().coerceIn(0, 255)
        }

        // Normalize into a refined Material 3 seed value range (not neon, not pitch black)
        rgbToHsv(rawR, rawG, rawB, hsv)
        val tunedS = hsv[1].coerceIn(0.22f, 0.72f)
        val tunedV = hsv[2].coerceIn(0.34f, 0.76f)
        return hsvToArgb(hsv[0], tunedS, tunedV)
    }

    suspend fun extractAccentForConfig(context: Context, config: WallpaperConfig): Long? =
        withContext(Dispatchers.IO) {
            when (config.sourceType) {
                WallpaperSourceType.NONE -> null
                WallpaperSourceType.CURATED_ART -> {
                    val preset = WallpaperCatalog.findArt(config.presetId)
                    val bmp = WallpaperStorage.loadDrawableBitmap(context, preset.drawableRes, maxDim = 256)
                    if (bmp != null) {
                        val extracted = extractDominantAccentColor(bmp)
                        bmp.recycle()
                        extracted
                    } else {
                        preset.accentSeedArgb
                    }
                }
                WallpaperSourceType.MESH_GRADIENT -> WallpaperCatalog.findMesh(config.presetId).accentSeedArgb
                WallpaperSourceType.GEOMETRIC_PATTERN -> WallpaperCatalog.findPattern(config.presetId).accentSeedArgb
                WallpaperSourceType.SOLID -> {
                    val match = WallpaperCatalog.solidTones.firstOrNull { it.argb == config.solidColorArgb }
                    match?.accentSeedArgb ?: extractDominantAccentFromPixels(intArrayOf(config.solidColorArgb.toInt()))
                }
                WallpaperSourceType.CUSTOM_PHOTO -> {
                    val bmp = WallpaperStorage.loadPhotoBitmap(config.customPhotoPath, maxDim = 256) ?: return@withContext null
                    val extracted = extractDominantAccentColor(bmp)
                    bmp.recycle()
                    extracted
                }
            }
        }

    private fun rgbToHsv(r: Int, g: Int, b: Int, out: FloatArray) {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val maxC = max(rf, max(gf, bf))
        val minC = min(rf, min(gf, bf))
        val delta = maxC - minC

        val h = when {
            delta == 0f -> 0f
            maxC == rf -> 60f * (((gf - bf) / delta) % 6f)
            maxC == gf -> 60f * (((bf - rf) / delta) + 2f)
            else -> 60f * (((rf - gf) / delta) + 4f)
        }
        val normalizedH = if (h < 0f) h + 360f else h
        val s = if (maxC == 0f) 0f else delta / maxC
        out[0] = normalizedH
        out[1] = s
        out[2] = maxC
    }

    private fun hsvToArgb(h: Float, s: Float, v: Float): Long {
        val c = v * s
        val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
        val m = v - c
        val (rf, gf, bf) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((rf + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((gf + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((bf + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFF000000L) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }
}

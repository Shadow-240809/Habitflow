@file:OptIn(ExperimentalLayoutApi::class)
package com.habitflow.app.ui.features.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitflow.app.ui.glass.HabitCard
import com.habitflow.app.ui.glass.HabitFlowGlassSegmentedControl
import com.habitflow.app.ui.theme.LocalIsDarkTheme
import com.habitflow.app.ui.theme.ThemeConfig
import com.habitflow.app.ui.theme.WallpaperConfig
import com.habitflow.app.ui.theme.WallpaperDisplayScope
import com.habitflow.app.ui.theme.WallpaperSourceType
import com.habitflow.app.ui.theme.tabular
import com.habitflow.app.ui.wallpaper.GeometricPatternWallpaperCanvas
import com.habitflow.app.ui.wallpaper.MeshGradientWallpaperCanvas
import com.habitflow.app.ui.wallpaper.WallpaperBackdropLayer
import com.habitflow.app.ui.wallpaper.WallpaperCatalog
import kotlin.math.roundToInt

@Composable
internal fun WallpaperLivePreviewCard(
    wallpaper: WallpaperConfig,
    isGlassActive: Boolean,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, cs.outlineVariant.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
    ) {
        WallpaperBackdropLayer(
            wallpaper = wallpaper,
            showWallpaper = wallpaper.isActive,
            isPreview = true,
            modifier = Modifier.fillMaxSize()
        )

        // Miniature HabitFlow UI overlay showing real legibility over the chosen wallpaper
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = cs.surface.copy(alpha = if (isGlassActive) 0.72f else 0.88f),
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = if (wallpaper.isActive) "LIVE PREVIEW" else "DEFAULT CANVAS",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (wallpaper.isActive) {
                    Surface(
                        shape = CircleShape,
                        color = cs.primaryContainer.copy(alpha = 0.90f)
                    ) {
                        Text(
                            text = wallpaper.displayScope.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Sample translucent/solid habit card inside preview
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLow.copy(alpha = if (isGlassActive) 0.72f else 0.92f),
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(cs.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.SelfImprovement,
                                contentDescription = null,
                                tint = cs.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Morning Focus",
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.onSurface
                            )
                            Text(
                                text = "Blur ${wallpaper.blurRadiusDp.roundToInt()}dp • Scrim ${(wallpaper.effectiveDimming(LocalIsDarkTheme.current) * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = cs.primary,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = cs.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WallpaperThumbnailTile(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.7f),
                shape = shape
            )
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        content()

        // Bottom gradient scrim for legible tile caption
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.62f)
                    )
                )
        )

        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(cs.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = cs.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

internal fun describeActiveWallpaper(wallpaper: WallpaperConfig): String = when (wallpaper.sourceType) {
    WallpaperSourceType.NONE -> "Default"
    WallpaperSourceType.CURATED_ART -> WallpaperCatalog.findArt(wallpaper.presetId).name
    WallpaperSourceType.MESH_GRADIENT -> WallpaperCatalog.findMesh(wallpaper.presetId).name
    WallpaperSourceType.GEOMETRIC_PATTERN -> WallpaperCatalog.findPattern(wallpaper.presetId).name
    WallpaperSourceType.SOLID -> WallpaperCatalog.solidTones.firstOrNull { it.argb == wallpaper.solidColorArgb }?.name ?: "Solid Tone"
    WallpaperSourceType.CUSTOM_PHOTO -> "Gallery Photo"
}

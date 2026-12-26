package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.TexturePackStorage
import com.example.model.CustomTexturePack
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.TabularNumeralStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CustomTexturePackSection(
    texturePacks: List<CustomTexturePack>,
    activeTexturePackId: String?,
    onImportTexturePack: () -> Unit,
    onSelectTexturePack: (String?) -> Unit,
    onUpdateOpacity: (String, Float) -> Unit,
    onRemoveTexturePack: (String) -> Unit
) {
    val studioColors = LocalStudioColors.current
    val activePack = texturePacks.firstOrNull { it.id == activeTexturePackId }

    Surface(
        color = studioColors.canvasInset,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(4.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Custom Texture Packs",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (activePack != null) {
                    OutlinedButton(
                        onClick = { onSelectTexturePack(null) },
                        modifier = Modifier.testTag("texture_pack_reset_btn")
                    ) {
                        Text("Default", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Text(
                text = "Import .ZIP, .7Z, or .RAR packs (pack.json + bg/panel/preview PNG, JPG, WEBP), a .JSON theme file, or a single image.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onImportTexturePack,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_import_texture_pack_btn")
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Import Custom Texture Pack", style = MaterialTheme.typography.labelMedium)
            }

            if (activePack != null && !activePack.backgroundImagePath.isNullOrBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Texture Opacity",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${(activePack.textureOpacity * 100).toInt()}%",
                            style = TabularNumeralStyle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = activePack.textureOpacity,
                        onValueChange = { onUpdateOpacity(activePack.id, it) },
                        valueRange = 0.05f..0.75f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .testTag("texture_pack_opacity_slider")
                    )
                }
            }

            if (texturePacks.isEmpty()) {
                Text(
                    text = "No custom texture packs imported yet.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    texturePacks.forEach { pack ->
                        TexturePackRowCard(
                            pack = pack,
                            isActive = pack.id == activeTexturePackId,
                            onSelect = { onSelectTexturePack(if (pack.id == activeTexturePackId) null else pack.id) },
                            onDelete = { onRemoveTexturePack(pack.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TexturePackRowCard(
    pack: CustomTexturePack,
    isActive: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val thumb by produceState<ImageBitmap?>(initialValue = null, pack.previewImagePath) {
        value = withContext(Dispatchers.IO) {
            TexturePackStorage.decodeSampledBitmap(pack.previewImagePath, maxDimPx = 160)?.asImageBitmap()
        }
    }

    val primaryColor = pack.primaryHex?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
    val secondaryColor = pack.secondaryHex?.let { Color(it) } ?: MaterialTheme.colorScheme.secondary

    Surface(
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onSelect)
            .testTag("texture_pack_item_${pack.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(primaryColor.copy(alpha = 0.18f))
                    .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(6.dp))
            ) {
                val bmp = thumb
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = pack.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(primaryColor))
                        Box(Modifier.size(10.dp).clip(CircleShape).background(secondaryColor))
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pack.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val layers = buildList {
                    if (!pack.backgroundImagePath.isNullOrBlank()) add("BG")
                    if (!pack.panelImagePath.isNullOrBlank()) add("Panel")
                    if (pack.primaryHex != null || pack.backgroundHex != null) add("Palette")
                }.joinToString(" • ").ifBlank { "Custom" }
                Text(
                    text = "${pack.author} • $layers",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isActive) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Active Texture Pack",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("texture_pack_delete_${pack.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete ${pack.name}",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

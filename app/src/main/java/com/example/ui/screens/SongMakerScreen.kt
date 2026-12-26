package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AlbumArtStorage
import com.example.model.DawProject
import com.example.model.SongMetadata
import com.example.ui.components.InstrumentallityEmblemPlate
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import kotlinx.coroutines.delay
import java.util.Locale

private val SONG_GENRES = listOf(
    "Electronic", "Hip-Hop", "Trap", "Lo-Fi", "House", "Synthwave", "Pop", "Ambient"
)

@Composable
fun SongMakerScreen(
    project: DawProject,
    isPlaying: Boolean,
    isCloudSyncing: Boolean,
    isSignedIn: Boolean = false,
    currentUserId: String = "",
    activeCloudSessionId: String? = null,
    hostedCollabEnabled: Boolean = true,
    hostedMemberCount: Int = 1,
    hostedRevision: Int = 1,
    hostedLastEditorName: String = "",
    hostedOwnerId: String = "",
    onTogglePlay: () -> Unit,
    onUpdateMetadata: ((SongMetadata) -> SongMetadata) -> Unit,
    onPickAlbumImage: () -> Unit,
    onClearAlbumImage: () -> Unit,
    onSaveOffline: () -> Unit,
    onCloudSave: () -> Unit,
    onHostSong: () -> Unit = {},
    onToggleHostLock: (String, Boolean) -> Unit = { _, _ -> },
    onStopHosting: () -> Unit = {},
    onRequestSignIn: () -> Unit = {},
    onExportVideo1440p60: () -> Unit,
    onShowStatus: (String) -> Unit
) {
    val isHostingThisSong = !activeCloudSessionId.isNullOrBlank() && activeCloudSessionId == project.id
    val isHostOwner = hostedOwnerId.isBlank() || hostedOwnerId == currentUserId
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current
    val meta = project.songMetadata
    val displayTitle = meta.displayTitle(project.name)
    val displayArtist = meta.artistName.trim().ifBlank { "Independent Artist" }
    val displayAlbum = meta.albumName.trim().ifBlank { "Single" }
    val shareLinkTrimmed = meta.shareLink.trim()
    val hasValidLink = AlbumArtStorage.isValidWebUrl(shareLinkTrimmed)
    val artUrlTrimmed = meta.albumArtUrl.trim()
    val hasValidArtUrl = AlbumArtStorage.isValidWebUrl(artUrlTrimmed)

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoadingArt by remember { mutableStateOf(false) }

    LaunchedEffect(meta.albumArtLocalPath, meta.albumArtUrl) {
        val localPath = meta.albumArtLocalPath
        if (!localPath.isNullOrBlank()) {
            isLoadingArt = true
            val localBmp = AlbumArtStorage.loadLocalBitmap(localPath)
            isLoadingArt = false
            if (localBmp != null) {
                previewBitmap = localBmp
                return@LaunchedEffect
            }
        }
        if (hasValidArtUrl) {
            delay(350) // debounce typing URLs
            isLoadingArt = true
            previewBitmap = AlbumArtStorage.loadRemoteBitmap(artUrlTrimmed)
            isLoadingArt = false
        } else {
            previewBitmap = null
            isLoadingArt = false
        }
    }

    val durationSec = ((project.loopEndBeat / project.bpm.coerceAtLeast(40f)) * 60f).toInt().coerceAtLeast(1)
    val durationText = String.format(Locale.US, "%d:%02d", durationSec / 60, durationSec % 60)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Left Pane: Live Album / Release Card Preview
        Surface(
            color = studioColors.panelHeader,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
                .weight(0.42f)
                .fillMaxHeight()
        ) {
            val glowPrimary = MaterialTheme.colorScheme.primary
            val glowSecondary = MaterialTheme.colorScheme.secondary
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                glowPrimary.copy(alpha = 0.16f),
                                glowSecondary.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(220f, 180f),
                            radius = 520f
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                Icons.Default.Album,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "SONG PREVIEW",
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${meta.genre} • ${meta.releaseYear.ifBlank { "2026" }}",
                                style = TabularNumeralStyle,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // 1:1 Album Artwork Frame with Live Play Overlay
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, glowPrimary.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .clickable(onClick = onPickAlbumImage)
                            .testTag("song_album_art_preview"),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Album cover art for $displayTitle",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            DefaultAlbumArtCanvas(
                                primary = glowPrimary,
                                secondary = glowSecondary,
                                isLoading = isLoadingArt
                            )
                        }

                        // Gradient scrim + bottom-right Play/Pause preview FAB
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)),
                                        startY = 120f
                                    )
                                )
                        )
                        if (bmp == null && !isLoadingArt) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                InstrumentallityEmblemPlate(
                                    size = 44.dp,
                                    cornerRadius = 11.dp,
                                    contentDescription = null
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Tap to add cover",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }

                        Surface(
                            color = glowPrimary,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .size(48.dp)
                                .clickable(onClick = onTogglePlay)
                                .testTag("song_preview_play_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause Song" else "Play Song",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    // Title & Artist Metadata
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = displayTitle,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            lineHeight = 22.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$displayArtist  •  $displayAlbum",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Quick Studio Stats Chips
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatBadge("${project.bpm.toInt()} BPM")
                        StatBadge("${project.tracks.size} Tracks")
                        StatBadge("Loop $durationText")
                    }

                    if (isHostingThisSong) {
                        Surface(
                            color = if (hostedCollabEnabled) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.border(
                                1.dp,
                                if (hostedCollabEnabled) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                                RoundedCornerShape(6.dp)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (hostedCollabEnabled) Icons.Default.Podcasts else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (hostedCollabEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (hostedCollabEnabled) {
                                        "HOSTING LIVE • $hostedMemberCount ONLINE"
                                    } else {
                                        "HOSTED • LOCKED"
                                    },
                                    style = TabularNumeralStyle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = if (hostedCollabEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Link Preview & Quick Actions
                    if (shareLinkTrimmed.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (hasValidLink) glowSecondary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.error.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.Link,
                                    contentDescription = null,
                                    tint = if (hasValidLink) glowSecondary else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = shareLinkTrimmed,
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.sp,
                                    color = if (hasValidLink) glowSecondary else MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { copyText(context, "Song link", shareLinkTrimmed, onShowStatus) },
                                    modifier = Modifier.testTag("song_copy_link_btn")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Link", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                                }
                                if (hasValidLink) {
                                    IconButton(
                                        onClick = { openExternalUrl(context, shareLinkTrimmed, onShowStatus) },
                                        modifier = Modifier.testTag("song_open_link_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open Song Link", tint = glowSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { shareSongCard(context, displayTitle, displayArtist, displayAlbum, shareLinkTrimmed, onShowStatus) },
                            modifier = Modifier.weight(1f).testTag("song_share_btn")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Share", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        Button(
                            onClick = onExportVideo1440p60,
                            modifier = Modifier.weight(1f).testTag("song_export_video_btn")
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Video", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(studioColors.borderSubtle))

        // Right Pane: Song Maker Editor Form
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier
                .weight(0.58f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SONG MAKER STUDIO",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Name your track, pick album artwork, and attach your release link.",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Song Name + Release Year
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = meta.songTitle.ifEmpty { project.name },
                        onValueChange = { title -> onUpdateMetadata { it.copy(songTitle = title.take(100)) } },
                        label = { Text("Song Name", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Medium) },
                        placeholder = { Text("Enter song title...") },
                        singleLine = true,
                        modifier = Modifier.weight(0.74f).testTag("song_name_input")
                    )
                    OutlinedTextField(
                        value = meta.releaseYear,
                        onValueChange = { yr -> onUpdateMetadata { it.copy(releaseYear = yr.filter(Char::isDigit).take(4)) } },
                        label = { Text("Year", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Medium) },
                        singleLine = true,
                        modifier = Modifier.weight(0.26f).testTag("song_year_input")
                    )
                }

                // Artist & Album
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = meta.artistName,
                        onValueChange = { v -> onUpdateMetadata { it.copy(artistName = v.take(80)) } },
                        label = { Text("Artist / Producer", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Medium) },
                        placeholder = { Text("Your artist name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("song_artist_input")
                    )
                    OutlinedTextField(
                        value = meta.albumName,
                        onValueChange = { v -> onUpdateMetadata { it.copy(albumName = v.take(100)) } },
                        label = { Text("Album / EP", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Medium) },
                        placeholder = { Text("Single or album title") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("song_album_input")
                    )
                }

                // Genre Quick Chips
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "GENRE",
                        fontFamily = ReadexProFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SONG_GENRES.forEach { g ->
                            FilterChip(
                                selected = meta.genre.equals(g, ignoreCase = true),
                                onClick = { onUpdateMetadata { it.copy(genre = g) } },
                                label = {
                                    Text(
                                        text = g,
                                        fontFamily = ReadexProFontFamily,
                                        fontWeight = if (meta.genre.equals(g, ignoreCase = true)) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    )
                                }
                            )
                        }
                    }
                }

                // Album Cover Image Controls (Zero-Permission Photo Picker + Optional URL)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(10.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ALBUM ARTWORK",
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!meta.albumArtLocalPath.isNullOrBlank() || meta.albumArtUrl.isNotBlank()) {
                                    IconButton(
                                        onClick = onClearAlbumImage,
                                        modifier = Modifier.testTag("song_clear_art_btn")
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Remove Album Artwork",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Button(
                                    onClick = onPickAlbumImage,
                                    modifier = Modifier.testTag("song_pick_art_btn")
                                ) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick Album Image", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = meta.albumArtUrl,
                            onValueChange = { url -> onUpdateMetadata { it.copy(albumArtUrl = url.take(500)) } },
                            label = { Text("Album Image Link (optional https:// URL)", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Medium) },
                            placeholder = { Text("https://example.com/cover.jpg") },
                            singleLine = true,
                            isError = artUrlTrimmed.isNotEmpty() && !hasValidArtUrl,
                            supportingText = if (artUrlTrimmed.isNotEmpty() && !hasValidArtUrl) {
                                { Text("Enter a valid http:// or https:// image link") }
                            } else null,
                            modifier = Modifier.fillMaxWidth().testTag("song_album_url_input")
                        )
                    }
                }

                // Song / Release Link
                OutlinedTextField(
                    value = meta.shareLink,
                    onValueChange = { url -> onUpdateMetadata { it.copy(shareLink = url.take(500)) } },
                    label = { Text("Song / Release Link", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Medium) },
                    placeholder = { Text("https://open.spotify.com/... or SoundCloud / YouTube link") },
                    leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    isError = shareLinkTrimmed.isNotEmpty() && !hasValidLink,
                    supportingText = if (shareLinkTrimmed.isNotEmpty() && !hasValidLink) {
                        { Text("Use a full link starting with https:// or http://") }
                    } else null,
                    modifier = Modifier.fillMaxWidth().testTag("song_link_input")
                )

                // Release Notes / Credits
                OutlinedTextField(
                    value = meta.releaseNotes,
                    onValueChange = { notes -> onUpdateMetadata { it.copy(releaseNotes = notes.take(800)) } },
                    label = { Text("Credits, Lyrics or Release Notes", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Medium) },
                    placeholder = { Text("Written, produced & mastered in Instrumentallity...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("song_notes_input")
                )

                // Host this Song (Live Collaborative Session)
                Surface(
                    color = if (isHostingThisSong && hostedCollabEnabled) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (isHostingThisSong && hostedCollabEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                studioColors.borderSubtle
                            },
                            shape = RoundedCornerShape(10.dp)
                        )
                        .testTag("song_host_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Podcasts,
                                contentDescription = "Host this Song",
                                tint = if (isHostingThisSong && hostedCollabEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondary
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isHostingThisSong) "HOSTING THIS SONG LIVE" else "HOST THIS SONG",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (isHostingThisSong && hostedCollabEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = when {
                                        isHostingThisSong -> "$hostedMemberCount producer(s) connected • rev $hostedRevision" +
                                            (if (hostedLastEditorName.isNotBlank()) " • Last: $hostedLastEditorName" else "")
                                        isSignedIn -> "Open a live cloud room so collaborators can join with your Session ID."
                                        else -> "Sign in to host a live collaboration session in the cloud."
                                    },
                                    style = TabularNumeralStyle,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (isHostingThisSong && activeCloudSessionId != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Group,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "SESSION ID",
                                            fontFamily = ReadexProFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 8.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = activeCloudSessionId,
                                            style = TabularNumeralStyle,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { copyText(context, "Session ID", activeCloudSessionId, onShowStatus) },
                                        modifier = Modifier.testTag("song_host_copy_id_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy Session ID",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        shareHostInvite(
                                            context = context,
                                            title = displayTitle,
                                            artist = displayArtist,
                                            sessionId = activeCloudSessionId,
                                            onShowStatus = onShowStatus
                                        )
                                    },
                                    modifier = Modifier.weight(1f).testTag("song_host_share_invite_btn")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Invite", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
                                if (isHostOwner) {
                                    OutlinedButton(
                                        onClick = { onToggleHostLock(activeCloudSessionId, !hostedCollabEnabled) },
                                        modifier = Modifier.weight(1f).testTag("song_host_toggle_lock_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (hostedCollabEnabled) Icons.Default.LockOpen else Icons.Default.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (hostedCollabEnabled) "Open" else "Locked",
                                            fontFamily = ReadexProFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = onStopHosting,
                                    modifier = Modifier.testTag("song_host_stop_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.StopCircle,
                                        contentDescription = "Stop Hosting Session",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        } else if (isSignedIn) {
                            Button(
                                onClick = onHostSong,
                                enabled = !isCloudSyncing,
                                modifier = Modifier.fillMaxWidth().testTag("song_host_btn")
                            ) {
                                if (isCloudSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Starting Live Host...",
                                        fontFamily = ReadexProFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                } else {
                                    Icon(Icons.Default.Podcasts, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Host this Song",
                                        fontFamily = ReadexProFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = onRequestSignIn,
                                modifier = Modifier.fillMaxWidth().testTag("song_host_signin_btn")
                            ) {
                                Icon(Icons.Default.Podcasts, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Sign In to Host this Song",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // Save Offline & Cloud Sync Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSaveOffline,
                        modifier = Modifier.weight(1f).testTag("song_save_offline_btn")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Offline", fontFamily = ReadexProFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onCloudSave,
                        enabled = !isCloudSyncing,
                        modifier = Modifier.weight(1f).testTag("song_cloud_sync_btn")
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isCloudSyncing) "Syncing..." else "Save & Cloud Sync",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(label: String) {
    val studioColors = LocalStudioColors.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.border(1.dp, studioColors.borderSubtle, RoundedCornerShape(6.dp))
    ) {
        Text(
            text = label,
            style = TabularNumeralStyle,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun DefaultAlbumArtCanvas(
    primary: Color,
    secondary: Color,
    isLoading: Boolean
) {
    val bgTop = MaterialTheme.colorScheme.surfaceVariant
    val bgBottom = MaterialTheme.colorScheme.background
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    bgTop,
                    primary.copy(alpha = 0.20f),
                    secondary.copy(alpha = 0.16f),
                    bgBottom
                )
            )
        )
        val cx = size.width / 2f
        val cy = size.height / 2f
        for (i in 1..4) {
            drawCircle(
                color = if (i % 2 == 0) primary.copy(alpha = 0.35f) else secondary.copy(alpha = 0.28f),
                radius = size.minDimension * (0.14f + i * 0.09f),
                center = Offset(cx, cy),
                style = Stroke(width = if (isLoading && i == 2) 4f else 2f)
            )
        }
    }
}

private fun openExternalUrl(
    context: Context,
    rawUrl: String,
    onShowStatus: (String) -> Unit
) {
    if (!AlbumArtStorage.isValidWebUrl(rawUrl)) {
        onShowStatus("Invalid link — must start with https:// or http://")
        return
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl.trim())).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        onShowStatus("No browser app found to open link")
    }
}

private fun copyText(
    context: Context,
    label: String,
    value: String,
    onShowStatus: (String) -> Unit
) {
    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cb?.setPrimaryClip(ClipData.newPlainText(label, value))
    onShowStatus("Copied $label to clipboard")
}

private fun shareSongCard(
    context: Context,
    title: String,
    artist: String,
    album: String,
    link: String,
    onShowStatus: (String) -> Unit
) {
    val shareText = buildString {
        append("$title — $artist")
        if (album.isNotBlank() && album != "Single") append(" ($album)")
        append("\nMade in Instrumentallity")
        if (link.isNotBlank()) append("\n$link")
    }
    runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Song").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }.onFailure {
        onShowStatus("Unable to open share sheet")
    }
}

private fun shareHostInvite(
    context: Context,
    title: String,
    artist: String,
    sessionId: String,
    onShowStatus: (String) -> Unit
) {
    val inviteText = buildString {
        append("Join my live Instrumentallity studio session!\n")
        append("Song: $title — $artist\n")
        append("Session ID: $sessionId\n")
        append("Open Files → Cloud → paste Session ID → Join Live")
    }
    runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Host Invite: $title")
            putExtra(Intent.EXTRA_TEXT, inviteText)
        }
        val chooser = Intent.createChooser(sendIntent, "Share Host Invite").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }.onFailure {
        onShowStatus("Unable to open share sheet")
    }
}

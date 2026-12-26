package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SyncMode
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.TabularNumeralStyle

@Composable
fun HybridSyncCard(
    syncMode: SyncMode,
    isOnline: Boolean,
    isSignedIn: Boolean,
    isCloudSyncing: Boolean,
    pendingSyncCount: Int,
    isAutoOffline: Boolean = false,
    onSelectSyncMode: (SyncMode) -> Unit,
    onSyncNow: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val statusColor = when {
        isAutoOffline && syncMode == SyncMode.OFFLINE_ONLY -> Color(0xFFFFAB00)
        syncMode == SyncMode.OFFLINE_ONLY -> MaterialTheme.colorScheme.onSurfaceVariant
        pendingSyncCount > 0 && !isOnline -> Color(0xFFFFAB00)
        isOnline && isSignedIn -> studioColors.playColor
        isOnline -> MaterialTheme.colorScheme.secondary
        else -> Color(0xFFFFAB00)
    }
    val statusText = when {
        isAutoOffline && syncMode == SyncMode.OFFLINE_ONLY -> "AUTO OFFLINE"
        syncMode == SyncMode.OFFLINE_ONLY -> "LOCAL ONLY"
        !isOnline && pendingSyncCount > 0 -> "OFFLINE • $pendingSyncCount QUEUED"
        !isOnline -> "OFFLINE"
        !isSignedIn -> "ONLINE • SIGN IN FOR CLOUD"
        pendingSyncCount > 0 -> "ONLINE • $pendingSyncCount QUEUED"
        else -> "ONLINE • SYNCED"
    }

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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isOnline && syncMode != SyncMode.OFFLINE_ONLY) Icons.Default.CloudDone else Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Hybrid Balance (50% Offline / 50% Online)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusColor.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = statusText,
                        style = TabularNumeralStyle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        color = statusColor
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SyncMode.entries.forEach { mode ->
                    FilterChip(
                        selected = syncMode == mode,
                        onClick = { onSelectSyncMode(mode) },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("sync_mode_${mode.name.lowercase()}")
                    )
                }
            }

            Text(
                text = if (isAutoOffline && syncMode == SyncMode.OFFLINE_ONLY) {
                    "Internet dropped — switched to Offline Mode automatically. Your song is saved locally and will restore once back online."
                } else {
                    syncMode.description
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isAutoOffline && syncMode == SyncMode.OFFLINE_ONLY) Color(0xFFFFAB00) else MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 50% Offline Pillar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(3.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Text("50% OFFLINE", style = TabularNumeralStyle, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            text = "• DSP, 12/90/90/90 Suite\n• Room Local Project Saves\n• .DLL/.CLAP & Texture Packs\n• Audio & 1440p Video Export",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 50% Online Pillar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(0.5.dp, studioColors.borderSubtle, RoundedCornerShape(3.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                            Text("50% ONLINE", style = TabularNumeralStyle, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary)
                        }
                        Text(
                            text = "• Firestore Cloud Backups\n• Live Multi-Producer Collab\n• Gemini AI Mastering\n• Auto-Sync Reconnect Queue",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (isSignedIn) {
                Button(
                    onClick = onSyncNow,
                    enabled = !isCloudSyncing && isOnline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hybrid_sync_now_btn")
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            isCloudSyncing -> "Syncing Offline & Cloud..."
                            !isOnline -> "Waiting for Connection to Sync"
                            pendingSyncCount > 0 -> "Sync Now ($pendingSyncCount Pending)"
                            else -> "Dual Sync Now (Local + Cloud)"
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

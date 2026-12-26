package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AdminUserSummary
import com.example.data.AuthProvidersManager
import com.example.firebase.CloudProjectRecord
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import com.example.ui.viewmodel.AdminProjectsUiState
import com.example.ui.viewmodel.AdminUsersUiState
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminConsoleDialog(
    adminEmail: String?,
    adminProjectsState: AdminProjectsUiState,
    adminUsersState: AdminUsersUiState,
    onOpenProject: (String) -> Unit,
    onToggleCollab: (String, Boolean) -> Unit,
    onDeleteProject: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var pendingDeleteProject by remember { mutableStateOf<CloudProjectRecord?>(null) }

    val roleBadge = remember(adminEmail) {
        if (AuthProvidersManager.adminRoleForEmail(adminEmail) == "SUPER_ADMIN") {
            "SUPER ADMIN"
        } else {
            "STUDIO ADMIN"
        }
    }

    val projectsList = (adminProjectsState as? AdminProjectsUiState.Success)?.projects.orEmpty()
    val usersList = (adminUsersState as? AdminUsersUiState.Success)?.users.orEmpty()
    val openCollabCount = projectsList.count { it.collabEnabled }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 720.dp)
                .heightIn(max = 560.dp)
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .testTag("admin_console_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(studioColors.panelHeader)
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = "Studio Admin Console",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Studio Admin Console",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VerifiedUser,
                                        contentDescription = "Verified admin",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = roleBadge,
                                        fontFamily = ReadexProFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Private verified console • Hidden from public login screen",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("admin_console_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Admin Console",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = studioColors.borderSubtle)

                // Summary metrics strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminMetricTile(
                        label = "CLOUD PROJECTS",
                        value = "${projectsList.size}",
                        modifier = Modifier.weight(1f)
                    )
                    AdminMetricTile(
                        label = "OPEN COLLAB",
                        value = "$openCollabCount",
                        modifier = Modifier.weight(1f)
                    )
                    AdminMetricTile(
                        label = "PRODUCERS",
                        value = "${usersList.size}",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Tabs: Projects / Producers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminTabChip(
                        selected = selectedTab == 0,
                        icon = Icons.Default.CloudDone,
                        label = "Projects (${projectsList.size})",
                        testTag = "admin_tab_projects",
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    AdminTabChip(
                        selected = selectedTab == 1,
                        icon = Icons.Default.Group,
                        label = "Producers (${usersList.size})",
                        testTag = "admin_tab_producers",
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.padding(top = 8.dp))
                HorizontalDivider(color = studioColors.borderSubtle)

                // Content Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(min = 180.dp, max = 330.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    if (selectedTab == 0) {
                        when (adminProjectsState) {
                            is AdminProjectsUiState.Hidden -> {
                                Text(
                                    text = "Verified studio admin access required.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            is AdminProjectsUiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("Loading cloud projects...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            is AdminProjectsUiState.Error -> {
                                Text(
                                    text = adminProjectsState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            is AdminProjectsUiState.Success -> {
                                if (adminProjectsState.projects.isEmpty()) {
                                    Text(
                                        text = "No cloud projects found in Firestore yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_projects_list")
                                    ) {
                                        items(adminProjectsState.projects, key = { it.id }) { rec ->
                                            AdminProjectRow(
                                                record = rec,
                                                onOpen = {
                                                    onOpenProject(rec.id)
                                                    onDismiss()
                                                },
                                                onToggleCollab = { onToggleCollab(rec.id, !rec.collabEnabled) },
                                                onRequestDelete = { pendingDeleteProject = rec }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        when (adminUsersState) {
                            is AdminUsersUiState.Hidden -> {
                                Text(
                                    text = "Verified studio admin access required.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            is AdminUsersUiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("Loading registered producers...", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            is AdminUsersUiState.Error -> {
                                Text(
                                    text = adminUsersState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            is AdminUsersUiState.Success -> {
                                if (adminUsersState.users.isEmpty()) {
                                    Text(
                                        text = "No registered producer profiles yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    LazyColumn(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("admin_users_list")
                                    ) {
                                        items(adminUsersState.users, key = { it.userId }) { user ->
                                            AdminUserRow(user = user)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = studioColors.borderSubtle)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_console_done_btn")
                    ) {
                        Text(
                            text = "Close",
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    pendingDeleteProject?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProject = null },
            title = { Text("Delete Cloud Project?") },
            text = {
                Text(
                    text = "Permanently delete '${target.dawProject.name}' owned by ${target.ownerName}? This cannot be undone.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteProject = null
                        onDeleteProject(target.id)
                    },
                    modifier = Modifier.testTag("admin_confirm_delete_btn")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteProject = null },
                    modifier = Modifier.testTag("admin_cancel_delete_btn")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AdminMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                fontFamily = ReadexProFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = TabularNumeralStyle,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun AdminTabChip(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .border(
                width = 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                fontFamily = ReadexProFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminProjectRow(
    record: CloudProjectRecord,
    onOpen: () -> Unit,
    onToggleCollab: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val dateLabel = remember(record.updatedAt) {
        record.updatedAt?.toDate()?.let {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(it)
        } ?: "—"
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${record.dawProject.name} (r${record.revision})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Owner: ${record.ownerName} • ${record.memberUids.size} producer(s) • $dateLabel",
                    style = TabularNumeralStyle,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "ID: ${record.id} • ${if (record.collabEnabled) "Collab Open" else "Collab Locked"}",
                    style = TabularNumeralStyle,
                    fontSize = 9.sp,
                    color = if (record.collabEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggleCollab,
                modifier = Modifier.testTag("admin_toggle_collab_${record.id}")
            ) {
                Icon(
                    imageVector = if (record.collabEnabled) Icons.Default.LockOpen else Icons.Default.Lock,
                    contentDescription = if (record.collabEnabled) "Lock Collaboration" else "Open Collaboration",
                    tint = if (record.collabEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onOpen,
                modifier = Modifier.testTag("admin_open_proj_${record.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = "Open Project in Studio",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onRequestDelete,
                modifier = Modifier.testTag("admin_delete_proj_${record.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Cloud Project",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun AdminUserRow(user: AdminUserSummary) {
    val studioColors = LocalStudioColors.current
    val dateLabel = remember(user.updatedAt) {
        user.updatedAt?.toDate()?.let {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(it)
        } ?: "—"
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = user.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "UID: ${user.userId.take(18)} • Updated $dateLabel",
                    style = TabularNumeralStyle,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                user.preferredStyle?.takeIf { it.isNotBlank() }?.let { style ->
                    Text(
                        text = "Mastering style: $style",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

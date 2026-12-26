package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Panorama
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ProfileCustomizationStorage
import com.example.data.UserProfileCustomization
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle

@Composable
fun SettingsAccountSection(
    profile: UserProfileCustomization,
    userEmail: String?,
    currentUserId: String,
    isSignedIn: Boolean,
    authProviderLabel: String,
    isVerifiedAdmin: Boolean,
    onPickAvatar: () -> Unit,
    onClearAvatar: () -> Unit,
    onPickBanner: () -> Unit,
    onClearBanner: () -> Unit,
    onCheckUsernameAvailable: suspend (String) -> Boolean = { true },
    onSaveProfile: (UserProfileCustomization, () -> Unit, (String) -> Unit) -> Unit,
    onOpenAdminConsole: () -> Unit,
    onSignOut: () -> Unit,
    onShowStatus: (String) -> Unit
) {
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current
    val hasAccountSession = isSignedIn || authProviderLabel != "Offline"
    var showCustomizeDialog by remember { mutableStateOf(false) }
    var isSavingProfile by remember { mutableStateOf(false) }
    var profileSaveError by remember { mutableStateOf<String?>(null) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocumentType?>(null) }

    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var bannerBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(profile.avatarLocalPath) {
        avatarBitmap = ProfileCustomizationStorage.loadLocalBitmap(profile.avatarLocalPath, 512)
    }
    LaunchedEffect(profile.bannerLocalPath) {
        bannerBitmap = ProfileCustomizationStorage.loadLocalBitmap(profile.bannerLocalPath, 1024)
    }

    val effectiveDisplayName = profile.displayName.trim().ifBlank { "Offline Producer" }
    val usernameFont = profile.fontOption
    val initials = remember(effectiveDisplayName) {
        val parts = effectiveDisplayName.split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "PR"
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(10.dp))
            .testTag("settings_account_section")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Section Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = "Account Section",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "ACCOUNT",
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = if (isSignedIn) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.border(
                        1.dp,
                        if (isSignedIn) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else studioColors.borderSubtle,
                        RoundedCornerShape(6.dp)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isSignedIn) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = "Verified Account",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = when {
                                isSignedIn -> "$authProviderLabel • Signed In"
                                hasAccountSession -> "$authProviderLabel Session"
                                else -> "Offline Mode"
                            },
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = if (isSignedIn) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            // Profile Banner + Overlapping Avatar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer,
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .clickable(onClick = onPickBanner)
                        .testTag("settings_account_banner")
                ) {
                    val bBmp = bannerBitmap
                    if (bBmp != null) {
                        Image(
                            bitmap = bBmp.asImageBitmap(),
                            contentDescription = "Profile banner image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                    ) {
                        IconButton(
                            onClick = onPickBanner,
                            modifier = Modifier.testTag("settings_banner_pick_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Panorama,
                                contentDescription = "Change Profile Banner",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Overlapping Avatar Circle
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = 12.dp, y = 0.dp)
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(2.5.dp, MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        .clickable(onClick = onPickAvatar)
                        .testTag("settings_account_avatar")
                ) {
                    val aBmp = avatarBitmap
                    if (aBmp != null) {
                        Image(
                            bitmap = aBmp.asImageBitmap(),
                            contentDescription = "Profile image for $effectiveDisplayName",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = initials,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Quick Customize Profile button on bottom-right below banner edge
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp)
                        .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
                ) {
                    TextButton(
                        onClick = { showCustomizeDialog = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_customize_profile_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Customize Profile", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Display Name + Pronouns
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = effectiveDisplayName,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (profile.pronouns.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = profile.pronouns.trim(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // @username rendered in user's chosen Readex Pro / Montserrat font!
                    val handleText = profile.cleanUsernameHandle.takeIf { it.isNotBlank() }?.let { "@$it" }
                        ?: "@set_username"
                    Text(
                        text = handleText,
                        style = usernameFont.textStyle(13f),
                        color = if (profile.cleanUsernameHandle.isNotBlank()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("settings_account_username")
                    )

                    Text(
                        text = when {
                            !userEmail.isNullOrBlank() -> userEmail
                            hasAccountSession -> "Connected via $authProviderLabel"
                            else -> "Offline profile saved locally on device"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Bio
                if (profile.bio.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
                    ) {
                        Text(
                            text = profile.bio.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }

                // Producer ID Row (Signed-In Users)
                if (isSignedIn && currentUserId.isNotBlank()) {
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PRODUCER ID",
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = currentUserId,
                                    style = TabularNumeralStyle,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cb?.setPrimaryClip(ClipData.newPlainText("Producer ID", currentUserId))
                                    onShowStatus("Copied Producer ID to clipboard")
                                },
                                modifier = Modifier.testTag("settings_copy_uid_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "Copy Producer ID",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Verified Admin Console Access (hidden from non-admins & login menu)
                if (isVerifiedAdmin) {
                    OutlinedButton(
                        onClick = onOpenAdminConsole,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_admin_console_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AdminPanelSettings,
                            contentDescription = "Open Studio Admin Console",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Open Studio Admin Console")
                    }
                }

                // Auth Action Button
                if (isSignedIn) {
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign Out",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out ($authProviderLabel)")
                    }
                } else if (hasAccountSession) {
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Switch Account",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Switch Account / Sign Out ($authProviderLabel)")
                    }
                } else {
                    Button(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_sign_in_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Login,
                            contentDescription = "Sign In",
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Sign In (Google / Discord / E-mail / Root)")
                    }
                }

                HorizontalDivider(color = studioColors.borderSubtle)

                // Legal & Privacy Quick Links
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = { activeLegalDoc = LegalDocumentType.EULA },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_legal_eula_btn")
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("EULA", fontSize = 10.sp, maxLines = 1)
                    }
                    TextButton(
                        onClick = { activeLegalDoc = LegalDocumentType.PRIVACY_POLICY },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_legal_privacy_btn")
                    ) {
                        Icon(Icons.Default.PrivacyTip, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Privacy", fontSize = 10.sp, maxLines = 1)
                    }
                    TextButton(
                        onClick = { activeLegalDoc = LegalDocumentType.TERMS_OF_SERVICE },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_legal_terms_btn")
                    ) {
                        Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Terms", fontSize = 10.sp, maxLines = 1)
                    }
                }
            }
        }
    }

    if (showCustomizeDialog) {
        ProfileCustomizationDialog(
            initialProfile = profile,
            isSignedIn = isSignedIn,
            isSaving = isSavingProfile,
            saveErrorMessage = profileSaveError,
            onCheckUsernameAvailable = onCheckUsernameAvailable,
            onClearSaveError = { profileSaveError = null },
            onPickAvatar = onPickAvatar,
            onClearAvatar = onClearAvatar,
            onPickBanner = onPickBanner,
            onClearBanner = onClearBanner,
            onSave = { updated ->
                profileSaveError = null
                isSavingProfile = true
                onSaveProfile(
                    updated,
                    {
                        isSavingProfile = false
                        profileSaveError = null
                        showCustomizeDialog = false
                    },
                    { errMsg ->
                        isSavingProfile = false
                        profileSaveError = errMsg
                    }
                )
            },
            onDismiss = {
                if (!isSavingProfile) {
                    profileSaveError = null
                    showCustomizeDialog = false
                }
            }
        )
    }

    activeLegalDoc?.let { doc ->
        LegalDocumentsDialog(
            initialDocument = doc,
            onDismiss = { activeLegalDoc = null }
        )
    }
}

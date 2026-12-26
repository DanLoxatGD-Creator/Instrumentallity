package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Panorama
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ProfileCustomizationStorage
import com.example.data.USERNAME_TAKEN_MESSAGE
import com.example.data.UserProfileCustomization
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import com.example.ui.theme.UsernameFontOption
import kotlinx.coroutines.delay

private val QUICK_PRONOUNS = listOf(
    "he/him",
    "she/her",
    "they/them",
    "he/they",
    "she/they",
    "any"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileCustomizationDialog(
    initialProfile: UserProfileCustomization,
    isSignedIn: Boolean = false,
    isSaving: Boolean = false,
    saveErrorMessage: String? = null,
    onCheckUsernameAvailable: suspend (String) -> Boolean = { true },
    onClearSaveError: () -> Unit = {},
    onPickAvatar: () -> Unit,
    onClearAvatar: () -> Unit,
    onPickBanner: () -> Unit,
    onClearBanner: () -> Unit,
    onSave: (UserProfileCustomization) -> Unit,
    onDismiss: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    var displayName by remember(initialProfile.displayName) { mutableStateOf(initialProfile.displayName) }
    var username by remember(initialProfile.username) { mutableStateOf(initialProfile.username) }
    var pronouns by remember(initialProfile.pronouns) { mutableStateOf(initialProfile.pronouns) }
    var bio by remember(initialProfile.bio) { mutableStateOf(initialProfile.bio) }
    var selectedFontKey by remember(initialProfile.usernameFontKey) { mutableStateOf(initialProfile.usernameFontKey) }
    var selectedFamilyTab by remember {
        mutableStateOf(UsernameFontOption.fromKey(initialProfile.usernameFontKey).familyGroup)
    }
    var usernameTaken by remember { mutableStateOf(false) }
    var checkingUsername by remember { mutableStateOf(false) }

    val initialHandleLower = remember(initialProfile.username) {
        ProfileCustomizationStorage.sanitizeUsername(initialProfile.username).lowercase()
    }

    LaunchedEffect(username, isSignedIn, initialHandleLower) {
        val currentLower = ProfileCustomizationStorage.sanitizeUsername(username).lowercase()
        if (!isSignedIn || currentLower.isEmpty() || currentLower == initialHandleLower) {
            usernameTaken = false
            checkingUsername = false
            return@LaunchedEffect
        }
        checkingUsername = true
        delay(350)
        val available = onCheckUsernameAvailable(currentLower)
        usernameTaken = !available
        checkingUsername = false
    }

    val effectiveUsernameError = when {
        usernameTaken -> USERNAME_TAKEN_MESSAGE
        !saveErrorMessage.isNullOrBlank() -> saveErrorMessage
        else -> null
    }

    var avatarBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var bannerBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(initialProfile.avatarLocalPath) {
        avatarBitmap = ProfileCustomizationStorage.loadLocalBitmap(initialProfile.avatarLocalPath, 512)
    }
    LaunchedEffect(initialProfile.bannerLocalPath) {
        bannerBitmap = ProfileCustomizationStorage.loadLocalBitmap(initialProfile.bannerLocalPath, 1024)
    }

    val selectedFont = UsernameFontOption.fromKey(selectedFontKey)
    val familyOptions = remember(selectedFamilyTab) {
        UsernameFontOption.entries.filter { it.familyGroup == selectedFamilyTab }
    }
    val previewHandle = remember(username, displayName) {
        val clean = ProfileCustomizationStorage.sanitizeUsername(username)
        if (clean.isNotEmpty()) "@$clean" else "@${displayName.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "producer" }}"
    }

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
                .widthIn(max = 680.dp)
                .heightIn(max = 640.dp)
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                .testTag("profile_customization_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(studioColors.panelHeader)
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Customize Account Profile",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Avatar, banner, username fonts (Readex Pro & Montserrat), bio & pronouns",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("profile_dialog_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                HorizontalDivider(color = studioColors.borderSubtle)

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Live Banner + Avatar Preview Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(10.dp))
                    ) {
                        val bBmp = bannerBitmap
                        if (bBmp != null) {
                            Image(
                                bitmap = bBmp.asImageBitmap(),
                                contentDescription = "Profile banner preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primaryContainer,
                                                MaterialTheme.colorScheme.secondaryContainer,
                                                MaterialTheme.colorScheme.surfaceVariant
                                            )
                                        )
                                    )
                            )
                        }

                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (initialProfile.bannerLocalPath != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    shape = CircleShape
                                ) {
                                    IconButton(
                                        onClick = onClearBanner,
                                        modifier = Modifier.testTag("profile_clear_banner_btn")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove Banner", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                TextButton(
                                    onClick = onPickBanner,
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("profile_pick_banner_btn")
                                ) {
                                    Icon(Icons.Default.Panorama, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Banner", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Avatar preview + pick button
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                    .clickable(onClick = onPickAvatar)
                                    .testTag("profile_avatar_preview")
                            ) {
                                val aBmp = avatarBitmap
                                if (aBmp != null) {
                                    Image(
                                        bitmap = aBmp.asImageBitmap(),
                                        contentDescription = "Profile photo preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = displayName.trim().take(2).uppercase().ifBlank { "PR" },
                                        fontFamily = ReadexProFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = onPickAvatar,
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("profile_pick_avatar_btn")
                                    ) {
                                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Photo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (initialProfile.avatarLocalPath != null) {
                                        IconButton(
                                            onClick = onClearAvatar,
                                            modifier = Modifier.testTag("profile_clear_avatar_btn")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Remove Photo", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Live Username Font Preview Strip
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(8.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = displayName.trim().ifBlank { "Producer" },
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (pronouns.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(5.dp)
                                    ) {
                                        Text(
                                            text = pronouns.trim(),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = previewHandle,
                                style = selectedFont.textStyle(14f),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Font: ${selectedFont.displayLabel}",
                                style = TabularNumeralStyle,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Display Name & Username
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(80) },
                            label = { Text("Display Name") },
                            placeholder = { Text("Your studio name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("profile_display_name_input")
                        )
                        OutlinedTextField(
                            value = username,
                            onValueChange = {
                                username = ProfileCustomizationStorage.sanitizeUsername(it)
                                usernameTaken = false
                                onClearSaveError()
                            },
                            label = { Text("Username (@handle)") },
                            placeholder = { Text("beatmaker") },
                            prefix = { Text("@") },
                            singleLine = true,
                            isError = effectiveUsernameError != null,
                            supportingText = {
                                when {
                                    effectiveUsernameError != null -> {
                                        Text(
                                            text = effectiveUsernameError,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.testTag("profile_username_taken_error")
                                        )
                                    }
                                    checkingUsername -> {
                                        Text(
                                            text = "Checking availability...",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("profile_username_input")
                        )
                    }

                    // Pronouns quick chips + custom input
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "PRONOUNS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QUICK_PRONOUNS.forEach { preset ->
                                FilterChip(
                                    selected = pronouns.equals(preset, ignoreCase = true),
                                    onClick = {
                                        pronouns = if (pronouns.equals(preset, ignoreCase = true)) "" else preset
                                    },
                                    label = { Text(preset, fontSize = 11.sp) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = pronouns,
                            onValueChange = { pronouns = it.take(40) },
                            label = { Text("Custom Pronouns") },
                            placeholder = { Text("e.g., they/them, she/her, he/him") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("profile_pronouns_input")
                        )
                    }

                    // Bio
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it.take(240) },
                        label = { Text("Bio (${bio.length}/240)") },
                        placeholder = { Text("Share your sound, genres, gear, or links...") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("profile_bio_input")
                    )

                    // Username Font Picker (Readex Pro All Type & Montserrat All Type)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "USERNAME FONT (READEX PRO ALL TYPE & MONTSERRAT ALL TYPE)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Readex Pro", "Montserrat").forEach { fam ->
                                val isSel = selectedFamilyTab == fam
                                Surface(
                                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .border(
                                            1.dp,
                                            if (isSel) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { selectedFamilyTab = fam }
                                        .testTag("profile_font_family_${fam.lowercase().replace(" ", "_")}")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                        Text(
                                            text = "$fam (All Types)",
                                            fontFamily = if (fam == "Montserrat") {
                                                com.example.ui.theme.MontserratFontFamily
                                            } else {
                                                com.example.ui.theme.ReadexProFullFontFamily
                                            },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            familyOptions.forEach { option ->
                                val isSelected = selectedFontKey == option.key
                                Surface(
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else studioColors.borderSubtle,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { selectedFontKey = option.key }
                                        .testTag("profile_font_opt_${option.key}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected font",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = option.displayLabel.removePrefix("$selectedFamilyTab "),
                                                style = option.textStyle(12f),
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = previewHandle,
                                                style = option.textStyle(9f),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = studioColors.borderSubtle)

                // Footer buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("profile_dialog_cancel_btn")
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onSave(
                                initialProfile.copy(
                                    displayName = displayName.trim().ifBlank { initialProfile.displayName.ifBlank { "Producer" } },
                                    username = ProfileCustomizationStorage.sanitizeUsername(username),
                                    pronouns = pronouns.trim().take(40),
                                    bio = bio.trim().take(240),
                                    usernameFontKey = selectedFontKey
                                )
                            )
                        },
                        enabled = !usernameTaken && !checkingUsername && !isSaving,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("profile_dialog_save_btn")
                    ) {
                        Text(if (isSaving) "Saving..." else "Save Profile")
                    }
                }
            }
        }
    }
}

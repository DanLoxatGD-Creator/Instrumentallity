package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily

enum class LegalDocumentType(
    val shortLabel: String,
    val fullTitle: String,
    val icon: ImageVector,
    val tabTag: String
) {
    EULA(
        shortLabel = "EULA",
        fullTitle = "End-User License Agreement",
        icon = Icons.Filled.Description,
        tabTag = "legal_tab_eula"
    ),
    PRIVACY_POLICY(
        shortLabel = "Privacy Policy",
        fullTitle = "Privacy Policy",
        icon = Icons.Filled.PrivacyTip,
        tabTag = "legal_tab_privacy"
    ),
    TERMS_OF_SERVICE(
        shortLabel = "Terms of Service",
        fullTitle = "Terms of Service",
        icon = Icons.Filled.Gavel,
        tabTag = "legal_tab_terms"
    )
}

@Immutable
private data class LegalSection(
    val heading: String,
    val body: String
)

private val EulaSections = listOf(
    LegalSection(
        heading = "1. License Grant (Closed Source)",
        body = "Instrumentallity is proprietary, closed-source software owned by Instrumentallity (All Rights Reserved). Subject to your compliance with this agreement, you are granted a limited, non-exclusive, non-transferable, revocable license to install and use the app for personal or commercial music production."
    ),
    LegalSection(
        heading = "2. Restrictions",
        body = "You may not copy, modify, redistribute, rent, lease, sublicense, reverse engineer, decompile, disassemble, or extract source code, DSP algorithms, bundled sound banks, drumbreaks, or visual assets from Instrumentallity without prior express written permission."
    ),
    LegalSection(
        heading = "3. Your Music & Output",
        body = "You retain full ownership of original songs, recordings, MIDI arrangements, and exported audio or video files you create using Instrumentallity. Bundled presets and sound banks remain licensed solely for use within your compositions and may not be repackaged or resold as standalone sample libraries."
    ),
    LegalSection(
        heading = "4. Updates & Termination",
        body = "Instrumentallity may release updates or security patches that modify features. Your license terminates automatically if you breach these terms, upon which you must stop using the software and delete any unauthorized copies."
    ),
    LegalSection(
        heading = "5. Disclaimer of Warranties",
        body = "To the maximum extent permitted by law, Instrumentallity is provided \"as is\" without warranties of any kind, whether express or implied, including merchantability, fitness for a particular purpose, or uninterrupted availability."
    )
)

private val PrivacyPolicySections = listOf(
    LegalSection(
        heading = "1. Information We Collect",
        body = "When you sign in with Google, Discord, E-mail, or Root, we process basic account identifiers (display name, e-mail address, provider user ID, and optional handle). In Offline Mode, no account data is collected."
    ),
    LegalSection(
        heading = "2. Verification Codes (Resend)",
        body = "On every account login, our server generates and sends a single-use 8-digit verification code to your e-mail address through Resend (resend.com). Codes, resends, cooldowns, and attempts are handled exclusively on the server as salted one-way scrypt hashes, expire after 10 minutes, and are never stored on your device or logged in plain text."
    ),
    LegalSection(
        heading = "3. Audio, Projects & Cloud Sync",
        body = "Your projects, audio tracks, drumsets, and MIDI data stay on your device by default. When you enable Cloud Sync or live collaboration, selected project data is securely transmitted and stored in Firebase Firestore under access rules tied to your authenticated account."
    ),
    LegalSection(
        heading = "4. Device Permissions",
        body = "Instrumentallity requests microphone access only when you record audio inside the DAW, and uses the system file/photo pickers for importing audio, MIDI, SoundFonts, or cover art without requesting broad storage access."
    ),
    LegalSection(
        heading = "5. How We Use & Share Data",
        body = "We use your information strictly to authenticate your account, deliver login verification codes, synchronize cloud projects, run requested AI Mastering analyses, and keep the service secure. We do not sell your personal information."
    ),
    LegalSection(
        heading = "6. Data Retention & Contact",
        body = "You can sign out at any time to clear your active session verification state. All cloud projects and profiles are strictly scoped to your authenticated producer account."
    )
)

private val TermsOfServiceSections = listOf(
    LegalSection(
        heading = "1. Acceptance of Terms",
        body = "By signing in, verifying your account, or using Instrumentallity, you agree to these Terms of Service, the EULA, and the Privacy Policy. If you do not agree, do not use the application."
    ),
    LegalSection(
        heading = "2. Accounts & Verification",
        body = "You are responsible for safeguarding your login credentials (Google, Discord, E-mail, or Root) and any 8-digit verification codes delivered to your e-mail. Each account login requires fresh verification."
    ),
    LegalSection(
        heading = "3. Acceptable Use",
        body = "You agree not to abuse cloud collaboration rooms, attempt unauthorized access to other producers' projects, upload unlawful or infringing material, or disrupt app services."
    ),
    LegalSection(
        heading = "4. Third-Party Services",
        body = "Sign-in providers (Google, Discord, Root), e-mail delivery (Resend), and cloud/AI infrastructure (Firebase) are operated under their own terms and privacy policies. Availability of external providers may affect sign-in or cloud sync."
    ),
    LegalSection(
        heading = "5. Suspension & Changes",
        body = "Shared content or accounts that violate these terms may be restricted or removed. We may update these terms as Instrumentallity evolves; continued use constitutes acceptance of the revised terms."
    ),
    LegalSection(
        heading = "6. Limitation of Liability",
        body = "To the extent permitted by applicable law, Instrumentallity shall not be liable for any indirect, incidental, or consequential damages, including loss of project data. Always maintain backups of important sessions."
    )
)

private fun sectionsFor(type: LegalDocumentType): List<LegalSection> = when (type) {
    LegalDocumentType.EULA -> EulaSections
    LegalDocumentType.PRIVACY_POLICY -> PrivacyPolicySections
    LegalDocumentType.TERMS_OF_SERVICE -> TermsOfServiceSections
}

@Composable
fun LegalDocumentsDialog(
    initialDocument: LegalDocumentType,
    onDismiss: () -> Unit
) {
    var selectedDoc by remember(initialDocument) { mutableStateOf(initialDocument) }
    val scrollState = rememberScrollState()
    val studioColors = LocalStudioColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 620.dp)
                .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(16.dp))
                .testTag("legal_documents_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(studioColors.panelHeader)
                        .padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = selectedDoc.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedDoc.fullTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = ReadexProFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Instrumentallity · Effective December 2026 · Closed Source",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("legal_dialog_close_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close legal document",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Segmented tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(studioColors.canvasInset)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LegalDocumentType.entries.forEach { doc ->
                        val isSelected = doc == selectedDoc
                        Surface(
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        studioColors.borderSubtle
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedDoc = doc }
                                .testTag(doc.tabTag)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = doc.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = ReadexProFontFamily,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = studioColors.borderSubtle)

                // Scrollable body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    sectionsFor(selectedDoc).forEach { section ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = section.heading,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = ReadexProFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = section.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "© 2026 Instrumentallity. All rights reserved.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(color = studioColors.borderSubtle)

                // Footer close CTA
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("legal_dialog_done_button")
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
}

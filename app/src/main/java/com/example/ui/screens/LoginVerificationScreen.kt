package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ResendVerificationManager
import com.example.data.VerificationCheckResult
import com.example.data.VerificationSendResult
import com.example.ui.components.InstrumentallityLogoPlate
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.ReadexProFontFamily
import com.example.ui.theme.TabularNumeralStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun LoginVerificationScreen(
    sessionKey: String,
    providerLabel: String,
    displayName: String,
    initialEmail: String?,
    onVerified: () -> Unit,
    onCancelSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val studioColors = LocalStudioColors.current
    val focusManager = LocalFocusManager.current
    val codeFocusRequester = remember { FocusRequester() }

    val validInitialEmail = remember(initialEmail) {
        initialEmail?.trim()?.takeIf { ResendVerificationManager.isValidEmail(it) }
    }
    val initialSnapshot = remember(sessionKey) {
        ResendVerificationManager.getChallengeSnapshot(context, sessionKey)
    }

    var emailInput by remember(sessionKey) {
        mutableStateOf(validInitialEmail ?: initialSnapshot?.recipientEmail.orEmpty())
    }
    var codeInput by remember(sessionKey) { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }
    var isEditingEmail by remember(sessionKey) { mutableStateOf(validInitialEmail == null && initialSnapshot == null) }
    var maskedTargetEmail by remember(sessionKey) { mutableStateOf(initialSnapshot?.maskedEmail) }
    var expiresAtMs by remember(sessionKey) { mutableLongStateOf(initialSnapshot?.expiresAtMs ?: 0L) }
    var cooldownUntilMs by remember(sessionKey) { mutableLongStateOf(initialSnapshot?.cooldownUntilMs ?: 0L) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var statusInfo by remember(sessionKey) { mutableStateOf<String?>(null) }
    var errorMessage by remember(sessionKey) { mutableStateOf<String?>(null) }
    var needsResendConfig by remember(sessionKey) { mutableStateOf(!ResendVerificationManager.isVerificationConfigured()) }
    var showDomainHelp by remember(sessionKey) { mutableStateOf(false) }
    var didAutoSend by remember(sessionKey) { mutableStateOf(false) }

    BackHandler { onCancelSignOut() }

    // Live 1-second timer for expiry & resend cooldown countdowns
    LaunchedEffect(expiresAtMs, cooldownUntilMs) {
        while (expiresAtMs > System.currentTimeMillis() || cooldownUntilMs > System.currentTimeMillis()) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
        nowMs = System.currentTimeMillis()
    }

    fun triggerSend(targetEmail: String, isResend: Boolean = false) {
        if (isSending) return
        val trimmed = targetEmail.trim()
        if (!ResendVerificationManager.isValidEmail(trimmed)) {
            errorMessage = "Enter a valid e-mail address to receive your 8-digit code."
            return
        }
        isSending = true
        errorMessage = null
        statusInfo = null
        showDomainHelp = false
        scope.launch {
            val result = ResendVerificationManager.sendVerificationCode(
                context = context,
                sessionKey = sessionKey,
                recipientEmail = trimmed,
                providerLabel = providerLabel,
                displayName = displayName,
                isResend = isResend
            )
            isSending = false
            when (result) {
                is VerificationSendResult.Sent -> {
                    needsResendConfig = false
                    showDomainHelp = false
                    maskedTargetEmail = result.maskedEmail
                    expiresAtMs = result.expiresAtMs
                    cooldownUntilMs = result.cooldownUntilMs
                    nowMs = System.currentTimeMillis()
                    isEditingEmail = false
                    codeInput = ""
                    statusInfo = "Sent an 8-digit code to ${result.maskedEmail}."
                    runCatching { codeFocusRequester.requestFocus() }
                }

                is VerificationSendResult.NeedsConfig -> {
                    needsResendConfig = true
                    errorMessage = result.message
                }

                is VerificationSendResult.Error -> {
                    showDomainHelp = result.isDomainRestriction
                    errorMessage = result.message
                }
            }
        }
    }

    fun triggerVerify(rawCode: String = codeInput) {
        if (isVerifying || isSending) return
        focusManager.clearFocus()
        isVerifying = true
        errorMessage = null
        scope.launch {
            val result = ResendVerificationManager.verifyCode(context, sessionKey, rawCode)
            isVerifying = false
            when (result) {
                is VerificationCheckResult.Verified -> {
                    errorMessage = null
                    onVerified()
                }

                is VerificationCheckResult.Invalid -> {
                    errorMessage = result.message
                }

                is VerificationCheckResult.Expired -> {
                    expiresAtMs = 0L
                    codeInput = ""
                    errorMessage = result.message
                }

                is VerificationCheckResult.Locked -> {
                    expiresAtMs = 0L
                    codeInput = ""
                    errorMessage = result.message
                }
            }
        }
    }

    // Automatically send the first 8-digit code when a verified e-mail is available and no active challenge exists
    LaunchedEffect(sessionKey, validInitialEmail) {
        if (didAutoSend) return@LaunchedEffect
        didAutoSend = true
        val existing = ResendVerificationManager.getChallengeSnapshot(context, sessionKey)
        val hasActiveChallenge = existing != null && existing.expiresAtMs > System.currentTimeMillis()
        if (hasActiveChallenge) {
            maskedTargetEmail = existing?.maskedEmail
            expiresAtMs = existing?.expiresAtMs ?: 0L
            cooldownUntilMs = existing?.cooldownUntilMs ?: 0L
            statusInfo = "Active code sent to ${existing?.maskedEmail}."
            return@LaunchedEffect
        }
        val autoEmail = validInitialEmail
        if (autoEmail != null && ResendVerificationManager.isVerificationConfigured()) {
            triggerSend(autoEmail)
        }
    }

    val cooldownSecondsLeft = ((cooldownUntilMs - nowMs + 999L) / 1000L).coerceAtLeast(0L)
    val expirySecondsLeft = ((expiresAtMs - nowMs + 999L) / 1000L).coerceAtLeast(0L)
    val hasActiveChallenge = expirySecondsLeft > 0L

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                InstrumentallityLogoPlate(
                    logoHeight = 24.dp,
                    cornerRadius = 10.dp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Provider verification badge
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        RoundedCornerShape(50)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "$providerLabel sign-in · Step 2 of 2",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.verification_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = ReadexProFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.verification_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Recipient email summary or input (when Discord/Root doesn't share email)
                if (isEditingEmail) {
                    Text(
                        text = stringResource(R.string.verification_email_prompt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text(stringResource(R.string.verification_email_label)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Email,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = { triggerSend(emailInput) }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("verification_email_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { triggerSend(emailInput) },
                        enabled = !isSending && emailInput.isNotBlank() && cooldownSecondsLeft == 0L,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("verification_send_code_button")
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (cooldownSecondsLeft > 0L) {
                                "Send Again in ${cooldownSecondsLeft}s"
                            } else {
                                stringResource(R.string.verification_send_code)
                            }
                        )
                    }
                } else {
                    Surface(
                        color = studioColors.canvasInset,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, studioColors.borderSubtle, RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MarkEmailRead,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = maskedTargetEmail ?: ResendVerificationManager.maskEmail(emailInput),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (validInitialEmail == null) {
                                TextButton(
                                    onClick = { isEditingEmail = true },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("verification_change_email_button")
                                ) {
                                    Text("Change")
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 8-digit code input backed directly by BasicTextField decorationBox for reliable IME & paste
                BasicTextField(
                    value = codeInput,
                    onValueChange = { updated ->
                        val digits = updated.filter { it.isDigit() }
                            .take(ResendVerificationManager.CODE_LENGTH)
                        codeInput = digits
                        if (errorMessage != null && digits.length < ResendVerificationManager.CODE_LENGTH) {
                            errorMessage = null
                        }
                    },
                    singleLine = true,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (codeInput.length == ResendVerificationManager.CODE_LENGTH) {
                                triggerVerify(codeInput)
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .focusRequester(codeFocusRequester)
                        .testTag("verification_code_input"),
                    decorationBox = { _ ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (index in 0 until ResendVerificationManager.CODE_LENGTH) {
                                val char = codeInput.getOrNull(index)
                                val isActiveSlot = index == codeInput.length && codeInput.length < ResendVerificationManager.CODE_LENGTH
                                if (index == 4) {
                                    Text(
                                        text = "–",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 1.dp)
                                    )
                                }
                                Surface(
                                    color = studioColors.canvasInset,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .border(
                                            width = if (isActiveSlot || char != null) 1.5.dp else 1.dp,
                                            color = when {
                                                isActiveSlot -> MaterialTheme.colorScheme.primary
                                                char != null -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                                else -> studioColors.borderSubtle
                                            },
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = char?.toString().orEmpty(),
                                            style = TabularNumeralStyle.copy(
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Expiration & resend status row
                if (hasActiveChallenge) {
                    val mins = expirySecondsLeft / 60L
                    val secs = expirySecondsLeft % 60L
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "Code expires in %02d:%02d", mins, secs),
                            style = TabularNumeralStyle.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.verification_code_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Info banner
                AnimatedVisibility(visible = statusInfo != null && errorMessage == null) {
                    statusInfo?.let { msg ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                    RoundedCornerShape(10.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Error / Resend setup guidance banner
                AnimatedVisibility(visible = errorMessage != null || needsResendConfig) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                                RoundedCornerShape(10.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = errorMessage
                                        ?: "Verification and Resend run strictly on the server. Deploy server/otp/ and set VERIFICATION_API_BASE_URL in AI Studio Secrets.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (needsResendConfig || showDomainHelp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (needsResendConfig) {
                                        OutlinedButton(
                                            onClick = {
                                                ResendVerificationManager.openExternalUrl(
                                                    context,
                                                    ResendVerificationManager.RESEND_API_KEYS_URL
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("open_resend_api_keys_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("API Keys", maxLines = 1)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            ResendVerificationManager.openExternalUrl(
                                                context,
                                                ResendVerificationManager.RESEND_DOMAINS_URL
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("open_resend_domains_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Domains", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Primary verify CTA
                Button(
                    onClick = { triggerVerify(codeInput) },
                    enabled = codeInput.length == ResendVerificationManager.CODE_LENGTH && !isSending && !isVerifying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("verify_code_submit_button")
                ) {
                    if (isVerifying) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (isVerifying) "Verifying..." else stringResource(R.string.verification_verify_submit),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Resend code button
                OutlinedButton(
                    onClick = {
                        val target = validInitialEmail ?: emailInput.trim()
                        if (ResendVerificationManager.isValidEmail(target)) {
                            triggerSend(target, isResend = true)
                        } else {
                            isEditingEmail = true
                        }
                    },
                    enabled = !isSending && !isVerifying && cooldownSecondsLeft == 0L,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("resend_code_button")
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (cooldownSecondsLeft > 0L) {
                            "Resend Code (${cooldownSecondsLeft}s)"
                        } else {
                            stringResource(R.string.verification_resend_code)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = studioColors.borderSubtle)
                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = onCancelSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("verification_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.verification_switch_account))
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.verification_resend_powered),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

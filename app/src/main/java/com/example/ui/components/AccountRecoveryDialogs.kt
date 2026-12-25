package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.util.AccountRecoveryManager
import com.example.util.PendingRecoveryRequest

internal fun copyRecoveryTextToClipboard(
    context: Context,
    label: String,
    text: String,
    sensitive: Boolean
) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    if (sensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        clip.description.extras = PersistableBundle().apply {
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
    }
    clipboard.setPrimaryClip(clip)
}

@Composable
fun RetrieveAccountDialog(
    title: String = "Retrieve Your Account",
    subtitle: String = "Enter your Recovery Code or Recovery Password, then finish signing in with Google (same or new account) to restore your profile and saved phrases. Hardware-bound E2EE message keys remain device-bound.",
    confirmLabel: String = "Continue to Google Sign-In",
    isBusy: Boolean = false,
    externalError: String? = null,
    onClearExternalError: () -> Unit = {},
    onDismiss: () -> Unit,
    onSubmit: (PendingRecoveryRequest) -> Unit
) {
    var useCodeMode by remember { mutableStateOf(true) }
    var fullCodeInput by remember { mutableStateOf("") }
    var vaultIdInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val displayError = localError ?: externalError

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Outlined.Key,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = useCodeMode,
                        onClick = {
                            useCodeMode = true
                            localError = null
                            onClearExternalError()
                        },
                        label = { Text("Recovery Code") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("recovery_mode_code_chip")
                    )
                    FilterChip(
                        selected = !useCodeMode,
                        onClick = {
                            useCodeMode = false
                            localError = null
                            onClearExternalError()
                        },
                        label = { Text("Password") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("recovery_mode_password_chip")
                    )
                }

                if (useCodeMode) {
                    OutlinedTextField(
                        value = fullCodeInput,
                        onValueChange = {
                            fullCodeInput = it
                            localError = null
                            onClearExternalError()
                        },
                        label = { Text("20-Character Recovery Code") },
                        placeholder = { Text("XXXX-XXXX-XXXX-XXXX-XXXX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        supportingText = {
                            Text("Case-insensitive; dashes are optional.")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_code_input")
                    )
                } else {
                    OutlinedTextField(
                        value = vaultIdInput,
                        onValueChange = {
                            vaultIdInput = it
                            localError = null
                            onClearExternalError()
                        },
                        label = { Text("8-Character Recovery ID") },
                        placeholder = { Text("XXXX-XXXX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        supportingText = {
                            Text("Shown on your Account Recovery card in Profile.")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_vault_id_input")
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            localError = null
                            onClearExternalError()
                        },
                        label = { Text("Recovery Password") },
                        singleLine = true,
                        visualTransformation = if (showPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = if (showPassword) "Hide password" else "Show password"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_password_input")
                    )
                }

                if (!displayError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = displayError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = AccountRecoveryManager.parsePendingRequest(
                        useCodeMode = useCodeMode,
                        fullCodeInput = fullCodeInput,
                        vaultIdInput = vaultIdInput,
                        passwordInput = passwordInput
                    )
                    parsed.onSuccess { req ->
                        localError = null
                        onSubmit(req)
                    }.onFailure { err ->
                        localError = err.message ?: "Check your recovery details and try again."
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("confirm_retrieve_account_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SetupRecoveryDialog(
    initialVaultId: String = "",
    isBusy: Boolean = false,
    externalError: String? = null,
    onClearExternalError: () -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (
        recoveryType: String,
        vaultId: String,
        secret: String,
        hint: String,
        onSaved: (String) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    var useCodeMode by remember { mutableStateOf(true) }
    var vaultId by remember {
        mutableStateOf(
            AccountRecoveryManager.normalizeVaultId(initialVaultId)
                .takeIf { it.length >= 6 }
                ?: AccountRecoveryManager.generateVaultId()
        )
    }
    var generatedCode by remember {
        mutableStateOf(AccountRecoveryManager.generateFullRecoveryCode(vaultId))
    }
    var copiedFeedback by remember { mutableStateOf(false) }

    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    val displayError = validationError ?: externalError

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Set Up Account Recovery",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Back up your profile, languages, interests, theme settings, and saved phrases in an encrypted vault. LinguaLink never stores your code or password in plain text.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = useCodeMode,
                        onClick = {
                            useCodeMode = true
                            validationError = null
                            onClearExternalError()
                            copiedFeedback = false
                        },
                        label = { Text("Generated Code") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_recovery_code_chip")
                    )
                    FilterChip(
                        selected = !useCodeMode,
                        onClick = {
                            useCodeMode = false
                            validationError = null
                            onClearExternalError()
                            copiedFeedback = false
                        },
                        label = { Text("Custom Password") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_recovery_password_chip")
                    )
                }

                if (useCodeMode) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Your 20-Character Recovery Code",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = generatedCode,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("generated_recovery_code_text")
                            )
                            Text(
                                text = "Recovery ID: ${AccountRecoveryManager.formatVaultId(vaultId)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                copyRecoveryTextToClipboard(
                                    context = context,
                                    label = "LinguaLink Recovery Code",
                                    text = generatedCode,
                                    sensitive = true
                                )
                                copiedFeedback = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_generated_code_button")
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (copiedFeedback) "Copied" else "Copy")
                        }
                        OutlinedButton(
                            onClick = {
                                val nextId = AccountRecoveryManager.generateVaultId()
                                vaultId = nextId
                                generatedCode = AccountRecoveryManager.generateFullRecoveryCode(nextId)
                                validationError = null
                                onClearExternalError()
                                copiedFeedback = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("regenerate_code_button")
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Code")
                        }
                    }

                    Text(
                        text = "Save this code offline in a safe place. It will not be shown again after closing this dialog.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Recovery ID (needed with password)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = AccountRecoveryManager.formatVaultId(vaultId),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            IconButton(
                                onClick = {
                                    copyRecoveryTextToClipboard(
                                        context = context,
                                        label = "LinguaLink Recovery ID",
                                        text = AccountRecoveryManager.formatVaultId(vaultId),
                                        sensitive = false
                                    )
                                    copiedFeedback = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy Recovery ID"
                                )
                            }
                        }
                    }
                    if (copiedFeedback) {
                        Text(
                            text = "Recovery ID copied.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            validationError = null
                            onClearExternalError()
                        },
                        label = { Text("Create Password (min 8 chars)") },
                        singleLine = true,
                        isError = password.isNotEmpty() && password.length < 8,
                        supportingText = {
                            when {
                                password.isEmpty() -> Text("Use at least 8 characters.")
                                password.length < 8 -> Text("${password.length} / 8 characters needed.")
                                else -> Text(
                                    "Length looks good.",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        visualTransformation = if (showPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = if (showPassword) "Hide password" else "Show password"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_recovery_password_input")
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            validationError = null
                            onClearExternalError()
                        },
                        label = { Text("Confirm Password") },
                        singleLine = true,
                        isError = confirmPassword.isNotEmpty() && confirmPassword != password,
                        supportingText = {
                            when {
                                confirmPassword.isEmpty() -> Unit
                                confirmPassword != password -> Text("Passwords do not match yet.")
                                password.length >= 8 -> Text(
                                    "Passwords match.",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        visualTransformation = if (showPassword) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_recovery_confirm_password_input")
                    )

                    OutlinedTextField(
                        value = hint,
                        onValueChange = {
                            hint = it.take(60)
                            validationError = null
                            onClearExternalError()
                        },
                        label = { Text("Optional Hint (do not include password)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_recovery_hint_input")
                    )
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Note: Google Sign-In is still required to sign in, and hardware-bound E2EE direct-message keys cannot be exported.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!displayError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_recovery_error_banner")
                    ) {
                        Text(
                            text = displayError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (useCodeMode) {
                        val clean = AccountRecoveryManager.normalizeCode(generatedCode)
                        val vid = clean.take(8)
                        val secretPart = clean.drop(8)
                        validationError = null
                        onClearExternalError()
                        onSave("CODE", vid, secretPart, "") {
                            onDismiss()
                        }
                    } else {
                        when {
                            password.length < 8 -> {
                                validationError = "Password must be at least 8 characters."
                            }
                            password != confirmPassword -> {
                                validationError = "Passwords do not match."
                            }
                            hint.isNotBlank() && hint.contains(password, ignoreCase = true) -> {
                                validationError = "Do not put your password inside the hint."
                            }
                            else -> {
                                validationError = null
                                onClearExternalError()
                                onSave("PASSWORD", vaultId, password, hint.trim()) {
                                    onDismiss()
                                }
                            }
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("save_recovery_setup_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Encrypting & Saving...")
                } else {
                    Text("Save Encrypted Vault")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy
            ) {
                Text("Cancel")
            }
        }
    )
}

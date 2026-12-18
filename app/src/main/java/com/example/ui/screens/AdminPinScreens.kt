package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.BootstrapStatus
import com.example.data.model.OwnerPinMeta
import com.example.data.remote.PinVerifyOutcome
import com.example.ui.components.DeerScentsLogoBadge
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import kotlinx.coroutines.delay

@Composable
fun AdminPinAuthScreen(
    isAuthorizedAdmin: Boolean,
    isEmailVerified: Boolean,
    bootstrapStatus: BootstrapStatus?,
    ownerEmail: String?,
    ownerPinMeta: OwnerPinMeta?,
    isLoadingMeta: Boolean,
    onClaimInitialSuperAdmin: (pin: String, onDone: (Result<Unit>) -> Unit) -> Unit,
    onSetupPin: (pin: String, onDone: (Result<Unit>) -> Unit) -> Unit,
    onVerifyPin: (pin: String, onOutcome: (PinVerifyOutcome) -> Unit) -> Unit,
    onUnlockedSuccess: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onCancel() }

    val canClaimInitial = !isAuthorizedAdmin && isEmailVerified && bootstrapStatus?.claimed == false

    if (!isAuthorizedAdmin && !canClaimInitial) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Filled.Shield, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(56.dp))
            Spacer(Modifier.height(12.dp))
            Text("Access Denied", style = MaterialTheme.typography.headlineSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold))
            Text(
                if (bootstrapStatus?.claimed == true) {
                    "Super Admin ownership is already assigned. Contact the Super Admin for role-based access."
                } else {
                    "Super Admin setup requires a verified Google account."
                },
                style = MaterialTheme.typography.bodyMedium.copy(color = PureWhite.copy(alpha = 0.72f)),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onCancel, colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep)) {
                Text("Return to Profile", fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    if (canClaimInitial) {
        InitialSuperAdminClaimView(
            ownerEmail = ownerEmail,
            onClaimInitialSuperAdmin = onClaimInitialSuperAdmin,
            onUnlockedSuccess = onUnlockedSuccess,
            onCancel = onCancel,
            modifier = modifier
        )
        return
    }

    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var nowEpochSec by remember { mutableLongStateOf(System.currentTimeMillis() / 1000L) }

    val lockedUntilSec = ownerPinMeta?.lockedUntil?.seconds ?: 0L
    val remainingLockSec = (lockedUntilSec - nowEpochSec).coerceAtLeast(0L)
    val isLockedOut = remainingLockSec > 0L

    LaunchedEffect(lockedUntilSec) {
        while ((lockedUntilSec - (System.currentTimeMillis() / 1000L)) > 0L) {
            nowEpochSec = System.currentTimeMillis() / 1000L
            delay(1000L)
        }
        nowEpochSec = System.currentTimeMillis() / 1000L
    }

    val isFirstSetup = ownerPinMeta == null || !ownerPinMeta.initialized

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ObsidianBlack, RoyalBlueDeep, ObsidianBlack)))
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DeerScentsLogoBadge(size = 76.dp)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = LuxuryGold, modifier = Modifier.size(18.dp))
            Text(
                text = "OWNER SECURITY VAULT",
                style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGold, fontWeight = FontWeight.Bold)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (isFirstSetup) "Create Owner Admin PIN" else "Enter Private Admin PIN",
            style = MaterialTheme.typography.headlineMedium.copy(color = PureWhite, fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center
        )
        Text(
            text = "Verified Account: ${ownerEmail ?: "Owner"}",
            style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(20.dp))

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isLoadingMeta) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = LuxuryGold, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Checking server security status...", color = PureWhite)
                    }
                } else if (isFirstSetup) {
                    Text(
                        text = "First-time setup: Choose a private 4 to 8 digit PIN. It is salted with PBKDF2-HMAC-SHA256 and verified via SHA-256 on Firebase servers—never stored in plain text.",
                        style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.78f))
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { next ->
                            pinInput = next.filter { it.isDigit() }.take(8)
                            errorMessage = null
                        },
                        label = { Text("Create Private PIN (4–8 digits)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuxuryGold,
                            unfocusedBorderColor = PureWhite.copy(alpha = 0.35f),
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                            focusedLabelColor = LuxuryGold,
                            unfocusedLabelColor = PureWhite.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("admin_pin_create_input")
                    )
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { next ->
                            confirmPinInput = next.filter { it.isDigit() }.take(8)
                            errorMessage = null
                        },
                        label = { Text("Confirm Private PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuxuryGold,
                            unfocusedBorderColor = PureWhite.copy(alpha = 0.35f),
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                            focusedLabelColor = LuxuryGold,
                            unfocusedLabelColor = PureWhite.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("admin_pin_confirm_input")
                    )
                } else {
                    if (isLockedOut) {
                        Surface(
                            color = CrimsonError.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CrimsonError),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val mins = remainingLockSec / 60L
                            val secs = remainingLockSec % 60L
                            Text(
                                text = "Server Lockout Active: Too many wrong attempts. Try again in %02d:%02d.".format(mins, secs),
                                style = MaterialTheme.typography.bodySmall.copy(color = PureWhite, fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else if ((ownerPinMeta?.failedAttempts ?: 0L) > 0L) {
                        Text(
                            text = "Failed attempts recorded on server: ${ownerPinMeta?.failedAttempts}/5",
                            style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGold)
                        )
                    }

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { next ->
                            pinInput = next.filter { it.isDigit() }.take(8)
                            errorMessage = null
                        },
                        enabled = !isLockedOut && !busy,
                        label = { Text("Enter Private PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuxuryGold,
                            unfocusedBorderColor = PureWhite.copy(alpha = 0.35f),
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                            focusedLabelColor = LuxuryGold,
                            unfocusedLabelColor = PureWhite.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("admin_pin_login_input")
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall.copy(color = CrimsonError, fontWeight = FontWeight.SemiBold)
                    )
                }

                Button(
                    onClick = {
                        if (isFirstSetup) {
                            if (pinInput.length !in 4..8) {
                                errorMessage = "PIN must be between 4 and 8 digits."
                                return@Button
                            }
                            if (pinInput != confirmPinInput) {
                                errorMessage = "PIN confirmation does not match."
                                return@Button
                            }
                            val pinCopy = pinInput
                            pinInput = ""
                            confirmPinInput = ""
                            busy = true
                            onSetupPin(pinCopy) { res ->
                                busy = false
                                res.onSuccess { onUnlockedSuccess() }
                                    .onFailure { errorMessage = it.message ?: "Setup failed" }
                            }
                        } else {
                            if (pinInput.length !in 4..8) {
                                errorMessage = "Enter your 4–8 digit PIN."
                                return@Button
                            }
                            val pinCopy = pinInput
                            pinInput = ""
                            busy = true
                            onVerifyPin(pinCopy) { outcome ->
                                busy = false
                                when (outcome) {
                                    is PinVerifyOutcome.Unlocked -> onUnlockedSuccess()
                                    is PinVerifyOutcome.InvalidPin ->
                                        errorMessage = "Incorrect PIN. ${outcome.attemptsRemaining} attempts left before 15m server lockout."
                                    is PinVerifyOutcome.LockedOut ->
                                        errorMessage = "Temporarily locked for 15 minutes due to repeated incorrect PIN attempts."
                                    is PinVerifyOutcome.RateLimited ->
                                        errorMessage = outcome.message
                                    is PinVerifyOutcome.Error ->
                                        errorMessage = outcome.message
                                }
                            }
                        }
                    },
                    enabled = !isLoadingMeta && !busy && !isLockedOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LuxuryGold,
                        contentColor = RoyalBlueDeep
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_pin_submit_button")
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            busy -> "Verifying on Server..."
                            isFirstSetup -> "Create PIN & Open Admin Panel"
                            else -> "Verify PIN & Unlock"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        pinInput = ""
                        confirmPinInput = ""
                        onCancel()
                    },
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.3f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

@Composable
fun ChangeAdminPinDialog(
    onDismiss: () -> Unit,
    onChangePin: (currentPin: String, newPin: String, onDone: (Result<Unit>) -> Unit) -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmNewPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Private Admin PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Enter your current PIN for server verification, then set a new 4–8 digit PIN.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { currentPin = it.filter { ch -> ch.isDigit() }.take(8); errorText = null },
                    label = { Text("Current PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter { ch -> ch.isDigit() }.take(8); errorText = null },
                    label = { Text("New PIN (4–8 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                OutlinedTextField(
                    value = confirmNewPin,
                    onValueChange = { confirmNewPin = it.filter { ch -> ch.isDigit() }.take(8); errorText = null },
                    label = { Text("Confirm New PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                if (!errorText.isNullOrBlank()) {
                    Text(errorText ?: "", style = MaterialTheme.typography.bodySmall.copy(color = CrimsonError))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (currentPin.length !in 4..8 || newPin.length !in 4..8) {
                        errorText = "Both PINs must be 4–8 digits."
                        return@Button
                    }
                    if (newPin != confirmNewPin) {
                        errorText = "New PIN confirmation does not match."
                        return@Button
                    }
                    val curCopy = currentPin
                    val newCopy = newPin
                    currentPin = ""
                    newPin = ""
                    confirmNewPin = ""
                    busy = true
                    onChangePin(curCopy, newCopy) { res ->
                        busy = false
                        res.onSuccess { onDismiss() }
                            .onFailure { errorText = it.message ?: "PIN update failed" }
                    }
                },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
            ) {
                Text(if (busy) "Updating..." else "Update PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun InitialSuperAdminClaimView(
    ownerEmail: String?,
    onClaimInitialSuperAdmin: (pin: String, onDone: (Result<Unit>) -> Unit) -> Unit,
    onUnlockedSuccess: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var phraseInput by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ObsidianBlack, RoyalBlueDeep, ObsidianBlack)))
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        DeerScentsLogoBadge(size = 76.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "INITIAL SUPER ADMIN SETUP",
            style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGold, fontWeight = FontWeight.Bold)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Claim Super Admin Ownership",
            style = MaterialTheme.typography.headlineMedium.copy(color = PureWhite, fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center
        )
        Text(
            text = "Signed-in Verified Account: ${ownerEmail ?: "Unknown"}",
            style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "One-time ownership initialization: No email or password is hardcoded. Claiming binds this verified UID in Firestore security rules and locks future claims permanently.",
                    style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.8f))
                )
                OutlinedTextField(
                    value = phraseInput,
                    onValueChange = { phraseInput = it.uppercase(); errorMessage = null },
                    label = { Text("Type CLAIM SUPER ADMIN to confirm") },
                    singleLine = true,
                    colors = darkGoldFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("claim_super_admin_phrase")
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it.filter { ch -> ch.isDigit() }.take(8); errorMessage = null },
                    label = { Text("Create 2FA Master PIN (4–8 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    colors = darkGoldFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("claim_super_admin_pin")
                )
                OutlinedTextField(
                    value = confirmPinInput,
                    onValueChange = { confirmPinInput = it.filter { ch -> ch.isDigit() }.take(8); errorMessage = null },
                    label = { Text("Confirm 2FA Master PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    colors = darkGoldFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("claim_super_admin_pin_confirm")
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage ?: "", style = MaterialTheme.typography.bodySmall.copy(color = CrimsonError, fontWeight = FontWeight.SemiBold))
                }
                Button(
                    onClick = {
                        if (phraseInput.trim() != "CLAIM SUPER ADMIN") {
                            errorMessage = "Type CLAIM SUPER ADMIN to authorize ownership."
                            return@Button
                        }
                        if (pinInput.length !in 4..8 || pinInput != confirmPinInput) {
                            errorMessage = "Enter and confirm a matching 4–8 digit PIN."
                            return@Button
                        }
                        val pinCopy = pinInput
                        pinInput = ""; confirmPinInput = ""
                        busy = true
                        onClaimInitialSuperAdmin(pinCopy) { res ->
                            busy = false
                            res.onSuccess { onUnlockedSuccess() }
                                .onFailure { errorMessage = it.message ?: "Super Admin claim failed" }
                        }
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("claim_super_admin_submit")
                ) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (busy) "Claiming & Securing..." else "Claim Super Admin & Set 2FA PIN", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.3f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

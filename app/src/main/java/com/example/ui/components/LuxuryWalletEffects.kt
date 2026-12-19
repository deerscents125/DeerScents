package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CormorantGaramondFamily
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldBright
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.util.QrCodeHelper
import com.example.util.WalletAuthHelper
import com.example.util.formatNumber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class GoldParticle(
    val angle: Float,
    val speed: Float,
    val radius: Float,
    val color: Color
)

@Composable
fun GoldParticleBurstOverlay(
    triggerKey: Int,
    label: String? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val progress = remember { Animatable(1f) }
    val particles = remember(triggerKey) {
        val rng = Random(triggerKey.coerceAtLeast(1) * 9973)
        List(38) {
            GoldParticle(
                angle = (rng.nextFloat() * 2f * PI).toFloat(),
                speed = 0.25f + rng.nextFloat() * 0.72f,
                radius = 3.5f + rng.nextFloat() * 6f,
                color = when (rng.nextInt(4)) {
                    0 -> LuxuryGoldBright
                    1 -> LuxuryGold
                    2 -> Color(0xFFFFEBA8)
                    else -> ElectricCyan
                }
            )
        }
    }

    LaunchedEffect(triggerKey) {
        if (triggerKey > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing)
            )
        }
    }

    if (progress.value < 0.99f) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = progress.value
                val cx = size.width / 2f
                val cy = size.height * 0.36f
                val maxDist = size.minDimension * 0.56f
                particles.forEach { pt ->
                    val dist = maxDist * pt.speed * p
                    val gravity = 120f * p * p
                    val x = cx + cos(pt.angle) * dist
                    val y = cy + sin(pt.angle) * dist + gravity
                    val alpha = (1f - p).coerceIn(0f, 1f)
                    drawCircle(
                        color = pt.color.copy(alpha = alpha),
                        radius = pt.radius * (1f - p * 0.35f),
                        center = Offset(x, y)
                    )
                }
            }
            if (!label.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianSurface.copy(alpha = (1f - progress.value * 0.8f).coerceIn(0f, 0.95f)),
                    border = BorderStroke(1.dp, LuxuryGold.copy(alpha = (1f - progress.value).coerceIn(0f, 1f)))
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = LuxuryGoldBright,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedCoinBalanceText(
    coins: Long,
    modifier: Modifier = Modifier
) {
    val safeTarget = coins.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
    val animated by animateIntAsState(
        targetValue = safeTarget,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "wallet_balance_counter"
    )
    Text(
        text = "${formatNumber(animated.toLong())} Coins",
        style = MaterialTheme.typography.displayLarge.copy(
            fontFamily = CormorantGaramondFamily,
            fontSize = 38.sp,
            lineHeight = 44.sp,
            color = PureWhite,
            fontWeight = FontWeight.Bold
        ),
        modifier = modifier
    )
}

@Composable
fun WalletSkeletonLoader(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "wallet_shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer_shift"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            ObsidianSurface,
            RoyalBlue.copy(alpha = 0.55f),
            LuxuryGold.copy(alpha = 0.14f),
            ObsidianSurface
        ),
        start = Offset(shift, 0f),
        end = Offset(shift + 320f, 160f)
    )
    Column(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(172.dp).clip(RoundedCornerShape(22.dp)).background(brush))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(4) {
                Box(modifier = Modifier.weight(1f).height(76.dp).clip(RoundedCornerShape(16.dp)).background(brush))
            }
        }
        repeat(3) {
            Box(modifier = Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(14.dp)).background(brush))
        }
    }
}

@Composable
fun WalletEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(LuxuryGold.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = LuxuryGoldBright, modifier = Modifier.size(26.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(color = PureWhite, fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.72f), lineHeight = 19.sp),
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun LuxuryQrCard(
    deerId: String,
    displayName: String,
    modifier: Modifier = Modifier
) {
    val payload = remember(deerId) { QrCodeHelper.buildPaymentPayload(deerId) }
    val matrix = remember(payload) { QrCodeHelper.encode(payload) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ObsidianBlack,
        border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(LuxuryGoldBright, RoyalBlue, LuxuryGold))),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.QrCode2, contentDescription = null, tint = LuxuryGold, modifier = Modifier.size(18.dp))
                Text(
                    text = "DEER SCENTS MEMBER QR",
                    style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                )
            }
            Box(
                modifier = Modifier
                    .size(212.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PureWhite)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                if (matrix != null) {
                    Canvas(modifier = Modifier.fillMaxSize().aspectRatio(1f)) {
                        val cell = size.width / matrix.size.toFloat()
                        for (y in 0 until matrix.size) {
                            for (x in 0 until matrix.size) {
                                if (matrix.get(x, y)) {
                                    drawRect(
                                        color = ObsidianBlack,
                                        topLeft = Offset(x * cell, y * cell),
                                        size = Size(cell + 0.5f, cell + 0.5f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text("QR unavailable", color = ObsidianBlack, style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(
                text = displayName,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = CormorantGaramondFamily,
                    fontSize = 22.sp,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                )
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.55f))
            ) {
                Text(
                    text = deerId,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        color = LuxuryGoldBright,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun ClosedLoopTermsSheet(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Gavel, contentDescription = null, tint = LuxuryGold)
                Text(
                    "Deer Coin Terms & Notice",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = CormorantGaramondFamily,
                        fontSize = 22.sp,
                        color = LuxuryGoldBright,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Closed-Loop Store Credit Only: Deer Coins are loyalty/promotional credits redeemable strictly inside the Deer Scents app for perfume discounts, free delivery, and exclusive gifts.",
                    style = MaterialTheme.typography.bodySmall.copy(color = PureWhite, lineHeight = 19.sp)
                )
                Text(
                    text = "No Cash Value / No Withdrawal: Deer Coins have zero cash value and can never be withdrawn, sold for cash, or exchanged as currency or bank balance.",
                    style = MaterialTheme.typography.bodySmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.SemiBold, lineHeight = 19.sp)
                )
                Text(
                    text = "اردو وضاحت: ڈیئر کوائنز صرف ڈیئر سینٹس ایپ کے اندر پرفیوم ڈسکاؤنٹ اور گفٹس کے لیے ہیں۔ ان کی کوئی نقد قیمت نہیں اور یہ رقم کی صورت میں نکلوائے نہیں جا سکتے۔",
                    style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.88f), lineHeight = 22.sp)
                )
                Text(
                    text = "Transfers & Integrity: All member-to-member transfers are atomic, logged on an immutable ledger, subject to admin limits/fees, and monitored for fraud. Future automatic purchases will use Google Play Billing.",
                    style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.72f), lineHeight = 18.sp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep)
            ) {
                Text("Understood", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun WalletPinGateDialog(
    hasExistingPin: Boolean,
    verifyPin: (String) -> Boolean,
    onCreatePin: (String, onDone: (Result<Unit>) -> Unit) -> Unit,
    onAuthenticated: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val canBiometric = remember(context) { WalletAuthHelper.canUseBiometricPrompt(context) }
    var pinInput by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = LuxuryGold)
                Text(
                    text = if (hasExistingPin) "Verify Wallet Security" else "Create Wallet PIN",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = CormorantGaramondFamily,
                        fontSize = 22.sp,
                        color = LuxuryGoldBright,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (hasExistingPin) {
                        "Enter your Wallet PIN or confirm with device biometric to authorize this transfer."
                    } else {
                        "Set a 4–6 digit Wallet PIN to protect outgoing Deer Coin transfers."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.8f), lineHeight = 18.sp)
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { pinInput = it; errorText = null } },
                    label = { Text(if (hasExistingPin) "Wallet PIN" else "New PIN (4-6 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LuxuryGold,
                        unfocusedBorderColor = PureWhite.copy(alpha = 0.3f),
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedLabelColor = LuxuryGold,
                        unfocusedLabelColor = PureWhite.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("wallet_pin_input")
                )
                if (!hasExistingPin) {
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { confirmPin = it; errorText = null } },
                        label = { Text("Confirm New PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuxuryGold,
                            unfocusedBorderColor = PureWhite.copy(alpha = 0.3f),
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                            focusedLabelColor = LuxuryGold,
                            unfocusedLabelColor = PureWhite.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("wallet_pin_confirm_input")
                    )
                }
                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(color = CrimsonError)
                    )
                }
                if (hasExistingPin && canBiometric) {
                    OutlinedButton(
                        onClick = {
                            WalletAuthHelper.showBiometricPrompt(
                                context = context,
                                title = "Authorize Deer Coin Transfer",
                                subtitle = "Verify your identity to send Deer Coins",
                                onSuccess = onAuthenticated,
                                onFallbackToPin = { msg -> errorText = msg }
                            )
                        },
                        border = BorderStroke(1.dp, ElectricCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                        modifier = Modifier.fillMaxWidth().testTag("wallet_biometric_button")
                    ) {
                        Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Use Fingerprint / Biometric", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (hasExistingPin) {
                        if (verifyPin(pinInput)) {
                            onAuthenticated()
                        } else {
                            errorText = "Incorrect Wallet PIN. Please try again."
                        }
                    } else {
                        when {
                            pinInput.length < 4 -> errorText = "PIN must be at least 4 digits."
                            pinInput != confirmPin -> errorText = "PINs do not match."
                            else -> {
                                saving = true
                                onCreatePin(pinInput) { res ->
                                    saving = false
                                    res.onSuccess { onAuthenticated() }
                                        .onFailure { errorText = it.message ?: "Could not save PIN" }
                                }
                            }
                        }
                    }
                },
                enabled = !saving,
                colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                modifier = Modifier.testTag("wallet_pin_submit_button")
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (hasExistingPin) "Authorize" else if (saving) "Saving..." else "Set PIN & Continue", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PureWhite.copy(alpha = 0.78f))
            }
        }
    )
}

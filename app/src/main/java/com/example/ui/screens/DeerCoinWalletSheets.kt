package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.CoinPackage
import com.example.data.model.DeerCoinEconomyDefaults
import com.example.data.model.PaymentProviderId
import com.example.data.model.TransferReceipt
import com.example.data.model.UserProfile
import com.example.data.model.WalletDirectoryEntry
import com.example.ui.components.LuxuryQrCard
import com.example.ui.components.WalletPinGateDialog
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
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.WarmAmber
import com.example.util.ImageCompressHelper
import com.example.util.QrCodeHelper
import com.example.util.formatNumber
import com.example.util.formatPkr
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiveCoinsSheet(
    currentUserId: String,
    profile: UserProfile?,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val deerId = profile?.deerId() ?: DeerCoinEconomyDefaults.buildReferralCode(currentUserId)
    val displayName = profile?.displayName?.ifBlank { "Deer Scents Member" } ?: "Deer Scents Member"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Receive Deer Coins",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = CormorantGaramondFamily,
                    color = LuxuryGoldBright,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = "Show your QR code or share your Deer ID so verified members can send coins straight to your wallet.",
                style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.74f), lineHeight = 18.sp),
                textAlign = TextAlign.Center
            )
            LuxuryQrCard(deerId = deerId, displayName = displayName)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(deerId))
                        onNotify("Copied Deer ID: $deerId")
                    },
                    border = BorderStroke(1.dp, LuxuryGold),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LuxuryGoldBright),
                    modifier = Modifier.weight(1f).testTag("receive_copy_id_button")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy ID", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        val payload = QrCodeHelper.buildPaymentPayload(deerId)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Send me Deer Coins on Deer Scents!\nName: $displayName\nDeer ID: $deerId\nQR Payload: $payload"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Deer ID"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                    modifier = Modifier.weight(1f).testTag("receive_share_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share", fontWeight = FontWeight.Bold)
                }
            }
            TextButton(onClick = onDismiss) { Text("Close", color = PureWhite.copy(alpha = 0.75f)) }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendCoinsSheet(
    profile: UserProfile?,
    appSettings: AppSettings,
    onLookupRecipient: (String, (Result<WalletDirectoryEntry>) -> Unit) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onCreatePin: (String, (Result<Unit>) -> Unit) -> Unit,
    onSendTransfer: (WalletDirectoryEntry, String, Long, String, (Result<TransferReceipt>) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var queryText by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var recipient by remember { mutableStateOf<WalletDirectoryEntry?>(null) }
    var lookupError by remember { mutableStateOf<String?>(null) }
    var selectedCoinType by remember(appSettings) {
        mutableStateOf(if (appSettings.allowRewardCoinTransfers) "REWARD" else "PURCHASED")
    }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var step by remember { mutableStateOf("FORM") } // FORM | CONFIRM | RECEIPT
    var showPinGate by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }
    var receipt by remember { mutableStateOf<TransferReceipt?>(null) }

    val availableBalance = if (selectedCoinType == "PURCHASED") {
        profile?.effectivePurchasedCoins() ?: 0L
    } else {
        profile?.effectiveRewardCoins() ?: 0L
    }
    val parsedAmt = amountText.toLongOrNull() ?: 0L
    val (feeAmt, netAmt) = DeerCoinEconomyDefaults.computeTransferFee(parsedAmt, appSettings.transferFeePercent)
    val transfersEnabled = appSettings.coinTransfersEnabled &&
        (appSettings.allowPurchasedCoinTransfers || appSettings.allowRewardCoinTransfers)
    val blocked = profile?.walletFrozen == true || profile?.accountRestricted == true

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (step) {
                "FORM" -> {
                    Text(
                        text = "Send Deer Coins",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = CormorantGaramondFamily,
                            color = LuxuryGoldBright,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (!transfersEnabled) {
                        WalletStatusBanner("Transfers are temporarily paused by Admin.", WarmAmber)
                    } else {
                        Text(
                            text = "Min ${appSettings.minTransferCoins} • Max ${appSettings.maxSingleTransferCoins}/tx • Daily ${appSettings.dailyTransferLimitCoins} • Fee ${appSettings.transferFeePercent}%",
                            style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = queryText,
                            onValueChange = { queryText = it; lookupError = null },
                            label = { Text("Deer ID (DS-...) or QR payload") },
                            singleLine = true,
                            colors = darkGoldFieldColors(),
                            modifier = Modifier.weight(1f).testTag("send_sheet_recipient_input")
                        )
                        IconButton(
                            onClick = {
                                val pasted = clipboard.getText()?.text.orEmpty()
                                if (pasted.isNotBlank()) {
                                    queryText = pasted
                                    searching = true
                                    onLookupRecipient(pasted) { res ->
                                        searching = false
                                        res.onSuccess { recipient = it; lookupError = null }
                                            .onFailure { recipient = null; lookupError = it.message }
                                    }
                                } else {
                                    onNotify("Copy a Deer ID or QR code link first")
                                }
                            }
                        ) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = "Paste QR code", tint = LuxuryGold)
                        }
                        Button(
                            onClick = {
                                searching = true
                                onLookupRecipient(queryText) { res ->
                                    searching = false
                                    res.onSuccess { recipient = it; lookupError = null }
                                        .onFailure { recipient = null; lookupError = it.message }
                                }
                            },
                            enabled = queryText.trim().length >= 3 && !searching,
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                            modifier = Modifier.height(52.dp).testTag("send_sheet_lookup_button")
                        ) {
                            if (searching) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = RoyalBlueDeep)
                            else Icon(Icons.Filled.Search, contentDescription = "Find recipient")
                        }
                    }
                    lookupError?.let { Text(it, color = CrimsonError, style = MaterialTheme.typography.bodySmall) }

                    recipient?.let { rec ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianBlack,
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = rec.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${rec.referralCode} • Level ${rec.vipLevel}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright)
                                )
                                if (rec.maskedEmail.isNotBlank()) {
                                    Text(
                                        text = rec.maskedEmail,
                                        style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.7f))
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (appSettings.allowRewardCoinTransfers) {
                            FilterChip(
                                selected = selectedCoinType == "REWARD",
                                onClick = { selectedCoinType = "REWARD" },
                                label = { Text("Reward (${formatNumber(profile?.effectiveRewardCoins() ?: 0L)})") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LuxuryGold, selectedLabelColor = RoyalBlueDeep)
                            )
                        }
                        if (appSettings.allowPurchasedCoinTransfers) {
                            FilterChip(
                                selected = selectedCoinType == "PURCHASED",
                                onClick = { selectedCoinType = "PURCHASED" },
                                label = { Text("Purchased (${formatNumber(profile?.effectivePurchasedCoins() ?: 0L)})") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LuxuryGold, selectedLabelColor = RoyalBlueDeep)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter(Char::isDigit) },
                        label = { Text("Amount (Deer Coins)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = darkGoldFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("send_sheet_amount_input")
                    )
                    if (parsedAmt > 0L) {
                        Text(
                            text = "Fee: $feeAmt Coins (${appSettings.transferFeePercent}%) • Receiver gets: $netAmt Coins",
                            style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright)
                        )
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(120) },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        colors = darkGoldFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    sendError?.let { Text(it, color = CrimsonError, style = MaterialTheme.typography.bodySmall) }

                    Button(
                        onClick = {
                            sendError = null
                            when {
                                parsedAmt < appSettings.minTransferCoins -> sendError = "Minimum transfer is ${appSettings.minTransferCoins} Coins."
                                parsedAmt > appSettings.maxSingleTransferCoins -> sendError = "Max single transfer is ${appSettings.maxSingleTransferCoins} Coins."
                                parsedAmt > availableBalance -> sendError = "Insufficient $selectedCoinType balance ($availableBalance available)."
                                netAmt <= 0L -> sendError = "Net received amount must be at least 1 Coin."
                                else -> step = "CONFIRM"
                            }
                        },
                        enabled = transfersEnabled && !blocked && recipient != null && parsedAmt >= 1L,
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("send_sheet_review_button")
                    ) {
                        Text("Continue to Confirmation", fontWeight = FontWeight.Bold)
                    }
                }

                "CONFIRM" -> {
                    val rec = recipient!!
                    val remaining = (availableBalance - parsedAmt).coerceAtLeast(0L)
                    Text(
                        text = "Confirm Transfer",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = CormorantGaramondFamily,
                            color = LuxuryGoldBright,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianBlack,
                        border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummaryLine("Recipient", "${rec.displayName} (${rec.referralCode})")
                            SummaryLine("Level / Email", "${rec.vipLevel} • ${rec.maskedEmail}")
                            SummaryLine("Wallet Type", selectedCoinType)
                            HorizontalDivider(color = PureWhite.copy(alpha = 0.14f))
                            SummaryLine("Transfer Amount", "$parsedAmt Coins", highlight = true)
                            SummaryLine("Fee (${appSettings.transferFeePercent}%)", "$feeAmt Coins")
                            SummaryLine("Recipient Receives", "$netAmt Coins")
                            SummaryLine("Your New Balance", "$remaining Coins")
                            if (noteText.isNotBlank()) SummaryLine("Note", noteText)
                        }
                    }
                    Text(
                        text = "Protected by your Wallet PIN or device biometric. Atomic ledger transfer cannot be reversed by users.",
                        style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.72f))
                    )
                    sendError?.let { Text(it, color = CrimsonError, style = MaterialTheme.typography.bodySmall) }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { step = "FORM" },
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.35f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                            modifier = Modifier.weight(1f)
                        ) { Text("Back") }
                        Button(
                            onClick = { showPinGate = true },
                            enabled = !sending,
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                            modifier = Modifier.weight(1.4f).testTag("send_sheet_confirm_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (sending) "Sending..." else "Verify & Send", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                "RECEIPT" -> {
                    val r = receipt!!
                    val dateStr = remember(r.timestampMs) {
                        SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.US).format(Date(r.timestampMs))
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(54.dp))
                        Text(
                            text = "Transfer Complete",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = CormorantGaramondFamily,
                                color = LuxuryGoldBright,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ObsidianBlack,
                            border = BorderStroke(1.2.dp, LuxuryGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SummaryLine("Receipt ID", r.transferId.takeLast(12).uppercase())
                                SummaryLine("Date", dateStr)
                                SummaryLine("To", "${r.recipientName} (${r.recipientDeerId})")
                                SummaryLine("Amount Sent", "${r.grossAmount} Coins", highlight = true)
                                SummaryLine("Fee", "${r.feeAmount} Coins")
                                SummaryLine("Net Delivered", "${r.netReceived} Coins")
                                SummaryLine("Remaining Balance", "${r.remainingBalance} Coins")
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val shareText = buildString {
                                        appendLine("DEER SCENTS — Deer Coin Transfer Receipt")
                                        appendLine("Receipt: ${r.transferId}")
                                        appendLine("Date: $dateStr")
                                        appendLine("From: ${r.senderName} (${r.senderDeerId})")
                                        appendLine("To: ${r.recipientName} (${r.recipientDeerId})")
                                        appendLine("Sent: ${r.grossAmount} Coins | Fee: ${r.feeAmount} | Received: ${r.netReceived}")
                                        if (r.note.isNotBlank()) appendLine("Note: ${r.note}")
                                        appendLine("Closed-loop store credit • No cash value.")
                                    }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Transfer Receipt"))
                                },
                                border = BorderStroke(1.dp, LuxuryGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = LuxuryGoldBright),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Receipt")
                            }
                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                                modifier = Modifier.weight(1f)
                            ) { Text("Done", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showPinGate && recipient != null) {
        WalletPinGateDialog(
            hasExistingPin = profile?.hasWalletPin() == true,
            verifyPin = onVerifyPin,
            onCreatePin = onCreatePin,
            onAuthenticated = {
                showPinGate = false
                sending = true
                sendError = null
                onSendTransfer(recipient!!, selectedCoinType, parsedAmt, noteText) { res ->
                    sending = false
                    res.onSuccess { r ->
                        receipt = r
                        step = "RECEIPT"
                    }.onFailure { err ->
                        sendError = err.message ?: "Transfer failed"
                    }
                }
            },
            onDismiss = { showPinGate = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualBuyCoinSheet(
    pkg: CoinPackage,
    appSettings: AppSettings,
    onSubmitManualPurchase: (
        pkg: CoinPackage,
        provider: PaymentProviderId,
        senderPhone: String,
        providerRef: String,
        note: String,
        screenshotDataUrl: String?,
        onDone: (Result<String>) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var provider by remember { mutableStateOf(PaymentProviderId.EASYPAISA) }
    var senderPhone by remember { mutableStateOf("") }
    var refId by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var screenshotDataUrl by remember { mutableStateOf<String?>(null) }
    var compressing by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val targetNumber = if (provider == PaymentProviderId.EASYPAISA) {
        appSettings.easypaisaNumber.ifBlank { "0315-3858444" }
    } else {
        appSettings.jazzCashNumber.ifBlank { "0315-3858444" }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            compressing = true
            scope.launch {
                val dataUrl = ImageCompressHelper.compressUriToDataUrl(context, uri)
                compressing = false
                if (dataUrl != null) {
                    screenshotDataUrl = dataUrl
                    errorText = null
                } else {
                    errorText = "Could not compress screenshot. Try another image."
                }
            }
        }
    }

    val previewBitmap = remember(screenshotDataUrl) {
        screenshotDataUrl?.substringAfter("base64,", "")?.takeIf { it.isNotEmpty() }?.let { b64 ->
            runCatching {
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Manual Payment Confirmation",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = CormorantGaramondFamily,
                    color = LuxuryGoldBright,
                    fontWeight = FontWeight.Bold
                )
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianBlack,
                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(pkg.title, style = MaterialTheme.typography.titleSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                    Text(
                        text = "${formatNumber(pkg.coinsAmount + pkg.bonusCoins)} Deer Coins • ${formatPkr(pkg.pricePkr)}",
                        style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Closed-loop store credit only. Automatic Google Play Billing will replace manual review later.",
                        style = MaterialTheme.typography.labelSmall.copy(color = PureWhite.copy(alpha = 0.68f))
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PaymentProviderId.entries.forEach { p ->
                    val active = provider == p
                    OutlinedButton(
                        onClick = { provider = p },
                        border = BorderStroke(1.dp, if (active) LuxuryGold else PureWhite.copy(alpha = 0.25f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (active) LuxuryGold.copy(alpha = 0.16f) else Color.Transparent,
                            contentColor = if (active) LuxuryGoldBright else PureWhite
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(p.displayName, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianBlack,
                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Send ${formatPkr(pkg.pricePkr)} to ${provider.displayName}", style = MaterialTheme.typography.labelSmall.copy(color = EmeraldSuccess))
                        Text(
                            text = targetNumber,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text("Account: ${appSettings.paymentAccountName}", style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.72f)))
                    }
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(targetNumber))
                        onNotify("Copied ${provider.displayName} number: $targetNumber")
                    }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy payment number", tint = LuxuryGold)
                    }
                }
            }

            OutlinedTextField(
                value = senderPhone,
                onValueChange = { senderPhone = it.take(25); errorText = null },
                label = { Text("Your ${provider.displayName} Phone Number*") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                colors = darkGoldFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("buy_sender_phone_input")
            )
            OutlinedTextField(
                value = refId,
                onValueChange = { refId = it.take(64); errorText = null },
                label = { Text("Transaction Reference / TID") },
                singleLine = true,
                colors = darkGoldFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("buy_ref_input")
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(180) },
                label = { Text("Optional Note") },
                singleLine = true,
                colors = darkGoldFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                border = BorderStroke(1.dp, ElectricCyan),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                modifier = Modifier.fillMaxWidth().testTag("buy_upload_screenshot_button")
            ) {
                if (compressing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ElectricCyan)
                } else {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(if (screenshotDataUrl != null) "Screenshot Attached (Tap to Change)" else "Attach Payment Screenshot (Photo Picker)")
            }
            previewBitmap?.let { bmp ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianBlack),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Payment screenshot preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(140.dp)
                    )
                }
            }

            errorText?.let { Text(it, color = CrimsonError, style = MaterialTheme.typography.bodySmall) }

            Button(
                onClick = {
                    submitting = true
                    errorText = null
                    onSubmitManualPurchase(pkg, provider, senderPhone, refId, note, screenshotDataUrl) { res ->
                        submitting = false
                        res.onSuccess { onDismiss() }
                            .onFailure { errorText = it.message ?: "Submission failed" }
                    }
                },
                enabled = !submitting && !compressing && senderPhone.trim().length >= 7 &&
                    (refId.trim().length >= 4 || !screenshotDataUrl.isNullOrBlank()),
                colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("buy_submit_proof_button")
            ) {
                Text(if (submitting) "Submitting..." else "Submit for Admin Approval", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.72f)))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                color = if (highlight) LuxuryGoldBright else PureWhite,
                fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
                fontFamily = if (highlight) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily
            )
        )
    }
}

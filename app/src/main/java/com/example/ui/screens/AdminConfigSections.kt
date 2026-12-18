package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminUserRecord
import com.example.data.model.AppSettings
import com.example.ui.theme.AlabasterSurface
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuxuryGoldContainer
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SoftBorder
import com.example.util.AdMobManager
import com.example.util.formatTimestamp

@Composable
fun AdminAdMobControlSection(
    appSettings: AppSettings,
    onSaveAppSettings: (AppSettings) -> Unit
) {
    var adMobAppId by remember(appSettings.adMobAppId) { mutableStateOf(appSettings.adMobAppId) }
    var bannerId by remember(appSettings.bannerAdUnitId) { mutableStateOf(appSettings.bannerAdUnitId) }
    var interstitialId by remember(appSettings.interstitialAdUnitId) { mutableStateOf(appSettings.interstitialAdUnitId) }
    var rewardedId by remember(appSettings.rewardedAdUnitId) { mutableStateOf(appSettings.rewardedAdUnitId) }
    var bannerEnabled by remember(appSettings.bannerEnabled) { mutableStateOf(appSettings.bannerEnabled) }
    var interstitialEnabled by remember(appSettings.interstitialEnabled) { mutableStateOf(appSettings.interstitialEnabled) }
    var rewardedEnabled by remember(appSettings.rewardedEnabled) { mutableStateOf(appSettings.rewardedEnabled) }
    var freqText by remember(appSettings.interstitialFrequency) { mutableStateOf(appSettings.interstitialFrequency.toString()) }
    var testMode by remember(appSettings.testMode) { mutableStateOf(appSettings.testMode) }
    var liveVerified by remember(appSettings.liveAdsVerified) { mutableStateOf(appSettings.liveAdsVerified) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item { Text("12. AdMob Control Center", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)) }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = LuxuryGoldContainer), border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Strict Separation & Safety", style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    Text("• AdMob ads never cover active gameplay controls.\n• Rewarded ads only grant temporary in-game boosts—never Deer Coins or perfume gifts.\n• Unless Test Mode is OFF AND Live Ads Verified is ON, Google Official Test IDs stay enforced to protect your AdMob account.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = adMobAppId, onValueChange = { adMobAppId = it }, label = { Text("AdMob App ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bannerId, onValueChange = { bannerId = it }, label = { Text("Banner Ad Unit ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = interstitialId, onValueChange = { interstitialId = it }, label = { Text("Interstitial Ad Unit ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = rewardedId, onValueChange = { rewardedId = it }, label = { Text("Rewarded Ad Unit ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Banner Ads (Hub & Result Screens)"); Switch(checked = bannerEnabled, onCheckedChange = { bannerEnabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Interstitial Ads (Between Rounds)"); Switch(checked = interstitialEnabled, onCheckedChange = { interstitialEnabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Rewarded Ads (In-Game Boosts Only)"); Switch(checked = rewardedEnabled, onCheckedChange = { rewardedEnabled = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Test Mode (Safe Google Test IDs)"); Switch(checked = testMode, onCheckedChange = { testMode = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Production Ads Verified"); Switch(checked = liveVerified, onCheckedChange = { liveVerified = it })
                    }
                    OutlinedTextField(
                        value = freqText,
                        onValueChange = { freqText = it.filter { c -> c.isDigit() } },
                        label = { Text("Interstitial Every N Rounds (1–20)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "SDK Status: ${if (AdMobManager.isSdkInitialized) "Initialized" else "Pending"} • Banners: ${AdMobManager.bannerImpressions} • Interstitials: ${AdMobManager.interstitialShownCount} • Rewarded: ${AdMobManager.rewardedShownCount}" +
                            (AdMobManager.lastErrorMessage?.let { "\nLast SDK Note: $it" } ?: ""),
                        style = MaterialTheme.typography.bodySmall.copy(color = ElectricBlue)
                    )
                    Button(
                        onClick = {
                            onSaveAppSettings(
                                appSettings.copy(
                                    adMobAppId = adMobAppId.trim(),
                                    bannerAdUnitId = bannerId.trim(),
                                    interstitialAdUnitId = interstitialId.trim(),
                                    rewardedAdUnitId = rewardedId.trim(),
                                    bannerEnabled = bannerEnabled,
                                    interstitialEnabled = interstitialEnabled,
                                    rewardedEnabled = rewardedEnabled,
                                    interstitialFrequency = (freqText.toLongOrNull() ?: 3L).coerceIn(1L, 20L),
                                    testMode = testMode,
                                    liveAdsVerified = liveVerified
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save AdMob Configuration") }
                }
            }
        }
    }
}

@Composable
fun AdminAppSettingsSection(
    appSettings: AppSettings,
    onSaveAppSettings: (AppSettings) -> Unit
) {
    var whatsappUrl by remember(appSettings.whatsappCatalogUrl) { mutableStateOf(appSettings.whatsappCatalogUrl) }
    var supportPhone by remember(appSettings.supportPhone) { mutableStateOf(appSettings.supportPhone) }
    var announcement by remember(appSettings.shopAnnouncement) { mutableStateOf(appSettings.shopAnnouncement) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item { Text("15. App & Storefront Settings", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)) }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = whatsappUrl, onValueChange = { whatsappUrl = it }, label = { Text("Official WhatsApp Catalog URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = supportPhone, onValueChange = { supportPhone = it }, label = { Text("Customer Support Phone (Pakistan)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("Storefront Announcement") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSaveAppSettings(
                                appSettings.copy(
                                    whatsappCatalogUrl = whatsappUrl.trim(),
                                    supportPhone = supportPhone.trim(),
                                    shopAnnouncement = announcement.trim()
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save App Settings") }
                }
            }
        }
    }
}

@Composable
fun AdminUsersSecuritySection(
    ownerEmail: String?,
    admins: List<AdminUserRecord>,
    auditLogs: List<AdminAuditLog>,
    onOpenChangePin: () -> Unit,
    onAdminLogout: () -> Unit,
    onAddAdmin: (uid: String, email: String, role: String, perms: List<String>) -> Unit,
    onRemoveAdmin: (uid: String) -> Unit
) {
    var uidInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var roleInput by remember { mutableStateOf("Catalog Manager") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item { Text("16. Owner PIN Security, Admins & Audit Logs", style = MaterialTheme.typography.titleLarge.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)) }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = LuxuryGoldContainer), border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.3f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = RoyalBlue)
                        Text("Owner Session: ${ownerEmail ?: "Verified Owner"}", style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onOpenChangePin,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Change PIN")
                        }
                        OutlinedButton(
                            onClick = onAdminLogout,
                            border = BorderStroke(1.dp, CrimsonError),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Lock & Logout")
                        }
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Authorize Co-Admin (by Firebase UID)", style = MaterialTheme.typography.titleSmall.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    OutlinedTextField(value = uidInput, onValueChange = { uidInput = it }, label = { Text("Firebase User UID*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = emailInput, onValueChange = { emailInput = it }, label = { Text("Admin Email*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = roleInput, onValueChange = { roleInput = it }, label = { Text("Role Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onAddAdmin(uidInput, emailInput, roleInput, listOf("catalog", "orders", "gifts"))
                            uidInput = ""; emailInput = ""
                        },
                        enabled = uidInput.isNotBlank() && emailInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Grant Admin Role") }
                }
            }
        }
        items(admins, key = { it.userId }) { adm ->
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${adm.email} (${adm.roleLabel})", style = MaterialTheme.typography.titleSmall)
                        Text("UID: ${adm.userId}", style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary))
                    }
                    IconButton(onClick = { onRemoveAdmin(adm.userId) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remove admin", tint = CrimsonError)
                    }
                }
            }
        }
        item { Text("Immutable Admin Audit Logs (${auditLogs.size})", style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)) }
        items(auditLogs, key = { it.id }) { log ->
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = AlabasterSurface), border = BorderStroke(1.dp, SoftBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${log.action} • ${log.targetPath}", style = MaterialTheme.typography.labelMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold))
                    Text(log.details, style = MaterialTheme.typography.bodySmall.copy(color = InkPrimary))
                    Text("${log.adminEmail} • ${formatTimestamp(log.createdAt)}", style = MaterialTheme.typography.labelSmall.copy(color = InkSecondary))
                }
            }
        }
    }
}

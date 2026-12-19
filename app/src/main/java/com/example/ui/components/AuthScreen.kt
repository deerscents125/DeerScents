package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.remote.GoogleSignInButton
import com.example.data.remote.attemptAutoSignIn
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import kotlinx.coroutines.delay

@Composable
fun BrandedSplashOverlay(
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    var showCornerFrame by remember { mutableStateOf(false) }
    var heroReady by remember { mutableStateOf(false) }
    val heroAlpha by animateFloatAsState(
        targetValue = if (heroReady) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "splashHeroAlpha"
    )
    val heroRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_deer_scents_aroma_front)
            .size(1080)
            .allowRgb565(true)
            .crossfade(false)
            .build()
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        heroReady = true
        delay(80L)
        showCornerFrame = true
        delay(950L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RoyalBlueDeep),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = heroAlpha }
        ) {
            AsyncImage(
                model = heroRequest,
                contentDescription = "DEER SCENTS AROMA official front showcase",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                RoyalBlueDeep.copy(alpha = 0.08f),
                                RoyalBlueDeep.copy(alpha = 0.02f),
                                RoyalBlueDeep.copy(alpha = 0.55f)
                            )
                        )
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 28.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                if (showCornerFrame) {
                    DeerScentsCornerPerfumeFrame(
                        showSideRails = true,
                        badgeSize = 42.dp,
                        showLabels = true
                    )
                }
                Text(
                    text = "DEER SCENTS • LUXURY PERFUMERY & GAMING ATELIER",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = LuxuryGold,
                        fontWeight = FontWeight.Bold
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        delay(120L)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(RoyalBlue, RoyalBlueDeep, PureWhite, PureWhite),
                    startY = 0f,
                    endY = 1400f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                DeerScentsLogoBadge(size = 96.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "DEER SCENTS",
                    style = MaterialTheme.typography.displayLarge.copy(
                        color = PureWhite,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "Pakistan's Luxury Fragrance & Gaming House",
                    style = MaterialTheme.typography.bodyMedium.copy(color = LuxuryGold),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.4f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(228.dp)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            AsyncImage(
                                model = R.drawable.img_deer_scents_aroma_front,
                                contentDescription = "DEER SCENTS AROMA official fragrance showcase",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            DeerScentsCornerPerfumeFrame(
                                showSideRails = true,
                                badgeSize = 34.dp,
                                showLabels = false
                            )
                        }

                        Text(
                            text = "Enter the DEER SCENTS Royal Atelier",
                            style = MaterialTheme.typography.headlineMedium.copy(color = RoyalBlue),
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "Sign in with Google to shop DEER SCENTS signature fragrances in PKR, compete in DEER SCENTS arcade championships, earn Deer Coins by clearing unique stages, and sync your cart & orders.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = InkSecondary),
                            textAlign = TextAlign.Center
                        )

                        if (errorMsg != null) {
                            Surface(
                                color = CrimsonError.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMsg ?: "",
                                    style = MaterialTheme.typography.bodySmall.copy(color = CrimsonError),
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        GoogleSignInButton(
                            onAuthSuccess = {
                                errorMsg = null
                                onAuthSuccess()
                            },
                            onAuthError = { msg -> errorMsg = msg }
                        )

                        Surface(
                            color = ElectricBlue.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Earn +1 Deer Coin for every unique Ranked stage cleared — reach 5,000 coins to unlock a signature perfume gift!",
                                style = MaterialTheme.typography.labelMedium.copy(color = RoyalBlue),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        ShopOnWhatsAppButton(
                            label = "SHOP ON WHATSAPP CATALOG"
                        )
                    }
                }
            }
        }
    }
}

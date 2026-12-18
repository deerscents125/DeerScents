package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.ArcadeGameId
import com.example.data.model.GameConfig
import com.example.data.model.GameStat
import com.example.data.model.LeaderboardEntry
import com.example.data.model.Tournament
import com.example.data.model.UserProfile
import com.example.ui.components.DeerCoinIcon
import com.example.ui.components.DeerScentsAllPerfumesCornerRibbon
import com.example.ui.components.DeerScentsCornerPerfumeFrame
import com.example.ui.components.DeerScentsFooter
import com.example.ui.components.DeerScentsLogoBadge
import com.example.ui.components.DeerScentsLuxuryCampaignPostersCard
import com.example.ui.components.GameIconBadge
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GamingArenaCard
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.LuxuryGoldBright
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.util.AdMobBannerBar
import com.example.util.WhatsAppHelper
import com.example.util.formatNumber
import com.example.util.todayDateKey

private val HUB_TABS = listOf("Arcade", "Tournaments", "Rankings", "Profile")

@Composable
fun GamesHubScreen(
    profile: UserProfile?,
    gameStats: List<GameStat>,
    gameConfigs: List<GameConfig>,
    tournaments: List<Tournament>,
    leaderboard: List<LeaderboardEntry>,
    appSettings: AppSettings,
    onLaunchGame: (ArcadeGameId) -> Unit,
    onOpenProduct: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val today = todayDateKey()
    var selectedTab by remember { mutableIntStateOf(0) }

    val statsByGame = gameStats.associateBy { it.gameId }
    val configsByGame = gameConfigs.associateBy { it.gameId }
    // Hide ESSENCE_CATCH from featured Arcade while keeping all other approved games intact
    val featuredGames = remember { ArcadeGameId.entries.filter { it.isFeaturedInArcade } }
    val championshipGames = remember(featuredGames) { featuredGames.filter { it.isExpansion } }
    val classicGames = remember(featuredGames) { featuredGames.filter { !it.isExpansion } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = RoyalBlueDeep,
            contentColor = LuxuryGoldBright,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = LuxuryGoldBright
                )
            }
        ) {
            HUB_TABS.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            text = label,
                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedTab == idx) LuxuryGoldBright else PureWhite.copy(alpha = 0.7f)
                        )
                    },
                    modifier = Modifier.testTag("arcade_tab_${label.lowercase()}")
                )
            }
        }

        when (selectedTab) {
            0 -> ArcadeMainFeed(
                profile = profile,
                championshipGames = championshipGames,
                classicGames = classicGames,
                statsByGame = statsByGame,
                configsByGame = configsByGame,
                appSettings = appSettings,
                today = today,
                onLaunchGame = onLaunchGame,
                onOpenProduct = onOpenProduct,
                onOpenSupport = { WhatsAppHelper.openSupport(context) }
            )

            1 -> TournamentsTabFeed(
                tournaments = tournaments,
                statsByGame = statsByGame,
                onLaunchGame = onLaunchGame,
                onOpenProduct = onOpenProduct
            )

            2 -> RankingsTabFeed(
                profile = profile,
                leaderboard = leaderboard
            )

            3 -> PlayerGamingProfileTab(
                profile = profile,
                gameStats = gameStats,
                appSettings = appSettings,
                onOpenProduct = onOpenProduct
            )
        }
    }
}

@Composable
private fun ArcadeMainFeed(
    profile: UserProfile?,
    championshipGames: List<ArcadeGameId>,
    classicGames: List<ArcadeGameId>,
    statsByGame: Map<String, GameStat>,
    configsByGame: Map<String, GameConfig>,
    appSettings: AppSettings,
    today: String,
    onLaunchGame: (ArcadeGameId) -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenSupport: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(232.dp)
            ) {
                AsyncImage(
                    model = R.drawable.img_arcade_hero_banner_1797457989260,
                    contentDescription = "DEER SCENTS Luxury Gaming Universe",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                DeerScentsCornerPerfumeFrame(
                    showSideRails = false,
                    badgeSize = 34.dp,
                    showLabels = false,
                    onPerfumeClick = onOpenProduct,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 128.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObsidianBlack.copy(alpha = 0.25f),
                                    RoyalBlueDeep.copy(alpha = 0.78f),
                                    ObsidianBlack.copy(alpha = 0.96f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DeerScentsLogoBadge(size = 46.dp)
                            Column {
                                Text(
                                    text = "DEER SCENTS ROYAL ARCADE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = LuxuryGoldBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "DEER SCENTS Championship Arena",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = ObsidianSurface.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.65f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DeerCoinIcon(size = 24.dp)
                                    Column {
                                        Text(
                                            text = "Deer Coins",
                                            style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright)
                                        )
                                        Text(
                                            text = formatNumber(profile?.deerCoins ?: 0L),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                color = PureWhite,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = ObsidianSurface.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = "Stage Rule",
                                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                                    )
                                    Text(
                                        text = "+1 Coin / New Stage",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = PureWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            AdMobBannerBar(
                enabled = appSettings.bannerEnabled,
                appSettings = appSettings,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = R.drawable.img_arcade_racing_gold_1797457989437,
                        contentDescription = "Championship Series Showcase",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 112.dp, height = 94.dp)
                            .clip(RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "12 CHAMPIONSHIP TITLES • 12,000 STAGES",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = LuxuryGoldBright,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Train first, then conquer Ranked stages. Every unique stage cleared awards +1 Deer Coin toward your 5,000-coin luxury perfume gift.",
                            style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.8f))
                        )
                    }
                }
            }
        }

        item {
            DeerScentsAllPerfumesCornerRibbon(
                onSelectPerfume = onOpenProduct,
                darkMode = true,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item {
            Text(
                text = "DEER SCENTS Championship Universe (1,000 Stages Each)",
                style = MaterialTheme.typography.titleLarge.copy(
                    color = LuxuryGoldBright,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        items(championshipGames, key = { it.id }) { game ->
            val cfg = configsByGame[game.id]
            LuxuryArcadeGameCard(
                game = game,
                stat = statsByGame[game.id],
                missionText = cfg?.dailyMissionText?.takeIf { it.isNotBlank() } ?: game.dailyChallengeText,
                today = today,
                enabled = cfg?.enabled ?: true,
                goldAccent = true,
                onLaunchGame = { onLaunchGame(game) }
            )
        }

        item {
            Text(
                text = "DEER SCENTS Signature Classics",
                style = MaterialTheme.typography.titleLarge.copy(
                    color = PureWhite,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        items(classicGames, key = { it.id }) { game ->
            val cfg = configsByGame[game.id]
            LuxuryArcadeGameCard(
                game = game,
                stat = statsByGame[game.id],
                missionText = cfg?.dailyMissionText?.takeIf { it.isNotBlank() } ?: game.dailyChallengeText,
                today = today,
                enabled = cfg?.enabled ?: true,
                goldAccent = false,
                onLaunchGame = { onLaunchGame(game) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            DeerScentsFooter(onOpenSupport = onOpenSupport)
        }
    }
}

@Composable
private fun LuxuryArcadeGameCard(
    game: ArcadeGameId,
    stat: GameStat?,
    missionText: String,
    today: String,
    enabled: Boolean,
    goldAccent: Boolean,
    onLaunchGame: () -> Unit
) {
    val missionDone = stat?.dailyMissionCompletedDate == today
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(
            1.4.dp,
            if (goldAccent) LuxuryGold.copy(alpha = 0.72f) else ElectricBlue.copy(alpha = 0.65f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("games_hub_card_${game.id}")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (goldAccent) RoyalBlueDeep.copy(alpha = 0.88f) else GamingArenaCard,
                            ObsidianSurface
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GameIconBadge(game = game, size = 56.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = game.genre.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (goldAccent) LuxuryGoldBright else ElectricCyan,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Surface(
                            color = LuxuryGold.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.8.dp, LuxuryGold.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                DeerCoinIcon(size = 13.dp)
                                Text(
                                    text = "+1 / Stage",
                                    style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright)
                                )
                            }
                        }
                    }
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = game.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.78f))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = LuxuryGoldBright, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Best: ${formatNumber(stat?.highScore ?: 0L)}",
                            style = MaterialTheme.typography.labelMedium.copy(color = PureWhite)
                        )
                    }
                }
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (missionDone) Icons.Filled.CheckCircle else Icons.Filled.SportsEsports,
                            contentDescription = null,
                            tint = if (missionDone) EmeraldSuccess else ElectricCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (game.totalStages > 1) {
                                "Stage ${stat?.unlockedStage ?: 1L}/${game.totalStages}"
                            } else if ((stat?.completedStages ?: 0L) >= 1L) "Stage Cleared" else "Stage 1 Ready",
                            style = MaterialTheme.typography.labelMedium.copy(color = PureWhite)
                        )
                    }
                }
            }

            Text(
                text = "Challenge Brief: $missionText",
                style = MaterialTheme.typography.bodySmall.copy(color = LuxuryGoldBright.copy(alpha = 0.92f))
            )

            Button(
                onClick = onLaunchGame,
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (goldAccent) LuxuryGold else ElectricBlue,
                    contentColor = if (goldAccent) RoyalBlueDeep else PureWhite
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("play_game_button_${game.id}")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (enabled) "ENTER ARENA • ${game.title}" else "TEMPORARILY DISABLED",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun TournamentsTabFeed(
    tournaments: List<Tournament>,
    statsByGame: Map<String, GameStat>,
    onLaunchGame: (ArcadeGameId) -> Unit,
    onOpenProduct: (String) -> Unit
) {
    val activeEvents = tournaments.filter { it.active }
    val displayEvents = if (activeEvents.isNotEmpty()) activeEvents else listOf(
        Tournament("default_gt", "DEER SCENTS GT 100 Championship", "car_racing", 100L, "Top 100 Stage Crown Badge + Leaderboard Honor", true),
        Tournament("default_bubble", "DEER SCENTS Sapphire Orb Masters", "bubble_shooter", 50L, "Stage 50 Milestone Mastery + Exclusive Title", true),
        Tournament("default_ludo", "DEER SCENTS Grand Crown Ludo Cup", "deer_ludo", 50L, "Conquer 50 Ludo Championship Tables", true)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.2.dp, LuxuryGold)
            ) {
                Column {
                    AsyncImage(
                        model = R.drawable.img_arcade_tournaments_crown_1797457989722,
                        contentDescription = "DEER SCENTS Royal Tournaments",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(155.dp)
                    )
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "DEER SCENTS ROYAL TOURNAMENTS",
                            style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Reach target championship stages to claim DEER SCENTS prestige titles and climb the national leaderboard.",
                            style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.78f))
                        )
                    }
                }
            }
        }

        item {
            DeerScentsLuxuryCampaignPostersCard(
                onOpenPerfume = onOpenProduct,
                darkMode = true
            )
        }

        items(displayEvents, key = { it.id }) { event ->
            val game = ArcadeGameId.entries.firstOrNull { it.id == event.gameId } ?: ArcadeGameId.CAR_RACING
            val stat = statsByGame[game.id]
            val currentCleared = (stat?.completedStages ?: 0L).coerceAtLeast(0L)
            val target = event.targetStage.coerceAtLeast(1L)
            val progress = (currentCleared.toFloat() / target.toFloat()).coerceIn(0f, 1f)
            val completed = currentCleared >= target

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.dp, if (completed) EmeraldSuccess else LuxuryGold.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GameIconBadge(game = game, size = 46.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(event.title, style = MaterialTheme.typography.titleMedium.copy(color = PureWhite, fontWeight = FontWeight.Bold))
                            Text("${game.title} • Target Stage $target", style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan))
                        }
                        Icon(
                            imageVector = Icons.Filled.WorkspacePremium,
                            contentDescription = null,
                            tint = if (completed) EmeraldSuccess else LuxuryGoldBright
                        )
                    }
                    Text(event.prizeDescription, style = MaterialTheme.typography.bodySmall.copy(color = LuxuryGoldBright))
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (completed) EmeraldSuccess else LuxuryGoldBright,
                        trackColor = RoyalBlueDeep,
                        modifier = Modifier.fillMaxWidth().height(7.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (completed) "Milestone Achieved ($currentCleared / $target)" else "Cleared $currentCleared / $target stages",
                            style = MaterialTheme.typography.labelMedium.copy(color = PureWhite.copy(alpha = 0.8f))
                        )
                        Button(
                            onClick = { onLaunchGame(game) },
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = RoyalBlueDeep),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Play Now", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankingsTabFeed(
    profile: UserProfile?,
    leaderboard: List<LeaderboardEntry>
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = RoyalBlueDeep),
                border = BorderStroke(1.2.dp, LuxuryGold)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Leaderboard, contentDescription = null, tint = LuxuryGoldBright, modifier = Modifier.size(34.dp))
                    Column {
                        Text("DEER SCENTS HALL OF CHAMPIONS", style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold))
                        Text(
                            text = "Top DEER SCENTS contenders ranked by total arcade score & stages cleared.",
                            style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.8f))
                        )
                    }
                }
            }
        }

        if (leaderboard.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "Complete your first Ranked stage to claim #1 on the DEER SCENTS Leaderboard!",
                        style = MaterialTheme.typography.bodyMedium.copy(color = PureWhite),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            itemsIndexed(leaderboard, key = { _, e -> e.userId }) { idx, entry ->
                val isCurrentUser = entry.userId == profile?.userId
                val medalColor = when (idx) {
                    0 -> LuxuryGoldBright
                    1 -> ElectricCyan
                    2 -> Color(0xFFE2955A)
                    else -> PureWhite.copy(alpha = 0.65f)
                }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCurrentUser) RoyalBlue else ObsidianSurface
                    ),
                    border = BorderStroke(
                        if (isCurrentUser || idx < 3) 1.2.dp else 0.6.dp,
                        if (idx < 3) medalColor else LuxuryGold.copy(alpha = 0.25f)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.titleMedium.copy(color = medalColor, fontWeight = FontWeight.Bold)
                            )
                            Column {
                                Text(
                                    text = if (isCurrentUser) "${entry.displayName} (You)" else entry.displayName,
                                    style = MaterialTheme.typography.titleSmall.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${entry.totalStagesCleared} stages • ${entry.gamesPlayed} matches",
                                    style = MaterialTheme.typography.bodySmall.copy(color = PureWhite.copy(alpha = 0.7f))
                                )
                            }
                        }
                        Text(
                            text = "${formatNumber(entry.totalScore)} pts",
                            style = MaterialTheme.typography.titleSmall.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerGamingProfileTab(
    profile: UserProfile?,
    gameStats: List<GameStat>,
    appSettings: AppSettings,
    onOpenProduct: (String) -> Unit
) {
    val allAchievements = remember(gameStats) {
        gameStats.flatMap { it.achievements }.distinct()
    }
    val totalCleared = remember(gameStats) { gameStats.sumOf { it.completedStages } }
    val eligibleCoins = profile?.eligibleGiftCoins ?: 0L
    val giftGoal = appSettings.giftCoinThreshold.coerceAtLeast(5000L)
    val giftProgress = (eligibleCoins.toFloat() / giftGoal.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                border = BorderStroke(1.2.dp, LuxuryGold)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DeerScentsLogoBadge(size = 54.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = LuxuryGoldBright, modifier = Modifier.size(16.dp))
                                Text(
                                    text = profile?.displayName ?: "DEER SCENTS Contender",
                                    style = MaterialTheme.typography.titleLarge.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                text = "Total Unique Stages Cleared: ${formatNumber(totalCleared)}",
                                style = MaterialTheme.typography.bodySmall.copy(color = ElectricCyan)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            color = RoyalBlueDeep,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DeerCoinIcon(size = 24.dp)
                                Column {
                                    Text("Wallet Balance", style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldBright))
                                    Text("${formatNumber(profile?.deerCoins ?: 0L)} Coins", style = MaterialTheme.typography.titleMedium.copy(color = PureWhite))
                                }
                            }
                        }
                        Surface(
                            color = RoyalBlueDeep,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Timer, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(22.dp))
                                Column {
                                    Text("Playtime", style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan))
                                    Text("${(profile?.totalPlaytimeSec ?: 0L) / 60L} mins", style = MaterialTheme.typography.titleMedium.copy(color = PureWhite))
                                }
                            }
                        }
                    }

                    Text(
                        text = "DEER SCENTS Perfume Gift Goal: ${formatNumber(eligibleCoins)} / ${formatNumber(giftGoal)} Eligible Coins",
                        style = MaterialTheme.typography.labelMedium.copy(color = LuxuryGoldBright)
                    )
                    LinearProgressIndicator(
                        progress = { giftProgress },
                        color = LuxuryGoldBright,
                        trackColor = RoyalBlueDeep,
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )
                }
            }
        }

        item {
            DeerScentsAllPerfumesCornerRibbon(
                onSelectPerfume = onOpenProduct,
                darkMode = true
            )
        }

        item {
            Text(
                text = "DEER SCENTS Unlocked Badges (${allAchievements.size})",
                style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGoldBright, fontWeight = FontWeight.Bold)
            )
        }

        if (allAchievements.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "Complete your first Ranked game stage to unlock DEER SCENTS Arcade Achievements.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = PureWhite.copy(alpha = 0.8f)),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(allAchievements) { badge ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                    border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = LuxuryGoldBright)
                        Text(badge, style = MaterialTheme.typography.bodyMedium.copy(color = PureWhite))
                    }
                }
            }
        }
    }
}

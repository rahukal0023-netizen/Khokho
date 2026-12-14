package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppStrings
import com.example.domain.model.AppLanguage
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ClayTerracotta
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.StadiumIndigo
import com.example.ui.theme.TurfEmerald
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    strings: AppStrings,
    onFinished: () -> Unit
) {
    val scale = remember { Animatable(0.72f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scale.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        alpha.animateTo(1f, tween(500))
        delay(950L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1C274C), StadiumIndigo)
                )
            )
            .clickable { onFinished() }
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_game_logo),
                contentDescription = strings.gameTitle,
                modifier = Modifier
                    .size(168.dp)
                    .scale(scale.value)
                    .clip(RoundedCornerShape(28.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = strings.gameTitle,
                style = MaterialTheme.typography.displayLarge,
                color = SaffronGold,
                modifier = Modifier.alpha(alpha.value.coerceAtLeast(0.35f))
            )
            Text(
                text = strings.gameSubtitle,
                style = MaterialTheme.typography.headlineMedium,
                color = ChalkWhite,
                modifier = Modifier.alpha(alpha.value.coerceAtLeast(0.35f))
            )
        }
    }
}

@Composable
fun MainMenuScreen(
    strings: AppStrings,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onPlayClassic: () -> Unit,
    onPlayQuick: () -> Unit,
    onOpenPractice: () -> Unit,
    onOpenTeamBuilder: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "heroPulse")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "glow"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StadiumIndigo)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                // Hero Stadium Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_stadium),
                        contentDescription = "Floodlit Kho-Kho Stadium",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        StadiumIndigo.copy(alpha = 0.45f),
                                        StadiumIndigo.copy(alpha = 0.25f),
                                        StadiumIndigo
                                    )
                                )
                            )
                    )

                    // Top bar with phase badge & trilingual switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = StadiumIndigo.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = strings.phaseBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = SaffronBright,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = lang == currentLanguage
                                Surface(
                                    color = if (selected) SaffronGold else StadiumIndigo.copy(alpha = 0.8f),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, if (selected) SaffronGold else ArenaOutline),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onSelectLanguage(lang) }
                                        .testTag("lang_chip_${lang.code}")
                                ) {
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ENGLISH -> "EN"
                                            AppLanguage.HINDI -> "हिं"
                                            AppLanguage.MARATHI -> "म"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) StadiumIndigo else ChalkWhite,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Crest + Title anchored at bottom of hero
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_game_logo),
                            contentDescription = strings.gameTitle,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(18.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = strings.gameTitle,
                                style = MaterialTheme.typography.displayMedium,
                                color = ChalkWhite
                            )
                            Text(
                                text = strings.gameSubtitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = SaffronBright
                            )
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Primary Hero Card: Classic Kho-Kho
                    Card(
                        onClick = onPlayClassic,
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.5.dp, SaffronGold.copy(alpha = glowAlpha)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("menu_classic_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(ClayTerracotta, Color(0xFF9C401E), ArenaSurfaceVariant)
                                    )
                                )
                                .padding(18.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        color = SaffronGold,
                                        shape = CircleShape,
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.EmojiEvents,
                                                contentDescription = null,
                                                tint = StadiumIndigo,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            text = strings.playClassic,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = ChalkWhite
                                        )
                                        Text(
                                            text = strings.playClassicDesc,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ChalkWhite.copy(alpha = 0.85f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    color = SaffronGold,
                                    shape = CircleShape,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = strings.playClassic,
                                            tint = StadiumIndigo,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Secondary Row: Quick Match + Practice Drills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MenuTileCard(
                            title = strings.quickMatch,
                            subtitle = strings.quickMatchDesc,
                            icon = Icons.Default.Bolt,
                            accentColor = ElectricCyan,
                            testTag = "menu_quick_button",
                            onClick = onPlayQuick,
                            modifier = Modifier.weight(1f)
                        )
                        MenuTileCard(
                            title = strings.practiceDrills,
                            subtitle = strings.practiceDrillsDesc,
                            icon = Icons.Default.FitnessCenter,
                            accentColor = TurfEmerald,
                            testTag = "menu_practice_button",
                            onClick = onOpenPractice,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Team Builder Card
                    MenuWideRowCard(
                        title = strings.teamBuilder,
                        subtitle = strings.teamBuilderDesc,
                        icon = Icons.Default.Groups,
                        accentColor = SaffronBright,
                        testTag = "menu_team_button",
                        onClick = onOpenTeamBuilder
                    )

                    // Rules & Settings Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MenuCompactCard(
                            title = strings.rulesAndControls,
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            accentColor = ChalkWhite,
                            testTag = "menu_rules_button",
                            onClick = onOpenRules,
                            modifier = Modifier.weight(1f)
                        )
                        MenuCompactCard(
                            title = strings.settings,
                            icon = Icons.Default.Settings,
                            accentColor = SaffronGold,
                            testTag = "menu_settings_button",
                            onClick = onOpenSettings,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Honest Phase 1 scope indicator
                    Surface(
                        color = ArenaSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ArenaOutline)
                    ) {
                        Text(
                            text = strings.phase1Note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ArenaOutline),
        modifier = modifier.testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Surface(
                color = accentColor.copy(alpha = 0.18f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = ChalkWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MenuWideRowCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ArenaOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = accentColor.copy(alpha = 0.18f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = ChalkWhite
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate
                )
            }
        }
    }
}

@Composable
private fun MenuCompactCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ArenaOutline),
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ChalkWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

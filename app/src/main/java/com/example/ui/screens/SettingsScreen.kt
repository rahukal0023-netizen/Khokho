package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.domain.model.AiDifficulty
import com.example.domain.model.AppLanguage
import com.example.domain.model.UserSettings
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.StadiumIndigo

@Composable
fun SettingsScreen(
    strings: AppStrings,
    settings: UserSettings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    onJoystickScaleChange: (Float) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onVoiceCalloutsChange: (Boolean) -> Unit,
    onGraphicsQualityChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = StadiumIndigo,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.backLabel,
                        tint = ChalkWhite
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.settings,
                    style = MaterialTheme.typography.headlineLarge,
                    color = ChalkWhite
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SettingsCard {
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = SaffronGold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = settings.language == lang,
                                    onClick = { onSelectLanguage(lang) },
                                    label = { Text(lang.nativeLabel) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SaffronGold,
                                        selectedLabelColor = StadiumIndigo,
                                        containerColor = StadiumIndigo,
                                        labelColor = ChalkWhite
                                    ),
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }

                    SettingsCard {
                        Text(strings.difficulty, style = MaterialTheme.typography.titleMedium, color = SaffronGold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val labels = mapOf(
                                AiDifficulty.BEGINNER to strings.beginner,
                                AiDifficulty.INTERMEDIATE to strings.intermediate,
                                AiDifficulty.ADVANCED to strings.advanced
                            )
                            AiDifficulty.entries.forEach { diff ->
                                FilterChip(
                                    selected = settings.difficulty == diff,
                                    onClick = { onSelectDifficulty(diff) },
                                    label = { Text(labels[diff] ?: diff.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricCyan,
                                        selectedLabelColor = StadiumIndigo,
                                        containerColor = StadiumIndigo,
                                        labelColor = ChalkWhite
                                    ),
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }

                    SettingsCard {
                        Text("${strings.joystickSizeLabel}: ${(settings.joystickScale * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = ChalkWhite)
                        Slider(
                            value = settings.joystickScale,
                            onValueChange = onJoystickScaleChange,
                            valueRange = 0.75f..1.35f,
                            colors = SliderDefaults.colors(thumbColor = SaffronGold, activeTrackColor = SaffronGold)
                        )
                        Text("${strings.sensitivityLabel}: ${(settings.joystickSensitivity * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = ChalkWhite)
                        Slider(
                            value = settings.joystickSensitivity,
                            onValueChange = onSensitivityChange,
                            valueRange = 0.75f..1.4f,
                            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
                        )
                        SettingsSwitchRow(
                            label = strings.hapticsLabel,
                            checked = settings.hapticsEnabled,
                            onCheckedChange = onHapticsChange
                        )
                    }

                    SettingsCard {
                        Text("${strings.sfxVolumeLabel}: ${(settings.sfxVolume * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = ChalkWhite)
                        Slider(
                            value = settings.sfxVolume,
                            onValueChange = onSfxVolumeChange,
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(thumbColor = SaffronGold, activeTrackColor = SaffronGold)
                        )
                        SettingsSwitchRow(
                            label = strings.voiceCalloutsLabel,
                            checked = settings.voiceCalloutsEnabled,
                            onCheckedChange = onVoiceCalloutsChange
                        )
                        SettingsSwitchRow(
                            label = "${strings.graphicsQualityLabel}: ${if (settings.highQualityGraphics) strings.highQuality else strings.standardQuality}",
                            checked = settings.highQualityGraphics,
                            onCheckedChange = onGraphicsQualityChange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, ArenaOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = ChalkWhite,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = StadiumIndigo,
                checkedTrackColor = SaffronGold,
                uncheckedTrackColor = StadiumIndigo,
                uncheckedThumbColor = MutedSlate
            )
        )
    }
}

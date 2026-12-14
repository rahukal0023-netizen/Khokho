package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.domain.model.AiDifficulty
import com.example.domain.model.GameMode
import com.example.domain.model.KhoTeam
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.StadiumIndigo

@Composable
fun MatchSetupScreen(
    strings: AppStrings,
    mode: GameMode,
    teams: List<KhoTeam>,
    selectedHomeTeamId: String,
    selectedAwayTeamId: String,
    inningsDurationSeconds: Int,
    difficulty: AiDifficulty,
    playerChasesFirst: Boolean,
    onSelectHomeTeam: (String) -> Unit,
    onSelectAwayTeam: (String) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onSelectDifficulty: (AiDifficulty) -> Unit,
    onSelectChaseFirst: (Boolean) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val durationOptions = if (mode == GameMode.CLASSIC) {
        listOf(120, 180, 300)
    } else {
        listOf(60, 90, 120)
    }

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
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.backLabel,
                        tint = ChalkWhite
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (mode == GameMode.CLASSIC) strings.playClassic else strings.quickMatch,
                        style = MaterialTheme.typography.headlineLarge,
                        color = ChalkWhite
                    )
                    Text(
                        text = if (mode == GameMode.CLASSIC) strings.playClassicDesc else strings.quickMatchDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = ArenaSurface,
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = onStartMatch,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SaffronGold,
                            contentColor = StadiumIndigo
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("start_match_button")
                    ) {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.startMatch,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 620.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    SectionLabel(strings.selectHomeTeam)
                    TeamPickerRow(
                        teams = teams,
                        selectedTeamId = selectedHomeTeamId,
                        disabledTeamId = null,
                        onSelect = onSelectHomeTeam,
                        testPrefix = "home_team"
                    )

                    SectionLabel(strings.selectAwayTeam)
                    TeamPickerRow(
                        teams = teams,
                        selectedTeamId = selectedAwayTeamId,
                        disabledTeamId = selectedHomeTeamId,
                        onSelect = onSelectAwayTeam,
                        testPrefix = "away_team"
                    )

                    SectionLabel(strings.firstInningsRole)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(true to strings.chaseFirst, false to strings.defendFirst).forEach { (chase, label) ->
                            FilterChip(
                                selected = playerChasesFirst == chase,
                                onClick = { onSelectChaseFirst(chase) },
                                label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SaffronGold,
                                    selectedLabelColor = StadiumIndigo,
                                    containerColor = ArenaSurface,
                                    labelColor = ChalkWhite
                                ),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    SectionLabel(strings.matchDuration)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        durationOptions.forEach { sec ->
                            val label = if (sec % 60 == 0) "${sec / 60} min" else "${sec}s"
                            FilterChip(
                                selected = inningsDurationSeconds == sec,
                                onClick = { onSelectDuration(sec) },
                                label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ElectricCyan,
                                    selectedLabelColor = StadiumIndigo,
                                    containerColor = ArenaSurface,
                                    labelColor = ChalkWhite
                                ),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    SectionLabel(strings.difficulty)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val diffLabels = mapOf(
                            AiDifficulty.BEGINNER to strings.beginner,
                            AiDifficulty.INTERMEDIATE to strings.intermediate,
                            AiDifficulty.ADVANCED to strings.advanced
                        )
                        AiDifficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = difficulty == diff,
                                onClick = { onSelectDifficulty(diff) },
                                label = { Text(diffLabels[diff] ?: diff.name, style = MaterialTheme.typography.labelLarge) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SaffronGold,
                                    selectedLabelColor = StadiumIndigo,
                                    containerColor = ArenaSurface,
                                    labelColor = ChalkWhite
                                ),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = SaffronGold,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun TeamPickerRow(
    teams: List<KhoTeam>,
    selectedTeamId: String,
    disabledTeamId: String?,
    onSelect: (String) -> Unit,
    testPrefix: String
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(teams, key = { it.id }) { team ->
            val selected = team.id == selectedTeamId
            val disabled = team.id == disabledTeamId
            val avgOvr = team.roster.take(9).map { it.attributes.overall }.average().toInt()
            Card(
                onClick = { if (!disabled) onSelect(team.id) },
                enabled = !disabled,
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) ArenaSurfaceVariant else ArenaSurface,
                    disabledContainerColor = ArenaSurface.copy(alpha = 0.4f)
                ),
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) SaffronGold else ArenaOutline
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .width(164.dp)
                    .testTag("${testPrefix}_${team.shortCode}")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = Color(team.primaryColorHex),
                            shape = CircleShape,
                            border = BorderStroke(2.dp, Color(team.secondaryColorHex)),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = team.shortCode,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChalkWhite
                                )
                            }
                        }
                        Surface(
                            color = StadiumIndigo,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "OVR $avgOvr",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = team.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (disabled) MutedSlate else ChalkWhite,
                        maxLines = 1
                    )
                    Text(
                        text = team.city,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
            }
        }
    }
}

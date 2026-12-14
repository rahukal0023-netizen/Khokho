package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.data.TeamCatalog
import com.example.domain.model.KhoTeam
import com.example.domain.model.TeamPlayer
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceVariant
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.StadiumIndigo
import com.example.ui.theme.TurfEmerald

@Composable
fun TeamCustomizerScreen(
    strings: AppStrings,
    teams: List<KhoTeam>,
    selectedTeamId: String,
    onSelectTeam: (String) -> Unit,
    onUpdateTeam: (teamId: String, name: String, primary: Long, secondary: Long) -> Unit,
    onSwapStarterAndSub: (teamId: String, starterId: String, subId: String) -> Unit,
    onSetCaptain: (teamId: String, playerId: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val team = teams.firstOrNull { it.id == selectedTeamId } ?: teams.first()
    var nameInput by remember(team.id) { mutableStateOf(team.name) }
    var selectedStarterForSwap by remember(team.id) { mutableStateOf<String?>(null) }

    val starters = team.startingIds.mapNotNull { id -> team.roster.find { it.id == id } }
    val subs = team.substituteIds.mapNotNull { id -> team.roster.find { it.id == id } }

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
                    text = strings.teamBuilder,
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(teams, key = { it.id }) { t ->
                            val isSel = t.id == team.id
                            Surface(
                                color = if (isSel) SaffronGold else ArenaSurface,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, if (isSel) SaffronGold else ArenaOutline),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSelectTeam(t.id) }
                            ) {
                                Text(
                                    text = "${t.shortCode} • ${t.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSel) StadiumIndigo else ChalkWhite,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    // Customize Name & Jersey Palette
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, ArenaOutline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = strings.customizeTeam,
                                style = MaterialTheme.typography.titleMedium,
                                color = SaffronGold
                            )
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = {
                                    nameInput = it
                                    onUpdateTeam(team.id, it, team.primaryColorHex, team.secondaryColorHex)
                                },
                                label = { Text(strings.teamName) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SaffronGold,
                                    unfocusedBorderColor = ArenaOutline,
                                    focusedTextColor = ChalkWhite,
                                    unfocusedTextColor = ChalkWhite,
                                    focusedLabelColor = SaffronGold,
                                    unfocusedLabelColor = MutedSlate
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("team_name_input")
                            )

                            Text(
                                text = strings.jerseyColors,
                                style = MaterialTheme.typography.labelLarge,
                                color = ChalkWhite
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                TeamCatalog.jerseyPaletteOptions.forEach { (prim, sec) ->
                                    val isChosen = team.primaryColorHex == prim
                                    Surface(
                                        color = Color(prim),
                                        shape = CircleShape,
                                        border = BorderStroke(if (isChosen) 3.dp else 1.5.dp, if (isChosen) ChalkWhite else Color(sec)),
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                onUpdateTeam(team.id, nameInput, prim, sec)
                                            }
                                    ) {
                                        if (isChosen) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = ChalkWhite
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = strings.swapStarterHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ElectricCyan
                    )

                    Text(
                        text = "${strings.startersCount} (${starters.size})",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChalkWhite
                    )
                }
            }

            items(starters, key = { it.id }) { player ->
                Box(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                    PlayerRosterCard(
                        player = player,
                        isCaptain = player.id == team.captainId,
                        isSelectedForSwap = player.id == selectedStarterForSwap,
                        isStarter = true,
                        teamColor = Color(team.primaryColorHex),
                        onClick = {
                            selectedStarterForSwap = if (selectedStarterForSwap == player.id) null else player.id
                        },
                        onSetCaptain = { onSetCaptain(team.id, player.id) }
                    )
                }
            }

            item {
                Box(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                    Text(
                        text = "${strings.subsCount} (${subs.size})",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MutedSlate
                    )
                }
            }

            items(subs, key = { it.id }) { sub ->
                Box(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                    PlayerRosterCard(
                        player = sub,
                        isCaptain = false,
                        isSelectedForSwap = false,
                        isStarter = false,
                        teamColor = Color(team.secondaryColorHex),
                        onClick = {
                            val starterId = selectedStarterForSwap
                            if (starterId != null) {
                                onSwapStarterAndSub(team.id, starterId, sub.id)
                                selectedStarterForSwap = null
                            }
                        },
                        onSetCaptain = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerRosterCard(
    player: TeamPlayer,
    isCaptain: Boolean,
    isSelectedForSwap: Boolean,
    isStarter: Boolean,
    teamColor: Color,
    onClick: () -> Unit,
    onSetCaptain: () -> Unit
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelectedForSwap) ArenaSurfaceVariant else ArenaSurface
        ),
        border = BorderStroke(
            width = if (isSelectedForSwap) 2.dp else 1.dp,
            color = if (isSelectedForSwap) ElectricCyan else ArenaOutline
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = teamColor,
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "#${player.jerseyNumber}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChalkWhite
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = ChalkWhite
                        )
                        if (isCaptain) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = SaffronGold,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "C",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = StadiumIndigo,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${player.role.name} • OVR ${player.attributes.overall}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }

                if (isStarter) {
                    IconButton(
                        onClick = onSetCaptain,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Assign Captain",
                            tint = if (isCaptain) SaffronGold else MutedSlate
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniStatBar("SPD", player.attributes.speed, SaffronGold, Modifier.weight(1f))
                MiniStatBar("AGI", player.attributes.agility, ElectricCyan, Modifier.weight(1f))
                MiniStatBar("CHS", player.attributes.chasing, TurfEmerald, Modifier.weight(1f))
                MiniStatBar("DDG", player.attributes.dodging, Color(0xFFF472B6), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MiniStatBar(
    label: String,
    value: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
            Text(value.toString(), style = MaterialTheme.typography.labelSmall, color = ChalkWhite)
        }
        Spacer(modifier = Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            color = color,
            trackColor = StadiumIndigo,
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
        )
    }
}

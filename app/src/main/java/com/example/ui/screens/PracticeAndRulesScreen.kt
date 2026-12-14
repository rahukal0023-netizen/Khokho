package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppStrings
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.ClayTerracotta
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.StadiumIndigo
import com.example.ui.theme.TurfDeep
import com.example.ui.theme.TurfEmerald

@Composable
fun PracticeAndRulesScreen(
    strings: AppStrings,
    showDrillsFirst: Boolean,
    onStartChasingDrill: () -> Unit,
    onStartDefendingDrill: () -> Unit,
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
                    text = if (showDrillsFirst) strings.practiceDrills else strings.rulesAndControls,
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
                    // Practice Drill Launchers
                    DrillCard(
                        title = strings.drillChasingTitle,
                        description = strings.drillChasingDesc,
                        buttonLabel = strings.startMatch,
                        accent = SaffronGold,
                        icon = Icons.Default.DirectionsRun,
                        testTag = "start_chasing_drill",
                        onClick = onStartChasingDrill
                    )

                    DrillCard(
                        title = strings.drillDefendingTitle,
                        description = strings.drillDefendingDesc,
                        buttonLabel = strings.startMatch,
                        accent = ElectricCyan,
                        icon = Icons.Default.Shield,
                        testTag = "start_defending_drill",
                        onClick = onStartDefendingDrill
                    )

                    // Court Diagram Card
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, ArenaOutline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "OFFICIAL KHO-KHO COURT & RULES",
                                style = MaterialTheme.typography.titleMedium,
                                color = SaffronGold
                            )
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                            ) {
                                val pad = 12.dp.toPx()
                                val w = size.width - pad * 2
                                val h = size.height - pad * 2
                                drawRect(color = TurfDeep, topLeft = Offset(pad, pad), size = Size(w, h))
                                drawRect(
                                    color = ChalkWhite,
                                    topLeft = Offset(pad, pad),
                                    size = Size(w, h),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                                val laneY = pad + h / 2f
                                val laneH = 14.dp.toPx()
                                val poleL = pad + w * 0.08f
                                val poleR = pad + w * 0.92f
                                drawRect(
                                    color = ClayTerracotta,
                                    topLeft = Offset(poleL, laneY - laneH / 2f),
                                    size = Size(poleR - poleL, laneH)
                                )
                                drawCircle(color = SaffronGold, radius = 6.dp.toPx(), center = Offset(poleL, laneY))
                                drawCircle(color = SaffronGold, radius = 6.dp.toPx(), center = Offset(poleR, laneY))
                                for (i in 0 until 8) {
                                    val bx = poleL + (poleR - poleL) * ((i + 1f) / 9f)
                                    drawRect(
                                        color = ChalkWhite,
                                        topLeft = Offset(bx - 4.dp.toPx(), laneY - 4.dp.toPx()),
                                        size = Size(8.dp.toPx(), 8.dp.toPx())
                                    )
                                }
                            }
                            RuleBullet("1. Direction Lock", "Active chasers cannot reverse direction between the two poles—continue to the pole or give KHO.")
                            RuleBullet("2. Central Lane", "Chasers cannot cross the central lane between poles. Approach a seated teammate and tap KHO! to switch halves.")
                            RuleBullet("3. Pole Turn", "Run past either wooden pole into the Free Zone to unlock your direction and switch halves.")
                            RuleBullet("4. Tag & Dive", "Tag any of the 3 active defenders for +1 point. Use DIVE for an extra reach lunge.")
                            RuleBullet("5. Defending", "Defenders can cross the central lane anytime! Use DODGE to evade diving chasers.")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrillCard(
    title: String,
    description: String,
    buttonLabel: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = title, style = MaterialTheme.typography.headlineMedium, color = ChalkWhite)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = description, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = StadiumIndigo),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag(testTag)
            ) {
                Text(buttonLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun RuleBullet(title: String, desc: String) {
    Column {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = TurfEmerald)
        Text(text = desc, style = MaterialTheme.typography.bodyMedium, color = ChalkWhite.copy(alpha = 0.85f))
    }
}

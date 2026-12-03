package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameConfig
import com.example.data.RouletteSegment
import com.example.data.UserProfile
import com.example.ui.theme.DramaEmerald
import com.example.ui.theme.DramaGold
import com.example.ui.theme.DramaRose
import com.example.ui.theme.DramaSky
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random

private const val ONE_DAY_MS = 24L * 60L * 60L * 1000L

@Composable
fun GamesHubScreen(
    profile: UserProfile,
    games: List<GameConfig>,
    segments: List<RouletteSegment>,
    onPlayRoulette: (RouletteSegment, Boolean) -> Unit,
    onPlayRouletteTick: () -> Unit,
    onPlayTreasure: (Long, Boolean, Boolean) -> Unit,
    onPlayAviator: (Long, Boolean, Boolean, Long, Double?) -> Unit,
    onPlayArcade: (GameConfig, Long, Boolean) -> Unit,
    onBuyRoundsForGame: (GameConfig) -> Unit,
) {
    val tabs = listOf("Roleta", "Aviator", "Tesouro", "40+ Jogos")
    var selectedTab by remember { mutableIntStateOf(0) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(tabs.indices.toList()) { idx ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(tabs[idx]) },
                    modifier = Modifier.testTag("game_tab_$idx"),
                )
            }
        }

        when (selectedTab) {
            0 -> RouletteGameView(
                profile = profile,
                gameConfig = games.firstOrNull { it.id == "roleta" } ?: GameConfig(id = "roleta", name = "Roleta Premiada"),
                segments = segments,
                nowMs = nowMs,
                onSpinComplete = onPlayRoulette,
                onTick = onPlayRouletteTick,
                onBuyRounds = {
                    val g = games.firstOrNull { it.id == "roleta" } ?: GameConfig(id = "roleta", name = "Roleta Premiada")
                    onBuyRoundsForGame(g)
                },
            )
            1 -> AviatorGameView(
                profile = profile,
                gameConfig = games.firstOrNull { it.id == "aviator" } ?: GameConfig(id = "aviator", name = "Aviator Crash"),
                nowMs = nowMs,
                onFinishRound = onPlayAviator,
                onBuyRounds = {
                    val g = games.firstOrNull { it.id == "aviator" } ?: GameConfig(id = "aviator", name = "Aviator Crash")
                    onBuyRoundsForGame(g)
                },
            )
            2 -> TreasureHuntGameView(
                profile = profile,
                gameConfig = games.firstOrNull { it.id == "tesouro" } ?: GameConfig(id = "tesouro", name = "Caça ao Tesouro"),
                nowMs = nowMs,
                onOpenChest = onPlayTreasure,
                onBuyRounds = {
                    val g = games.firstOrNull { it.id == "tesouro" } ?: GameConfig(id = "tesouro", name = "Caça ao Tesouro")
                    onBuyRoundsForGame(g)
                },
            )
            else -> AllArcadeGamesView(
                profile = profile,
                games = games.filter { it.id !in listOf("roleta", "aviator", "tesouro") && it.active },
                nowMs = nowMs,
                onPlayGame = onPlayArcade,
                onBuyRounds = onBuyRoundsForGame,
            )
        }
    }
}

private fun formatCountdown(remainingMs: Long): String {
    val totalSec = (remainingMs / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return "%02d:%02d:%02d".format(h, m, s)
}

@Composable
private fun RouletteGameView(
    profile: UserProfile,
    gameConfig: GameConfig,
    segments: List<RouletteSegment>,
    nowMs: Long,
    onSpinComplete: (RouletteSegment, Boolean) -> Unit,
    onTick: () -> Unit,
    onBuyRounds: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    var spinning by remember { mutableStateOf(false) }
    var lastResultLabel by remember { mutableStateOf<String?>(null) }

    val freeElapsed = nowMs - profile.lastFreeSpinEpochMs
    val freeAvailable = profile.lastFreeSpinEpochMs == 0L || freeElapsed >= ONE_DAY_MS
    val countdownMs = (ONE_DAY_MS - freeElapsed).coerceAtLeast(0L)
    val canSpin = freeAvailable || profile.rouletteSpins > 0L

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp),
                ) {
                    Text("Jogue para Ganhar • Roleta Diária", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp)) {
                            Text(
                                text = "Rodadas compradas: ${profile.rouletteSpins}",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                        Surface(
                            color = if (freeAvailable) DramaEmerald.copy(alpha = 0.2f) else Color(0xFF283142),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(
                                text = if (freeAvailable) "1 Giro Grátis Disponível!" else "Grátis em ${formatCountdown(countdownMs)}",
                                color = if (freeAvailable) DramaEmerald else Color.LightGray,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Spinning Roulette Wheel
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(268.dp)) {
                        val safeSegments = if (segments.isEmpty()) listOf(RouletteSegment(label = "10 Pts", weight = 10)) else segments
                        Canvas(modifier = Modifier.size(248.dp)) {
                            val sweep = 360f / safeSegments.size
                            rotate(rotation.value) {
                                safeSegments.forEachIndexed { idx, seg ->
                                    drawArc(
                                        color = parseHexColor(seg.colorHex, DramaGold),
                                        startAngle = idx * sweep - 90f,
                                        sweepAngle = sweep,
                                        useCenter = true,
                                    )
                                    drawArc(
                                        color = Color(0xFF0E1117),
                                        startAngle = idx * sweep - 90f,
                                        sweepAngle = sweep,
                                        useCenter = true,
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                }
                            }
                            drawCircle(color = Color(0xFF111622), radius = 26.dp.toPx())
                            drawCircle(color = DramaGold, radius = 26.dp.toPx(), style = Stroke(width = 3.dp.toPx()))
                        }

                        // Top pointer triangle
                        Canvas(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .size(24.dp),
                        ) {
                            val p = Path().apply {
                                moveTo(size.width / 2f, size.height)
                                lineTo(0f, 0f)
                                lineTo(size.width, 0f)
                                close()
                            }
                            drawPath(p, color = Color.White)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    if (lastResultLabel != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Resultado: $lastResultLabel",
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    if (canSpin) {
                        Button(
                            enabled = !spinning,
                            onClick = {
                                if (segments.isEmpty()) return@Button
                                spinning = true
                                val totalWeight = segments.sumOf { it.weight.coerceAtLeast(1L) }
                                var roll = Random.nextLong(totalWeight)
                                var chosenIdx = 0
                                for (i in segments.indices) {
                                    roll -= segments[i].weight.coerceAtLeast(1L)
                                    if (roll < 0L) {
                                        chosenIdx = i
                                        break
                                    }
                                }
                                val chosen = segments[chosenIdx]
                                val sweep = 360f / segments.size
                                val targetMod = 360f - (chosenIdx * sweep + sweep / 2f)
                                val currentMod = rotation.value % 360f
                                val delta = 360f * 6f + ((targetMod - currentMod + 360f) % 360f)

                                scope.launch {
                                    val tickJob = launch {
                                        repeat(18) {
                                            onTick()
                                            delay(160L + it * 15L)
                                        }
                                    }
                                    rotation.animateTo(
                                        targetValue = rotation.value + delta,
                                        animationSpec = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                                    )
                                    tickJob.cancel()
                                    spinning = false
                                    lastResultLabel = chosen.label
                                    onSpinComplete(chosen, freeAvailable)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DramaGold, contentColor = Color.Black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("spin_roulette_button"),
                        ) {
                            Icon(Icons.Filled.Casino, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (spinning) "Girando..." else if (freeAvailable) "Girar Grátis (1x Hoje)" else "Girar Roleta (${profile.rouletteSpins} disp.)",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    } else {
                        Button(
                            onClick = onBuyRounds,
                            colors = ButtonDefaults.buttonColors(containerColor = DramaSky, contentColor = Color.Black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("buy_roulette_rounds_button"),
                        ) {
                            Icon(Icons.Filled.ShoppingCart, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Comprar Rodadas da Roleta (${gameConfig.roundsPerPackage}x por R$ %.2f)".format(gameConfig.roundPriceCents / 100.0))
                        }
                    }
                }
            }
        }

        // Prize legend
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Prêmios configurados nesta Roleta:", fontWeight = FontWeight.Bold)
                    segments.forEach { seg ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(seg.colorHex, DramaGold)),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(seg.label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AviatorGameView(
    profile: UserProfile,
    gameConfig: GameConfig,
    nowMs: Long,
    onFinishRound: (Long, Boolean, Boolean, Long, Double?) -> Unit,
    onBuyRounds: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var useWalletBet by remember { mutableStateOf(false) }
    var betText by remember { mutableStateOf("1.00") }
    var flying by remember { mutableStateOf(false) }
    var crashed by remember { mutableStateOf(false) }
    var cashedOut by remember { mutableStateOf(false) }
    var currentMultiplier by remember { mutableDoubleStateOf(1.0) }
    var crashPoint by remember { mutableDoubleStateOf(2.0) }
    var statusText by remember { mutableStateOf("Defina sua aposta ou use sua rodada grátis.") }

    val freeElapsed = nowMs - profile.lastFreeAviatorEpochMs
    val freeAvailable = profile.lastFreeAviatorEpochMs == 0L || freeElapsed >= ONE_DAY_MS
    val countdownMs = (ONE_DAY_MS - freeElapsed).coerceAtLeast(0L)
    val hasRounds = freeAvailable || profile.aviatorRounds > 0L

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Aviator Crash", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (freeAvailable) "1 Grátis Hoje" else "${profile.aviatorRounds} rodadas • ${formatCountdown(countdownMs)}",
                            color = if (freeAvailable) DramaEmerald else DramaGold,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Live Takeoff Canvas
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0A0F1A))
                            .border(1.dp, if (crashed) DramaRose else DramaSky, RoundedCornerShape(16.dp)),
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val progress = ((currentMultiplier - 1.0) / 6.0).toFloat().coerceIn(0f, 1f)
                            val endX = 40f + (size.width - 90f) * progress
                            val endY = size.height - 30f - (size.height - 70f) * progress
                            val path = Path().apply {
                                moveTo(30f, size.height - 25f)
                                quadraticTo(endX * 0.55f, size.height - 25f, endX, endY)
                            }
                            drawPath(
                                path = path,
                                color = if (crashed) DramaRose else DramaGold,
                                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                            )
                            drawCircle(
                                color = if (crashed) DramaRose else DramaSky,
                                radius = 10.dp.toPx(),
                                center = Offset(endX, endY),
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.FlightTakeoff,
                                contentDescription = "Avião",
                                tint = if (crashed) DramaRose else DramaGold,
                                modifier = Modifier.size(38.dp),
                            )
                            Text(
                                text = "%.2fx".format(currentMultiplier),
                                color = if (crashed) DramaRose else if (cashedOut) DramaEmerald else Color.White,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 36.sp,
                            )
                            Text(
                                text = statusText,
                                color = Color.LightGray,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Apostar com saldo da Carteira (R$ %.2f)".format(profile.walletBalanceCents / 100.0))
                        Switch(
                            checked = useWalletBet,
                            onCheckedChange = { if (!flying) useWalletBet = it },
                            modifier = Modifier.testTag("aviator_wallet_bet_switch"),
                        )
                    }

                    if (useWalletBet) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = betText,
                            onValueChange = { if (!flying) betText = it },
                            label = { Text("Valor da aposta em R$ (Mín R$ %.2f)".format(gameConfig.minBetCents / 100.0)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    if (flying) {
                        Button(
                            onClick = {
                                if (!crashed && !cashedOut) {
                                    cashedOut = true
                                    flying = false
                                    val betCents = if (useWalletBet) {
                                        ((betText.replace(',', '.').toDoubleOrNull() ?: 1.0) * 100.0).roundToLong()
                                    } else {
                                        50L
                                    }
                                    val winCents = (betCents * currentMultiplier).roundToLong().coerceAtMost((gameConfig.maxWinReais * 100.0).roundToLong())
                                    statusText = "Cash-out em %.2fx! Ganhou R$ %.2f".format(currentMultiplier, winCents / 100.0)
                                    onFinishRound(betCents, useWalletBet, freeAvailable, winCents, currentMultiplier)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DramaEmerald, contentColor = Color.Black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("aviator_cashout_button"),
                        ) {
                            Text("SACAR AGORA (%.2fx)".format(currentMultiplier), fontWeight = FontWeight.Bold)
                        }
                    } else if (hasRounds || useWalletBet) {
                        Button(
                            onClick = {
                                val betCents = if (useWalletBet) {
                                    ((betText.replace(',', '.').toDoubleOrNull() ?: 1.0) * 100.0).roundToLong()
                                } else {
                                    50L
                                }
                                if (useWalletBet && (betCents < gameConfig.minBetCents || profile.walletBalanceCents < betCents)) {
                                    statusText = "Saldo insuficiente ou abaixo da aposta mínima."
                                    return@Button
                                }
                                flying = true
                                crashed = false
                                cashedOut = false
                                currentMultiplier = 1.0
                                val winChance = gameConfig.winRatePercent.coerceIn(10L, 90L)
                                val maxMult = gameConfig.maxMultiplier.coerceIn(1.5, 50.0)
                                crashPoint = if (Random.nextLong(100) < winChance) {
                                    (1.4 + Random.nextDouble() * (maxMult.coerceAtMost(8.0) - 1.4))
                                } else {
                                    1.05 + Random.nextDouble() * 0.45
                                }
                                statusText = "Decolando! Toque em SACAR antes do crash!"

                                scope.launch {
                                    while (flying && !cashedOut) {
                                        delay(120L)
                                        currentMultiplier += 0.06
                                        if (currentMultiplier >= crashPoint) {
                                            flying = false
                                            crashed = true
                                            statusText = "Avião voou em %.2fx!".format(crashPoint)
                                            onFinishRound(betCents, useWalletBet, freeAvailable, 0L, null)
                                            break
                                        }
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DramaGold, contentColor = Color.Black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("aviator_start_button"),
                        ) {
                            Text(
                                text = if (useWalletBet) "Decolar com Saldo" else if (freeAvailable) "Decolar Grátis (1x Hoje)" else "Decolar (${profile.aviatorRounds} rodadas)",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    } else {
                        Button(
                            onClick = onBuyRounds,
                            colors = ButtonDefaults.buttonColors(containerColor = DramaSky, contentColor = Color.Black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("buy_aviator_rounds_button"),
                        ) {
                            Icon(Icons.Filled.ShoppingCart, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Comprar Rodadas Aviator (${gameConfig.roundsPerPackage}x por R$ %.2f)".format(gameConfig.roundPriceCents / 100.0))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TreasureHuntGameView(
    profile: UserProfile,
    gameConfig: GameConfig,
    nowMs: Long,
    onOpenChest: (Long, Boolean, Boolean) -> Unit,
    onBuyRounds: () -> Unit,
) {
    var chestStates by remember { mutableStateOf(List(9) { "?" }) }
    var lastMessage by remember { mutableStateOf("Escolha um baú! Encontre o tesouro de R$ 10,00. Custa 100 pontos ou 1 rodada.") }
    var payWithPoints by remember { mutableStateOf(false) }

    val freeElapsed = nowMs - profile.lastFreeTreasureEpochMs
    val freeAvailable = profile.lastFreeTreasureEpochMs == 0L || freeElapsed >= ONE_DAY_MS
    val countdownMs = (ONE_DAY_MS - freeElapsed).coerceAtLeast(0L)
    val canPlay = freeAvailable || profile.treasureRounds > 0L || (payWithPoints && profile.points >= 100L)

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Caça ao Tesouro Real", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (freeAvailable) "1 Baú Grátis Hoje • Prêmio máximo: R$ 10,00" else "Rodadas: ${profile.treasureRounds} • Próxima grátis: ${formatCountdown(countdownMs)}",
                        color = DramaGold,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Jogar usando 100 pontos (${profile.points} pts)")
                        Switch(checked = payWithPoints, onCheckedChange = { payWithPoints = it })
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(lastMessage, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))

                    // 3x3 Treasure Chests Grid
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (row in 0 until 3) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                for (col in 0 until 3) {
                                    val idx = row * 3 + col
                                    val stateLabel = chestStates[idx]
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = when (stateLabel) {
                                                "R$ 10!" -> DramaEmerald.copy(alpha = 0.25f)
                                                "Vazio" -> Color(0xFF2B2330)
                                                else -> Color(0xFF1F293D)
                                            }
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(88.dp)
                                            .border(
                                                1.dp,
                                                when (stateLabel) {
                                                    "R$ 10!" -> DramaEmerald
                                                    "Vazio" -> DramaRose
                                                    else -> DramaGold.copy(alpha = 0.5f)
                                                },
                                                RoundedCornerShape(14.dp),
                                            )
                                            .clickable(enabled = canPlay) {
                                                val won = Random.nextInt(100) < gameConfig.winRatePercent.toInt().coerceIn(10, 80)
                                                val winCents = if (won) 1000L else 0L
                                                chestStates = chestStates.mapIndexed { i, old ->
                                                    if (i == idx) (if (won) "R$ 10!" else "Vazio") else old
                                                }
                                                lastMessage = if (won) {
                                                    "PARABÉNS! Você achou o tesouro de R$ 10,00!"
                                                } else {
                                                    "Baú #${idx + 1} está VAZIO! Tente outro baú ou compre mais rodadas."
                                                }
                                                onOpenChest(winCents, freeAvailable && !payWithPoints, payWithPoints)
                                            }
                                            .testTag("treasure_chest_$idx"),
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.fillMaxSize(),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LockOpen,
                                                contentDescription = "Baú ${idx + 1}",
                                                tint = if (stateLabel == "Vazio") DramaRose else DramaGold,
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = if (stateLabel == "?") "Baú #${idx + 1}" else stateLabel,
                                                fontWeight = FontWeight.Bold,
                                                color = if (stateLabel == "Vazio") DramaRose else Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    if (!canPlay) {
                        Button(
                            onClick = onBuyRounds,
                            colors = ButtonDefaults.buttonColors(containerColor = DramaSky, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            Icon(Icons.Filled.ShoppingCart, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Comprar Rodadas Caça ao Tesouro")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { chestStates = List(9) { "?" } },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Reiniciar Baús")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllArcadeGamesView(
    profile: UserProfile,
    games: List<GameConfig>,
    nowMs: Long,
    onPlayGame: (GameConfig, Long, Boolean) -> Unit,
    onBuyRounds: (GameConfig) -> Unit,
) {
    val freeElapsed = nowMs - profile.lastFreeArcadeEpochMs
    val freeAvailable = profile.lastFreeArcadeEpochMs == 0L || freeElapsed >= ONE_DAY_MS
    val countdownMs = (ONE_DAY_MS - freeElapsed).coerceAtLeast(0L)
    val canPlay = freeAvailable || profile.arcadeRounds > 0L

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp),
            ) {
                Text(
                    text = "${games.size} Jogos Disponíveis • Rodadas: ${profile.arcadeRounds}",
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (freeAvailable) "1 Grátis Hoje" else formatCountdown(countdownMs),
                    color = if (freeAvailable) DramaEmerald else DramaGold,
                    fontFamily = JetBrainsMonoFontFamily,
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 165.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(games, key = { it.id }) { game ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("arcade_game_${game.id}"),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = DramaGold)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = game.category,
                                color = DramaSky,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = game.name,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Até R$ %.2f • %d%% ganho".format(game.maxWinReais, game.winRatePercent),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        if (canPlay) {
                            Button(
                                onClick = {
                                    val won = Random.nextInt(100) < game.winRatePercent.toInt()
                                    val wonCents = if (won) (20L + Random.nextLong(100L)).coerceAtMost((game.maxWinReais * 100.0).roundToLong()) else 0L
                                    onPlayGame(game, wonCents, freeAvailable)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Jogar")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onBuyRounds(game) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Comprar R$ %.2f".format(game.roundPriceCents / 100.0))
                            }
                        }
                    }
                }
            }
        }
    }
}

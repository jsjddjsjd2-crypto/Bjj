package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ToastRewardEvent
import com.example.ui.theme.DramaEmerald
import com.example.ui.theme.DramaGold
import com.example.ui.theme.DramaSky
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin

@Composable
fun AnimatedBalanceCounter(
    targetCents: Long,
    modifier: Modifier = Modifier,
    prefix: String = "R$ ",
    color: Color = MaterialTheme.colorScheme.primary,
    fontSizeSp: Int = 28,
) {
    val animatedVal by animateFloatAsState(
        targetValue = targetCents.toFloat(),
        animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
        label = "balance_counter",
    )
    val cents = animatedVal.roundToLong().coerceAtLeast(0L)
    val reais = cents / 100.0
    Text(
        text = "$prefix%.2f".format(reais).replace('.', ','),
        color = color,
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSizeSp.sp,
        modifier = modifier,
    )
}

@Composable
fun AnimatedPointsCounter(
    targetPoints: Long,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontSizeSp: Int = 18,
) {
    val animatedVal by animateFloatAsState(
        targetValue = targetPoints.toFloat(),
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "points_counter",
    )
    Text(
        text = "${animatedVal.roundToLong()} pts",
        color = color,
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSizeSp.sp,
        modifier = modifier,
    )
}

@Composable
fun SpinningPointOrb(
    progress: Float,
    totalPoints: Long,
    ballStyle: String,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 2400 else 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orb_angle",
    )

    val (ringBrush, coreColor, badgeText) = when (ballStyle) {
        "NEON_CIANO" -> Triple(
            Brush.sweepGradient(listOf(DramaSky, Color(0xFFA855F7), DramaSky)),
            Color(0xFF0A192F),
            "⚡",
        )
        "CRISTAL_NATAL" -> Triple(
            Brush.sweepGradient(listOf(Color(0xFFEF4444), Color(0xFF22C55E), DramaGold, Color(0xFFEF4444))),
            Color(0xFF18241C),
            "🎄",
        )
        "FOGOS_2027" -> Triple(
            Brush.sweepGradient(listOf(DramaGold, Color(0xFFF43F5E), DramaSky, DramaGold)),
            Color(0xFF1B1426),
            "2027",
        )
        else -> Triple(
            Brush.sweepGradient(listOf(DramaGold, Color(0xFFFFE082), DramaSky, DramaGold)),
            Color(0xFF141821),
            "★",
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(4.dp)
            .testTag("spinning_points_orb"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(66.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(spinAngle),
            ) {
                drawCircle(
                    brush = ringBrush,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            Canvas(modifier = Modifier.size(54.dp)) {
                drawArc(
                    color = DramaEmerald,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(coreColor)
                    .border(1.dp, DramaGold.copy(alpha = 0.6f), CircleShape),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = badgeText,
                        color = DramaGold,
                        fontSize = if (badgeText.length > 2) 9.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        color = Color.White,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Surface(
            color = Color.Black.copy(alpha = 0.72f),
            shape = RoundedCornerShape(8.dp),
        ) {
            Text(
                text = "$totalPoints pts",
                color = DramaGold,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
fun SeasonalEffectsOverlay(seasonalTheme: String) {
    if (seasonalTheme == "NENHUM") return

    val infiniteTransition = rememberInfiniteTransition(label = "seasonal_fx")
    val tick by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "seasonal_tick",
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val count = 26
        for (i in 0 until count) {
            val seed = (i * 137.5f)
            val xFrac = ((seed % 100f) / 100f)
            val yFrac = ((tick + (i * 0.07f)) % 1.0f)
            val x = w * xFrac + sin((yFrac * 2f * PI + i).toDouble()).toFloat() * 18f
            val y = h * yFrac

            if (seasonalTheme == "NATAL_2026") {
                drawCircle(
                    color = if (i % 4 == 0) Color(0xFFEF4444).copy(alpha = 0.35f)
                    else if (i % 4 == 1) Color(0xFF22C55E).copy(alpha = 0.35f)
                    else Color.White.copy(alpha = 0.45f),
                    radius = (3f + (i % 4) * 1.4f),
                    center = Offset(x, y),
                )
            } else {
                // FIM_DE_ANO_2027 gold & sky sparkles / fireworks
                val color = if (i % 3 == 0) DramaGold.copy(alpha = 0.42f)
                else if (i % 3 == 1) DramaSky.copy(alpha = 0.38f)
                else Color(0xFFF43F5E).copy(alpha = 0.35f)
                val radius = (2.5f + (i % 4) * 1.6f)
                drawCircle(color = color, radius = radius, center = Offset(x, y))
                if (i % 7 == 0) {
                    val burstProgress = ((tick * 2f + i * 0.2f) % 1f)
                    val cx = w * ((i * 0.19f) % 0.8f + 0.1f)
                    val cy = h * ((i * 0.13f) % 0.4f + 0.08f)
                    for (ray in 0 until 8) {
                        val angle = (ray * PI / 4.0)
                        val r = 24f * burstProgress
                        drawCircle(
                            color = DramaGold.copy(alpha = (1f - burstProgress) * 0.55f),
                            radius = 2.5f,
                            center = Offset(
                                cx + cos(angle).toFloat() * r,
                                cy + sin(angle).toFloat() * r,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RewardToastBanner(
    event: ToastRewardEvent?,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(event?.id) {
        if (event != null) {
            delay(3200L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = event != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (event != null) {
            Surface(
                color = Color(0xFF12231B),
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DramaEmerald, RoundedCornerShape(16.dp))
                    .testTag("reward_toast_banner"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MonetizationOn,
                        contentDescription = "Recompensa creditada",
                        tint = DramaGold,
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = event.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        val detail = buildString {
                            if (event.pointsAdded > 0L) append("+${event.pointsAdded} pontos ")
                            if (event.centsAdded > 0L) append("+R$ %.2f ".format(event.centsAdded / 100.0))
                            append("creditado na carteira em tempo real!")
                        }
                        Text(
                            text = detail,
                            color = DramaEmerald,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingSupportBubble(
    onOpenAi: () -> Unit,
    onOpenHuman: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.secondary,
            shape = CircleShape,
            shadowElevation = 8.dp,
            modifier = Modifier
                .size(48.dp)
                .clickable { onOpenAi() }
                .testTag("floating_ai_support_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "Assistente Virtual 24h",
                    tint = MaterialTheme.colorScheme.onSecondary,
                )
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = CircleShape,
            shadowElevation = 8.dp,
            modifier = Modifier
                .size(48.dp)
                .clickable { onOpenHuman() }
                .testTag("floating_human_support_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.SupportAgent,
                    contentDescription = "Suporte Humano",
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

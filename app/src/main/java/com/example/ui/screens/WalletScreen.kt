package com.example.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Pix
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.WithdrawalRequest
import com.example.ui.components.AnimatedBalanceCounter
import com.example.ui.components.AnimatedPointsCounter
import com.example.ui.theme.DramaEmerald
import com.example.ui.theme.DramaGold
import com.example.ui.theme.DramaRose
import com.example.ui.theme.DramaSky
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun WalletScreen(
    profile: UserProfile,
    config: AppConfig,
    withdrawals: List<WithdrawalRequest>,
    transactions: List<WalletTransaction>,
    onConvertPoints: (Long) -> Unit,
    onRequestWithdrawal: (String, String, Long) -> Unit,
) {
    var pixKey by remember { mutableStateOf("") }
    var pixKeyType by remember { mutableStateOf("CPF") }
    val minCents = (config.minWithdrawReais * 100.0).roundToLong().coerceAtLeast(10L)
    var selectedWithdrawCents by remember(minCents) { mutableLongStateOf(minCents) }
    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Real-Time Animated Wallet & Points Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(22.dp)),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = DramaGold)
                        Spacer(Modifier.width(8.dp))
                        Text("Carteira Real em Tempo Real", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    AnimatedBalanceCounter(
                        targetCents = profile.walletBalanceCents,
                        fontSizeSp = 34,
                        modifier = Modifier.testTag("wallet_animated_balance"),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AnimatedPointsCounter(
                            targetPoints = profile.points,
                            color = DramaSky,
                            modifier = Modifier.testTag("wallet_animated_points"),
                        )
                        Text(
                            text = "100 pts = R$ 0,01",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    val convertiblePoints = (profile.points / 100L) * 100L
                    Button(
                        enabled = convertiblePoints >= 100L,
                        onClick = { onConvertPoints(convertiblePoints) },
                        colors = ButtonDefaults.buttonColors(containerColor = DramaSky, contentColor = Color.Black),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("convert_points_button"),
                    ) {
                        Icon(Icons.Filled.CurrencyExchange, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (convertiblePoints >= 100L) {
                                "Trocar $convertiblePoints pts por R$ %.2f".format((convertiblePoints / 100L) / 100.0)
                            } else {
                                "Acumule 100 pts para trocar por R$ 0,01"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // PIX Withdrawal Request Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Pix, contentDescription = null, tint = DramaEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("Sacar via PIX", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Saque a partir de R$ %.2f • Prazo: Cairá em até 7 dias úteis.".format(minCents / 100.0),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    val tiers = listOf(minCents, 5000L, 10000L).distinct().sorted()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        tiers.forEach { tierCents ->
                            FilterChip(
                                selected = selectedWithdrawCents == tierCents,
                                onClick = { selectedWithdrawCents = tierCents },
                                label = { Text("R$ %.2f".format(tierCents / 100.0)) },
                                modifier = Modifier.testTag("withdraw_tier_${tierCents}"),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("CPF", "EMAIL", "TELEFONE", "ALEATORIA").forEach { type ->
                            FilterChip(
                                selected = pixKeyType == type,
                                onClick = { pixKeyType = type },
                                label = { Text(type) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = pixKey,
                        onValueChange = { pixKey = it },
                        label = { Text("Sua chave PIX ($pixKeyType)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pix_key_input"),
                    )

                    Button(
                        enabled = pixKey.trim().length >= 3 && profile.walletBalanceCents >= selectedWithdrawCents,
                        onClick = {
                            onRequestWithdrawal(pixKey, pixKeyType, selectedWithdrawCents)
                            pixKey = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DramaGold, contentColor = Color.Black),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("request_pix_withdrawal_button"),
                    ) {
                        Text("Solicitar Saque de R$ %.2f".format(selectedWithdrawCents / 100.0), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Withdrawal History with Status & Date
        item {
            Text(
                text = "Histórico de Saques PIX (${withdrawals.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        if (withdrawals.isEmpty()) {
            item {
                Text(
                    text = "Você ainda não solicitou saques. Quando atingir o valor mínimo, solicite via PIX acima.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(withdrawals, key = { it.id }) { wd ->
                val (statusLabel, statusColor) = when (wd.status) {
                    "APROVADO" -> "Aprovado" to DramaEmerald
                    "REJEITADO" -> "Rejeitado" to DramaRose
                    "EM_ANALISE" -> "Em Análise" to DramaGold
                    else -> "Pendente" to DramaSky
                }
                val dt = wd.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Agora"
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("withdrawal_card_${wd.id}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "R$ %.2f".format(wd.amountCents / 100.0),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Surface(color = statusColor.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = statusLabel,
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Chave (${wd.pixKeyType}): ${wd.pixKey}")
                        Text("Solicitado em: $dt • Cairá em até ${wd.estimatedDays} dias úteis", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (wd.adminNote.isNotBlank()) {
                            Text("Obs.: ${wd.adminNote}", style = MaterialTheme.typography.labelSmall, color = DramaGold)
                        }
                    }
                }
            }
        }

        // Financial & Points Ledger
        item {
            Text(
                text = "Extrato Detalhado (${transactions.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        items(transactions.take(30), key = { it.id }) { tx ->
            val dt = tx.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Agora"
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tx.title, fontWeight = FontWeight.SemiBold)
                        Text(dt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        if (tx.pointsDelta != 0L) {
                            Text(
                                text = "${if (tx.pointsDelta > 0) "+" else ""}${tx.pointsDelta} pts",
                                color = if (tx.pointsDelta > 0) DramaGold else DramaRose,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (tx.amountCentsDelta != 0L) {
                            val sign = if (tx.amountCentsDelta > 0) "+" else "-"
                            val absVal = kotlin.math.abs(tx.amountCentsDelta) / 100.0
                            Text(
                                text = "${sign}R$ %.2f".format(absVal),
                                color = if (tx.amountCentsDelta > 0) DramaEmerald else DramaRose,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

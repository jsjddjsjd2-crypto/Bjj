package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.GameConfig
import com.example.data.ReceiptValidationResult
import com.example.data.StoreOrder
import com.example.data.UiState
import com.example.ui.theme.DramaEmerald
import com.example.ui.theme.DramaGold
import com.example.ui.theme.DramaRose
import com.example.ui.theme.DramaSky
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun StoreScreen(
    games: List<GameConfig>,
    orders: List<StoreOrder>,
    config: AppConfig,
    preselectedGameId: String?,
    receiptAnalysisState: UiState<ReceiptValidationResult>?,
    onAnalyzeReceipt: (android.graphics.Bitmap, Double, String) -> Unit,
    onClearReceiptAnalysis: () -> Unit,
    onCreateOrder: (String, String, Long, Long, String, String, Boolean) -> Unit,
    onStatusMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    // Put Roulette FIRST, then Aviator, Treasure, and remaining games (each separated cleanly!)
    val orderedGames = remember(games) {
        val priority = listOf("roleta", "aviator", "tesouro")
        val top = priority.mapNotNull { id -> games.firstOrNull { it.id == id } }
        val rest = games.filter { it.id !in priority && it.active }
        top + rest
    }

    var selectedGame by remember(orderedGames, preselectedGameId) {
        mutableStateOf(
            orderedGames.firstOrNull { it.id == preselectedGameId }
                ?: orderedGames.firstOrNull()
                ?: GameConfig(id = "roleta", name = "Roleta Premiada", roundPriceCents = 200L, roundsPerPackage = 2L)
        )
    }

    LaunchedEffect(preselectedGameId, orderedGames) {
        if (preselectedGameId != null) {
            orderedGames.firstOrNull { it.id == preselectedGameId }?.let { selectedGame = it }
        }
    }

    var packageMultiplier by remember { mutableIntStateOf(1) }
    val roundsToBuy = selectedGame.roundsPerPackage * packageMultiplier
    val totalPriceCents = selectedGame.roundPriceCents * packageMultiplier
    val totalPriceBrl = totalPriceCents / 100.0

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()?.let { bmp ->
                onAnalyzeReceipt(bmp, totalPriceBrl, config.pixReceiverKey)
            } ?: onStatusMessage("Não foi possível abrir a imagem selecionada.")
        }
    }

    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Text(
                text = "Loja de Rodadas por Jogo",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Cada jogo possui seu pacote exclusivo de rodadas (sem misturar). A Roleta aparece primeiro!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Per-game selector cards (Roulette FIRST)
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(orderedGames.take(15), key = { it.id }) { game ->
                    val isSel = game.id == selectedGame.id
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .width(175.dp)
                            .border(
                                width = if (isSel) 2.dp else 1.dp,
                                color = if (isSel) MaterialTheme.colorScheme.primary else Color.Transparent,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable {
                                selectedGame = game
                                onClearReceiptAnalysis()
                            }
                            .testTag("store_game_${game.id}"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = game.category.uppercase(),
                                color = DramaSky,
                                style = MaterialTheme.typography.labelSmall,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = game.name,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            Text(
                                text = "${game.roundsPerPackage} rodadas = R$ %.2f".format(game.roundPriceCents / 100.0),
                                color = DramaGold,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Package Selector for selected game
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pacote selecionado: ${selectedGame.name}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3, 5).forEach { mult ->
                            val rCount = selectedGame.roundsPerPackage * mult
                            val rPrice = (selectedGame.roundPriceCents * mult) / 100.0
                            FilterChip(
                                selected = packageMultiplier == mult,
                                onClick = { packageMultiplier = mult },
                                label = { Text("${rCount}x • R$ %.2f".format(rPrice)) },
                                modifier = Modifier.testTag("store_pack_${mult}"),
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Chave PIX para Depósito:", style = MaterialTheme.typography.labelSmall, color = DramaSky)
                                Text(
                                    text = config.pixReceiverKey,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Total: R$ %.2f • $roundsToBuy rodadas de ${selectedGame.name}".format(totalPriceBrl),
                                    color = DramaGold,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(config.pixReceiverKey))
                                    onStatusMessage("Chave PIX copiada: ${config.pixReceiverKey}")
                                },
                                modifier = Modifier.testTag("copy_pix_key_button"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar chave PIX", tint = DramaGold)
                            }
                        }
                    }

                    // Receipt AI Photo Picker Validation
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("upload_pix_receipt_button"),
                    ) {
                        Icon(Icons.Filled.ReceiptLong, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Enviar Comprovante PIX (Validação IA)")
                    }

                    when (receiptAnalysisState) {
                        is UiState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Validando valor e data do comprovante com IA...")
                            }
                        }
                        is UiState.Success -> {
                            val r = receiptAnalysisState.data
                            Surface(
                                color = if (r.isValidReceipt) DramaEmerald.copy(alpha = 0.16f) else DramaRose.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = if (r.isValidReceipt) DramaEmerald else DramaRose)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (r.isValidReceipt) "Comprovante Validado por IA" else "Verificação pendente",
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Text("Valor lido: R$ %.2f • Data: ${r.dateText}".format(r.amountBrl))
                                    Text(r.summary, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        is UiState.Error -> {
                            Text(receiptAnalysisState.message, color = MaterialTheme.colorScheme.error)
                        }
                        null -> {}
                    }

                    val aiData = (receiptAnalysisState as? UiState.Success)?.data
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val summary = aiData?.let {
                                    "IA: R$ %.2f • ${it.dateText} • ${it.summary}".format(it.amountBrl)
                                } ?: "Comprovante enviado pelo app"
                                onCreateOrder(
                                    selectedGame.id,
                                    selectedGame.name,
                                    roundsToBuy,
                                    totalPriceCents,
                                    config.pixReceiverKey,
                                    summary,
                                    aiData?.isValidReceipt == true,
                                )
                                onClearReceiptAnalysis()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DramaGold, contentColor = Color.Black),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("submit_store_order_button"),
                        ) {
                            Icon(Icons.Filled.ShoppingCart, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Confirmar Pedido", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                val msg = "Olá! Fiz um PIX de R$ %.2f para comprar $roundsToBuy rodadas de ${selectedGame.name} no Drama Pix.".format(totalPriceBrl)
                                val encoded = URLEncoder.encode(msg, "UTF-8")
                                val digits = config.pixReceiverKey.filter { it.isDigit() }
                                val phone = if (digits.startsWith("55")) digits else "55$digits"
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$phone?text=$encoded")))
                                }
                            },
                            modifier = Modifier.height(50.dp).testTag("whatsapp_receipt_button"),
                        ) {
                            Icon(Icons.Filled.Send, contentDescription = "WhatsApp")
                            Spacer(Modifier.width(4.dp))
                            Text("WhatsApp")
                        }
                    }
                }
            }
        }

        // Order History
        item {
            Text(
                text = "Meus Pedidos da Loja (${orders.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        if (orders.isEmpty()) {
            item {
                Text(
                    text = "Nenhum pedido realizado ainda. Escolha um pacote acima para comprar rodadas via PIX.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(orders, key = { it.id }) { order ->
                val statusColor = when (order.status) {
                    "APROVADO" -> DramaEmerald
                    "REJEITADO" -> DramaRose
                    "EM_ANALISE" -> DramaGold
                    else -> DramaSky
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(order.packageTitle, fontWeight = FontWeight.Bold)
                            Surface(color = statusColor.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = order.status.replace('_', ' '),
                                    color = statusColor,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Valor: R$ %.2f • PIX: ${order.pixKey}".format(order.priceCents / 100.0))
                        if (order.receiptSummary.isNotBlank()) {
                            Text(order.receiptSummary, style = MaterialTheme.typography.bodyMedium, color = DramaSky)
                        }
                        val dt = order.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Agora"
                        Text(
                            text = if (order.delivered) "Creditado na sua conta em 1s! • $dt" else "Solicitado em $dt",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (order.delivered) DramaEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

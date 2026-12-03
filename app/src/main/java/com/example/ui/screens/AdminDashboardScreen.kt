package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.GameConfig
import com.example.data.Raffle
import com.example.data.RaffleEntry
import com.example.data.RouletteSegment
import com.example.data.StoreOrder
import com.example.data.SupportMessage
import com.example.data.SupportTicket
import com.example.data.UserProfile
import com.example.data.VideoItem
import com.example.data.WithdrawalRequest
import com.example.ui.theme.DramaEmerald
import com.example.ui.theme.DramaGold
import com.example.ui.theme.DramaRose
import com.example.ui.theme.DramaSky

@Composable
fun AdminDashboardScreen(
    users: List<UserProfile>,
    withdrawals: List<WithdrawalRequest>,
    orders: List<StoreOrder>,
    videos: List<VideoItem>,
    games: List<GameConfig>,
    segments: List<RouletteSegment>,
    config: AppConfig,
    raffles: List<Raffle>,
    raffleEntries: List<RaffleEntry>,
    tickets: List<SupportTicket>,
    activeTicketMessages: List<SupportMessage>,
    onBack: () -> Unit,
    onSetUserAccess: (String, Boolean, Boolean) -> Unit,
    onGrantRoundsAll: (Long, Long, Long, Long) -> Unit,
    onUpdateWithdrawal: (WithdrawalRequest, String, String) -> Unit,
    onUpdateOrder: (StoreOrder, String) -> Unit,
    onSaveVideo: (VideoItem) -> Unit,
    onSaveGame: (GameConfig) -> Unit,
    onSaveSegment: (RouletteSegment) -> Unit,
    onSaveConfig: (AppConfig, Boolean) -> Unit,
    onSaveRaffle: (Raffle) -> Unit,
    onObserveRaffleEntries: (String) -> Unit,
    onOpenTicket: (SupportTicket) -> Unit,
    onReplyTicket: (SupportTicket, String) -> Unit,
    onCloseTicket: (String) -> Unit,
    onSendNotification: (String, String, String, String) -> Unit,
) {
    val sections = listOf(
        "Usuários",
        "Saques PIX",
        "Pedidos Loja",
        "Vídeos",
        "Roleta & Jogos",
        "Interface & Update",
        "Sorteios",
        "Tickets & Push",
    )
    var selectedSection by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
            Column {
                Text("Painel Administrativo CMS", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = DramaGold)
                Text("Controle total em tempo real • v${config.publishedVersion}", style = MaterialTheme.typography.labelSmall)
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(sections.indices.toList()) { idx ->
                FilterChip(
                    selected = selectedSection == idx,
                    onClick = { selectedSection = idx },
                    label = { Text(sections[idx]) },
                    modifier = Modifier.testTag("admin_tab_$idx"),
                )
            }
        }

        when (selectedSection) {
            0 -> AdminUsersAnalyticsTab(users, withdrawals, orders, onSetUserAccess, onGrantRoundsAll)
            1 -> AdminWithdrawalsTab(withdrawals, config, onUpdateWithdrawal, onSaveConfig)
            2 -> AdminOrdersTab(orders, onUpdateOrder)
            3 -> AdminVideosTab(videos, onSaveVideo)
            4 -> AdminGamesAndRouletteTab(games, segments, config, onSaveGame, onSaveSegment, onSaveConfig)
            5 -> AdminInterfaceAndUpdateTab(config, onSaveConfig)
            6 -> AdminRafflesTab(raffles, raffleEntries, onObserveRaffleEntries, onSaveRaffle)
            7 -> AdminTicketsAndPushTab(tickets, activeTicketMessages, config, onSaveConfig, onOpenTicket, onReplyTicket, onCloseTicket, onSendNotification)
        }
    }
}

@Composable
private fun AdminUsersAnalyticsTab(
    users: List<UserProfile>,
    withdrawals: List<WithdrawalRequest>,
    orders: List<StoreOrder>,
    onSetUserAccess: (String, Boolean, Boolean) -> Unit,
    onGrantRoundsAll: (Long, Long, Long, Long) -> Unit,
) {
    val onlineCount = users.count { it.online }
    val pendingWd = withdrawals.count { it.status == "PENDENTE" || it.status == "EM_ANALISE" }
    val pendingOrd = orders.count { it.status != "APROVADO" && it.status != "REJEITADO" }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Analytics em Tempo Real", fontWeight = FontWeight.Bold, color = DramaGold)
                    Text("Online agora: $onlineCount • Total cadastrados: ${users.size}")
                    Text("Saques aguardando: $pendingWd • Pedidos na loja pendentes: $pendingOrd")
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { onGrantRoundsAll(1L, 1L, 1L, 1L) },
                        modifier = Modifier.fillMaxWidth().testTag("admin_grant_all_rounds"),
                    ) {
                        Text("Enviar +1 Rodada Grátis em Todos Jogos para Todos")
                    }
                }
            }
        }
        items(users, key = { it.userId }) { u ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(u.displayName, fontWeight = FontWeight.Bold)
                        Text(if (u.online) "● ONLINE" else "○ Offline", color = if (u.online) DramaEmerald else Color.Gray)
                    }
                    Text("${u.email} • ${u.points} pts • R$ %.2f".format(u.walletBalanceCents / 100.0))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onSetUserAccess(u.userId, !u.blocked, u.deleted) }) {
                            Text(if (u.blocked) "Desbloquear" else "Bloquear")
                        }
                        Button(
                            onClick = { onSetUserAccess(u.userId, true, !u.deleted) },
                            colors = ButtonDefaults.buttonColors(containerColor = DramaRose),
                        ) {
                            Text(if (u.deleted) "Restaurar" else "Excluir")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminWithdrawalsTab(
    withdrawals: List<WithdrawalRequest>,
    config: AppConfig,
    onUpdateWithdrawal: (WithdrawalRequest, String, String) -> Unit,
    onSaveConfig: (AppConfig, Boolean) -> Unit,
) {
    var minWithdrawText by remember(config.minWithdrawReais) { mutableStateOf("%.2f".format(config.minWithdrawReais)) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Limite Mínimo de Saque PIX", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = minWithdrawText,
                        onValueChange = { minWithdrawText = it },
                        label = { Text("Valor mínimo (R$)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            val v = minWithdrawText.replace(',', '.').toDoubleOrNull() ?: 0.10
                            onSaveConfig(config.copy(minWithdrawReais = v), false)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Salvar Limite de Saque")
                    }
                }
            }
        }
        items(withdrawals, key = { it.id }) { wd ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${wd.userName} • R$ %.2f • ${wd.status}".format(wd.amountCents / 100.0), fontWeight = FontWeight.Bold)
                    Text("PIX (${wd.pixKeyType}): ${wd.pixKey}")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onUpdateWithdrawal(wd, "EM_ANALISE", "Em análise pela equipe") }) {
                            Text("Analisar")
                        }
                        Button(
                            onClick = { onUpdateWithdrawal(wd, "APROVADO", "PIX enviado!") },
                            colors = ButtonDefaults.buttonColors(containerColor = DramaEmerald, contentColor = Color.Black),
                        ) {
                            Text("Aprovar")
                        }
                        Button(
                            onClick = { onUpdateWithdrawal(wd, "REJEITADO", "Chave inválida ou revisão") },
                            colors = ButtonDefaults.buttonColors(containerColor = DramaRose),
                        ) {
                            Text("Rejeitar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOrdersTab(
    orders: List<StoreOrder>,
    onUpdateOrder: (StoreOrder, String) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (orders.isEmpty()) {
            item { Text("Nenhum pedido de compra realizado ainda.") }
        }
        items(orders, key = { it.id }) { ord ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${ord.userName} • ${ord.packageTitle}", fontWeight = FontWeight.Bold)
                    Text("Valor: R$ %.2f • Status: ${ord.status}".format(ord.priceCents / 100.0))
                    if (ord.aiVerified) {
                        Text("✓ Validado automaticamente por IA", color = DramaEmerald, fontWeight = FontWeight.Bold)
                    }
                    if (ord.receiptSummary.isNotBlank()) {
                        Text(ord.receiptSummary, style = MaterialTheme.typography.bodyMedium, color = DramaSky)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onUpdateOrder(ord, "APROVADO") },
                            colors = ButtonDefaults.buttonColors(containerColor = DramaEmerald, contentColor = Color.Black),
                        ) {
                            Text("Aprovar (Entregar em 1s)")
                        }
                        Button(
                            onClick = { onUpdateOrder(ord, "REJEITADO") },
                            colors = ButtonDefaults.buttonColors(containerColor = DramaRose),
                        ) {
                            Text("Rejeitar")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminVideosTab(
    videos: List<VideoItem>,
    onSaveVideo: (VideoItem) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Doramas") }
    var platform by remember { mutableStateOf("YouTube") }
    var videoUrl by remember { mutableStateOf("") }
    var coverUrl by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(true) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Adicionar Filme / Dorama / Série (Com ou Sem Link)", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Doramas", "Séries", "Filmes", "Novelinhas", "Anúncios").forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("YouTube", "Netflix", "Streaming").forEach { p ->
                            FilterChip(selected = platform == p, onClick = { platform = p }, label = { Text(p) })
                        }
                    }
                    OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it }, label = { Text("Link do vídeo (YouTube, MP4 ou vazio)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = coverUrl, onValueChange = { coverUrl = it }, label = { Text("Link da capa (opcional)") }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Ativo para os usuários")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            onSaveVideo(
                                VideoItem(
                                    title = title.trim(),
                                    category = category,
                                    platform = platform,
                                    videoUrl = videoUrl.trim(),
                                    thumbnailUrl = coverUrl.trim(),
                                    durationSeconds = 180L,
                                    active = active,
                                    featured = true,
                                    rewardMinPoints = 5L,
                                    rewardMaxPoints = 20L,
                                )
                            )
                            title = ""
                            videoUrl = ""
                            coverUrl = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Salvar Vídeo no Catálogo")
                    }
                }
            }
        }

        items(videos.take(20), key = { it.id }) { v ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(v.title, fontWeight = FontWeight.Bold)
                        Text("${v.platform} • ${v.category} • ${if (v.active) "Ativo" else "Sincronizando"}")
                    }
                    OutlinedButton(onClick = { onSaveVideo(v.copy(active = !v.active)) }) {
                        Text(if (v.active) "Pausar" else "Ativar")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminGamesAndRouletteTab(
    games: List<GameConfig>,
    segments: List<RouletteSegment>,
    config: AppConfig,
    onSaveGame: (GameConfig) -> Unit,
    onSaveSegment: (RouletteSegment) -> Unit,
    onSaveConfig: (AppConfig, Boolean) -> Unit,
) {
    var segLabel by remember { mutableStateOf("") }
    var segType by remember { mutableStateOf("POINTS") }
    var segVal by remember { mutableStateOf("10") }
    var segWeight by remember { mutableStateOf("15") }

    val aviator = games.firstOrNull { it.id == "aviator" } ?: GameConfig(id = "aviator", name = "Aviator Crash")
    var avMaxMult by remember(aviator.maxMultiplier) { mutableStateOf(aviator.maxMultiplier.toString()) }
    var avWinRate by remember(aviator.winRatePercent) { mutableStateOf(aviator.winRatePercent.toString()) }
    var avPrice by remember(aviator.roundPriceCents) { mutableStateOf("%.2f".format(aviator.roundPriceCents / 100.0)) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gerenciamento de Aviator", fontWeight = FontWeight.Bold, color = DramaSky)
                    OutlinedTextField(value = avMaxMult, onValueChange = { avMaxMult = it }, label = { Text("Multiplicador máximo") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = avWinRate, onValueChange = { avWinRate = it }, label = { Text("Taxa de vitória (%)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = avPrice, onValueChange = { avPrice = it }, label = { Text("Preço do pacote (R$)") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSaveGame(
                                aviator.copy(
                                    maxMultiplier = avMaxMult.replace(',', '.').toDoubleOrNull() ?: 25.0,
                                    winRatePercent = avWinRate.toLongOrNull() ?: 45L,
                                    roundPriceCents = ((avPrice.replace(',', '.').toDoubleOrNull() ?: 2.0) * 100.0).toLong(),
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Salvar Aviator")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gerenciamento de Roleta", fontWeight = FontWeight.Bold, color = DramaGold)
                    OutlinedTextField(value = segLabel, onValueChange = { segLabel = it }, label = { Text("Texto do prêmio (ex: Mais uma chance)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("POINTS", "REAIS", "RETRY", "EMPTY").forEach { t ->
                            FilterChip(selected = segType == t, onClick = { segType = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = segVal, onValueChange = { segVal = it }, label = { Text("Valor (pts ou centavos)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = segWeight, onValueChange = { segWeight = it }, label = { Text("Peso probabilidade (1..100)") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        enabled = segLabel.isNotBlank(),
                        onClick = {
                            onSaveSegment(
                                RouletteSegment(
                                    label = segLabel.trim(),
                                    rewardType = segType,
                                    rewardValue = segVal.toDoubleOrNull() ?: 0.0,
                                    weight = segWeight.toLongOrNull() ?: 10L,
                                    colorHex = "#F5C542",
                                    sortOrder = segments.size.toLong(),
                                )
                            )
                            segLabel = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Adicionar Segmento na Roleta")
                    }
                }
            }
        }

        items(games.take(12), key = { it.id }) { g ->
            var pText by remember(g.id, g.roundPriceCents) { mutableStateOf("%.2f".format(g.roundPriceCents / 100.0)) }
            var rText by remember(g.id, g.roundsPerPackage) { mutableStateOf(g.roundsPerPackage.toString()) }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${g.name} (${g.category})", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = rText, onValueChange = { rText = it }, label = { Text("Rodadas") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = pText, onValueChange = { pText = it }, label = { Text("Preço R$") }, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            onSaveGame(
                                g.copy(
                                    roundsPerPackage = rText.toLongOrNull() ?: 2L,
                                    roundPriceCents = ((pText.replace(',', '.').toDoubleOrNull() ?: 2.0) * 100.0).toLong(),
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Atualizar Preço de ${g.name}")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminInterfaceAndUpdateTab(
    config: AppConfig,
    onSaveConfig: (AppConfig, Boolean) -> Unit,
) {
    var primaryHex by remember(config.draftPrimaryColorHex) { mutableStateOf(config.draftPrimaryColorHex) }
    var accentHex by remember(config.draftAccentColorHex) { mutableStateOf(config.draftAccentColorHex) }
    var ballStyle by remember(config.draftBallStyle) { mutableStateOf(config.draftBallStyle) }
    var seasonalTheme by remember(config.draftSeasonalTheme) { mutableStateOf(config.draftSeasonalTheme) }
    var updateTitle by remember(config.updateTitle) { mutableStateOf(config.updateTitle) }
    var updateNotes by remember(config.updateNotes) { mutableStateOf(config.updateNotes) }
    var maintEnabled by remember(config.maintenanceEnabled) { mutableStateOf(config.maintenanceEnabled) }
    var maintMsg by remember(config.maintenanceMessage) { mutableStateOf(config.maintenanceMessage) }
    var maintReturn by remember(config.maintenanceReturnTime) { mutableStateOf(config.maintenanceReturnTime) }
    var qrActive by remember(config.qrScanActive) { mutableStateOf(config.qrScanActive) }
    var qrCode by remember(config.qrScanCode) { mutableStateOf(config.qrScanCode) }
    var qrRewardType by remember(config.qrScanRewardType) { mutableStateOf(config.qrScanRewardType) }
    var qrRewardAmt by remember(config.qrScanRewardAmount) { mutableStateOf(config.qrScanRewardAmount.toString()) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cores, Bola Girando & Animação Natal/2027", fontWeight = FontWeight.Bold, color = DramaGold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("#F5C542" to "Ouro", "#38BDF8" to "Azul", "#22C55E" to "Esmeralda", "#F43F5E" to "Rubi").forEach { (hex, name) ->
                            FilterChip(selected = primaryHex == hex, onClick = { primaryHex = hex }, label = { Text(name) })
                        }
                    }
                    Text("Estilo da Bola Contadora:", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("DOURADO_CLASSICO", "NEON_CIANO", "CRISTAL_NATAL", "FOGOS_2027").forEach { style ->
                            FilterChip(selected = ballStyle == style, onClick = { ballStyle = style }, label = { Text(style.take(10)) })
                        }
                    }
                    Text("Animação Sazonal (Natal / Fim de Ano 2027):", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("NENHUM", "NATAL_2026", "FIM_DE_ANO_2027").forEach { theme ->
                            FilterChip(selected = seasonalTheme == theme, onClick = { seasonalTheme = theme }, label = { Text(theme) })
                        }
                    }
                    OutlinedTextField(value = updateTitle, onValueChange = { updateTitle = it }, label = { Text("Título da Atualização") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = updateNotes, onValueChange = { updateNotes = it }, label = { Text("Novidades da Atualização") }, modifier = Modifier.fillMaxWidth())

                    val updatedCfg = config.copy(
                        draftPrimaryColorHex = primaryHex,
                        draftAccentColorHex = accentHex,
                        draftBallStyle = ballStyle,
                        draftSeasonalTheme = seasonalTheme,
                        updateTitle = updateTitle,
                        updateNotes = updateNotes,
                        maintenanceEnabled = maintEnabled,
                        maintenanceMessage = maintMsg,
                        maintenanceReturnTime = maintReturn,
                        qrScanActive = qrActive,
                        qrScanCode = qrCode,
                        qrScanRewardType = qrRewardType,
                        qrScanRewardAmount = qrRewardAmt.toDoubleOrNull() ?: 50.0,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onSaveConfig(updatedCfg, false) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Salvar Rascunho")
                        }
                        Button(
                            onClick = { onSaveConfig(updatedCfg, true) },
                            colors = ButtonDefaults.buttonColors(containerColor = DramaGold, contentColor = Color.Black),
                            modifier = Modifier.weight(1f).testTag("publish_update_button"),
                        ) {
                            Text("Publicar Atualização", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Modo Manutenção & QR Code Premiado", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Ativar Modo Manutenção")
                        Switch(checked = maintEnabled, onCheckedChange = { maintEnabled = it })
                    }
                    OutlinedTextField(value = maintMsg, onValueChange = { maintMsg = it }, label = { Text("Mensagem manutenção") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = maintReturn, onValueChange = { maintReturn = it }, label = { Text("Horário retorno automático") }, modifier = Modifier.fillMaxWidth())

                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Ativar Campanha QR Code")
                        Switch(checked = qrActive, onCheckedChange = { qrActive = it })
                    }
                    OutlinedTextField(value = qrCode, onValueChange = { qrCode = it }, label = { Text("Código QR") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("POINTS", "REAIS").forEach { t ->
                            FilterChip(selected = qrRewardType == t, onClick = { qrRewardType = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = qrRewardAmt, onValueChange = { qrRewardAmt = it }, label = { Text("Valor recompensa QR") }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun AdminRafflesTab(
    raffles: List<Raffle>,
    entries: List<RaffleEntry>,
    onObserveEntries: (String) -> Unit,
    onSaveRaffle: (Raffle) -> Unit,
) {
    val current = raffles.firstOrNull() ?: Raffle(id = "raffle_main", title = "Mega Sorteio")
    LaunchedEffect(current.id) { onObserveEntries(current.id) }

    var title by remember(current.title) { mutableStateOf(current.title) }
    var prizeDesc by remember(current.prizeDescription) { mutableStateOf(current.prizeDescription) }
    var drawDate by remember(current.drawDateLabel) { mutableStateOf(current.drawDateLabel) }
    var liveNow by remember(current.liveNow) { mutableStateOf(current.liveNow) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gerenciar Sorteio ao Vivo (${entries.size} inscritos)", fontWeight = FontWeight.Bold, color = DramaGold)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = prizeDesc, onValueChange = { prizeDesc = it }, label = { Text("Prêmio") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = drawDate, onValueChange = { drawDate = it }, label = { Text("Data/Hora ao vivo") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Destacar AO VIVO na tela inicial")
                        Switch(checked = liveNow, onCheckedChange = { liveNow = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onSaveRaffle(current.copy(title = title, prizeDescription = prizeDesc, drawDateLabel = drawDate, liveNow = liveNow, active = true))
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Salvar Sorteio")
                        }
                        Button(
                            enabled = entries.isNotEmpty(),
                            onClick = {
                                val winner = entries.random()
                                onSaveRaffle(
                                    current.copy(
                                        title = title,
                                        prizeDescription = prizeDesc,
                                        drawDateLabel = drawDate,
                                        liveNow = true,
                                        active = true,
                                        winnerName = winner.participantName,
                                        winnerUserId = winner.userId,
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = DramaEmerald, contentColor = Color.Black),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Sortear Ao Vivo!")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminTicketsAndPushTab(
    tickets: List<SupportTicket>,
    activeTicketMessages: List<SupportMessage>,
    config: AppConfig,
    onSaveConfig: (AppConfig, Boolean) -> Unit,
    onOpenTicket: (SupportTicket) -> Unit,
    onReplyTicket: (SupportTicket, String) -> Unit,
    onCloseTicket: (String) -> Unit,
    onSendNotification: (String, String, String, String) -> Unit,
) {
    var selectedTicket by remember { mutableStateOf<SupportTicket?>(null) }
    var replyText by remember { mutableStateOf("") }
    var supportOnline by remember(config.supportOnline) { mutableStateOf(config.supportOnline) }
    var supportHours by remember(config.supportHoursLabel) { mutableStateOf(config.supportHoursLabel) }
    var pushTitle by remember { mutableStateOf("") }
    var pushBody by remember { mutableStateOf("") }

    LaunchedEffect(selectedTicket?.id) {
        selectedTicket?.let { onOpenTicket(it) }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Horário de Atendimento Humano", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Atendimento Humano Online")
                        Switch(checked = supportOnline, onCheckedChange = { supportOnline = it })
                    }
                    OutlinedTextField(value = supportHours, onValueChange = { supportHours = it }, label = { Text("Horário exibido") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { onSaveConfig(config.copy(supportOnline = supportOnline, supportHoursLabel = supportHours), false) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Salvar Status Suporte")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enviar Notificação Push para Todos", fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = pushTitle, onValueChange = { pushTitle = it }, label = { Text("Título") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pushBody, onValueChange = { pushBody = it }, label = { Text("Mensagem") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        enabled = pushTitle.isNotBlank() && pushBody.isNotBlank(),
                        onClick = {
                            onSendNotification("ALL", pushTitle, pushBody, "NOVO_VIDEO")
                            pushTitle = ""
                            pushBody = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Disparar Notificação")
                    }
                }
            }
        }

        if (selectedTicket != null) {
            val tk = selectedTicket!!
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Atendendo: ${tk.userName} • ${tk.subject}", fontWeight = FontWeight.Bold, color = DramaGold)
                        activeTicketMessages.forEach { m ->
                            Text("${m.senderName}: ${m.text}")
                        }
                        OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("Responder usuário") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                enabled = replyText.isNotBlank(),
                                onClick = {
                                    onReplyTicket(tk, replyText)
                                    replyText = ""
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Enviar")
                            }
                            Button(
                                onClick = {
                                    onCloseTicket(tk.id)
                                    selectedTicket = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DramaRose),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Encerrar (Avaliação)")
                            }
                        }
                    }
                }
            }
        }

        items(tickets, key = { it.id }) { tk ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${tk.userName} • ${tk.status}", fontWeight = FontWeight.Bold)
                        Text(tk.subject)
                        if (tk.rated) {
                            Text("Avaliação: ${tk.rating}★ ${tk.ratingComment}", color = DramaGold)
                        }
                    }
                    OutlinedButton(onClick = { selectedTicket = tk }) {
                        Text("Abrir")
                    }
                }
            }
        }
    }
}

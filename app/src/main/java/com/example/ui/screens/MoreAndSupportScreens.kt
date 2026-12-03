package com.example.ui.screens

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AiChatBubble
import com.example.data.AppConfig
import com.example.data.AppNotification
import com.example.data.Raffle
import com.example.data.RaffleEntry
import com.example.data.SupportMessage
import com.example.data.SupportTicket
import com.example.data.UserProfile
import com.example.ui.theme.DramaEmerald
import com.example.ui.theme.DramaGold
import com.example.ui.theme.DramaRose
import com.example.ui.theme.DramaSky
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun MoreHubScreen(
    profile: UserProfile,
    isAdmin: Boolean,
    config: AppConfig,
    raffles: List<Raffle>,
    raffleEntries: List<RaffleEntry>,
    notifications: List<AppNotification>,
    onObserveRaffleEntries: (String) -> Unit,
    onJoinRaffle: (String, String) -> Unit,
    onRedeemInvite: (String) -> Unit,
    onRedeemQr: (String) -> Unit,
    onUpdateSecurityAndLang: (Boolean, Boolean, String) -> Unit,
    onOpenSupport: (Int) -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSignOut: () -> Unit,
    onStatusMessage: (String) -> Unit,
) {
    val sections = listOf("Sorteios", "Convites & QR", "Notificações", "Segurança")
    var selectedSection by remember { mutableIntStateOf(0) }
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sections.indices.toList()) { idx ->
                    FilterChip(
                        selected = selectedSection == idx,
                        onClick = { selectedSection = idx },
                        label = { Text(sections[idx]) },
                        modifier = Modifier.testTag("more_section_$idx"),
                    )
                }
            }
        }

        // Hidden Admin entry ONLY visible when verified admin is logged in
        if (isAdmin) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF281B12)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, DramaGold, RoundedCornerShape(16.dp))
                        .clickable { onOpenAdminPanel() }
                        .testTag("admin_panel_entry_card"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp),
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = DramaGold, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Painel de Administrador", color = DramaGold, fontWeight = FontWeight.Bold)
                            Text("CMS completo, saques PIX, pedidos, usuários ao vivo e suporte", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        when (selectedSection) {
            0 -> {
                // Live Raffles ("Sorteios ao Vivo")
                items(raffles, key = { it.id }) { raffle ->
                    LaunchedEffect(raffle.id) { onObserveRaffleEntries(raffle.id) }
                    var participantName by remember { mutableStateOf(profile.displayName) }
                    val alreadyJoined = raffleEntries.any { it.userId == profile.userId }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = DramaGold)
                                Spacer(Modifier.width(8.dp))
                                Text(raffle.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                            Text(raffle.prizeDescription, color = DramaEmerald, fontWeight = FontWeight.SemiBold)
                            Text("Data do sorteio: ${raffle.drawDateLabel}")
                            Text("Participantes inscritos: ${raffleEntries.size}", style = MaterialTheme.typography.labelSmall)

                            if (raffle.winnerName.isNotBlank()) {
                                Surface(
                                    color = DramaGold.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "AO VIVO • NOME SORTEADO: ${raffle.winnerName}",
                                        color = DramaGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }

                            if (!alreadyJoined) {
                                OutlinedTextField(
                                    value = participantName,
                                    onValueChange = { participantName = it },
                                    label = { Text("Seu nome para o sorteio") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = { onJoinRaffle(raffle.id, participantName) },
                                    colors = ButtonDefaults.buttonColors(containerColor = DramaGold, contentColor = Color.Black),
                                    modifier = Modifier.fillMaxWidth().testTag("join_raffle_button"),
                                ) {
                                    Text("Participar do Sorteio", fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Text("Você já está inscrito neste sorteio!", color = DramaEmerald, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            1 -> {
                // Invite Friends (Anti-fraud network/device check) + QR Code Claim
                item {
                    var inputInvite by remember { mutableStateOf("") }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Share, contentDescription = null, tint = DramaSky)
                                Spacer(Modifier.width(8.dp))
                                Text("Convide Amigos e Ganhe", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                            Text("Cada convite válido libera +1 giro na Roleta e +1 rodada no Aviator! Proteção antifraude por rede Wi-Fi e dispositivo ativa.")
                            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp),
                                ) {
                                    Column {
                                        Text("Seu código:", style = MaterialTheme.typography.labelSmall)
                                        Text(profile.inviteCode, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = DramaGold)
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(profile.inviteCode))
                                            onStatusMessage("Código ${profile.inviteCode} copiado!")
                                        },
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar código")
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = inputInvite,
                                onValueChange = { inputInvite = it },
                                label = { Text("Inserir código de convite") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("invite_code_input"),
                            )
                            Button(
                                onClick = {
                                    onRedeemInvite(inputInvite)
                                    inputInvite = ""
                                },
                                modifier = Modifier.fillMaxWidth().testTag("redeem_invite_button"),
                            ) {
                                Text("Resgatar Código de Convite")
                            }
                        }
                    }
                }

                item {
                    var qrInput by remember { mutableStateOf("") }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = DramaGold)
                                Spacer(Modifier.width(8.dp))
                                Text("Resgate via QR Code / Código Promocional", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = if (config.qrScanActive) {
                                    "Campanha ativa pelo Administrador! Digite ou cole o código lido do QR Code."
                                } else {
                                    "Campanha de QR Code pausada no momento."
                                }
                            )
                            OutlinedTextField(
                                value = qrInput,
                                onValueChange = { qrInput = it },
                                label = { Text("Código do QR Code") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("qr_code_input"),
                            )
                            Button(
                                enabled = config.qrScanActive && qrInput.isNotBlank(),
                                onClick = {
                                    onRedeemQr(qrInput)
                                    qrInput = ""
                                },
                                modifier = Modifier.fillMaxWidth().testTag("redeem_qr_button"),
                            ) {
                                Text("Validar QR Code")
                            }
                        }
                    }
                }
            }
            2 -> {
                // Notifications
                if (notifications.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Icon(Icons.Filled.Notifications, contentDescription = null, tint = DramaGold)
                                Spacer(Modifier.height(6.dp))
                                Text("Nenhuma notificação nova no momento.")
                            }
                        }
                    }
                } else {
                    items(notifications, key = { it.id }) { n ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(n.title, fontWeight = FontWeight.Bold, color = DramaGold)
                                Spacer(Modifier.height(4.dp))
                                Text(n.body)
                            }
                        }
                    }
                }
            }
            else -> {
                // Security (2FA, Biometrics), Language, Support, Tutorial, Sign out
                item {
                    var twoFa by remember(profile.twoFactorEnabled) { mutableStateOf(profile.twoFactorEnabled) }
                    var bio by remember(profile.biometricEnabled) { mutableStateOf(profile.biometricEnabled) }
                    var lang by remember(profile.languageCode) { mutableStateOf(profile.languageCode) }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Security, contentDescription = null, tint = DramaEmerald)
                                Spacer(Modifier.width(8.dp))
                                Text("Segurança & Idioma", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Autenticação de Dois Fatores (2FA)")
                                Switch(checked = twoFa, onCheckedChange = { twoFa = it })
                            }
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Bloqueio Biométrico")
                                Switch(checked = bio, onCheckedChange = { bio = it })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("pt" to "Português", "en" to "English", "es" to "Español").forEach { (code, label) ->
                                    FilterChip(
                                        selected = lang == code,
                                        onClick = { lang = code },
                                        label = { Text(label) },
                                    )
                                }
                            }
                            Button(
                                onClick = { onUpdateSecurityAndLang(twoFa, bio, lang) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Salvar Preferências")
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onOpenSupport(0) },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("IA 24h")
                        }
                        OutlinedButton(
                            onClick = { onOpenSupport(1) },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Filled.SupportAgent, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Humano")
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onOpenTutorial,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Filled.HelpOutline, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Ver Tutorial de Boas-Vindas")
                    }
                }

                item {
                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(containerColor = DramaRose, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sair da Conta")
                    }
                }
            }
        }
    }
}

@Composable
fun SupportFullModal(
    initialTab: Int,
    profile: UserProfile,
    config: AppConfig,
    aiMessages: List<AiChatBubble>,
    aiLoading: Boolean,
    aiError: String?,
    tickets: List<SupportTicket>,
    activeTicketMessages: List<SupportMessage>,
    onSendAiMessage: (String) -> Unit,
    onCreateTicket: (String, String, (String) -> Unit) -> Unit,
    onOpenTicket: (SupportTicket) -> Unit,
    onSendTicketMessage: (SupportTicket, String) -> Unit,
    onRateTicket: (String, Long, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(initialTab) }
    var aiInput by remember { mutableStateOf("") }
    var searchKeyword by remember { mutableStateOf("") }
    var selectedTicketId by remember { mutableStateOf<String?>(null) }

    val activeTicket = tickets.firstOrNull { it.id == selectedTicketId } ?: tickets.firstOrNull()
    LaunchedEffect(activeTicket?.id) {
        if (activeTicket != null) {
            onOpenTicket(activeTicket)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
                .imePadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Central de Atendimento", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_support_modal")) {
                        Icon(Icons.Filled.Close, contentDescription = "Fechar atendimento")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        label = { Text("Assistente Virtual 24h") },
                        modifier = Modifier.testTag("support_tab_ai"),
                    )
                    FilterChip(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        label = { Text("Suporte Humano") },
                        modifier = Modifier.testTag("support_tab_human"),
                    )
                }

                Spacer(Modifier.height(8.dp))

                if (tab == 0) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        items(aiMessages, key = { it.id }) { msg ->
                            val bg = if (msg.fromUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            Box(
                                contentAlignment = if (msg.fromUser) Alignment.CenterEnd else Alignment.CenterStart,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Surface(
                                    color = bg,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(0.88f),
                                ) {
                                    Text(
                                        text = if (msg.text.isBlank() && msg.isStreaming) "Digitando resposta..." else msg.text,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (aiLoading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
                    }
                    if (aiError != null) {
                        Text(aiError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        OutlinedTextField(
                            value = aiInput,
                            onValueChange = { aiInput = it },
                            placeholder = { Text("Pergunte qualquer dúvida...") },
                            modifier = Modifier.weight(1f).testTag("ai_chat_input"),
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            enabled = !aiLoading && aiInput.isNotBlank(),
                            onClick = {
                                val t = aiInput
                                aiInput = ""
                                onSendAiMessage(t)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("ai_chat_send_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                } else {
                    // Human Support with business hours, ticket queue, search, persistent messages, and star rating
                    Surface(
                        color = if (config.supportOnline) DramaEmerald.copy(alpha = 0.16f) else DramaGold.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (config.supportOnline) "Suporte Humano Online • ${config.supportHoursLabel}" else "Fora do horário de atendimento • ${config.supportHoursLabel}",
                                fontWeight = FontWeight.Bold,
                                color = if (config.supportOnline) DramaEmerald else DramaGold,
                            )
                            Text("Envie sua mensagem no ticket abaixo. Aguarde, em breve você será atendido.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    if (activeTicket == null) {
                        var subject by remember { mutableStateOf("") }
                        var msg by remember { mutableStateOf("") }
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Assunto do chamado") },
                            modifier = Modifier.fillMaxWidth().testTag("ticket_subject_input"),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = msg,
                            onValueChange = { msg = it },
                            label = { Text("Descreva seu problema") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("ticket_message_input"),
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                onCreateTicket(subject, msg) { newId ->
                                    selectedTicketId = newId
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("open_ticket_button"),
                        ) {
                            Text("Abrir Ticket de Atendimento")
                        }
                    } else {
                        // Search keyword across conversation
                        OutlinedTextField(
                            value = searchKeyword,
                            onValueChange = { searchKeyword = it },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            placeholder = { Text("Buscar palavra-chave no histórico...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Ticket: ${activeTicket.subject} • Status: ${activeTicket.status} • Fila: #${activeTicket.queuePosition}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DramaSky,
                        )
                        Spacer(Modifier.height(6.dp))

                        val filteredMsgs = remember(activeTicketMessages, searchKeyword) {
                            if (searchKeyword.isBlank()) activeTicketMessages
                            else activeTicketMessages.filter { it.text.contains(searchKeyword, ignoreCase = true) }
                        }

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        ) {
                            items(filteredMsgs, key = { it.id }) { m ->
                                val isMe = m.senderRole == "USER"
                                Surface(
                                    color = if (isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(m.senderName, style = MaterialTheme.typography.labelSmall, color = DramaGold)
                                        Text(m.text)
                                    }
                                }
                            }
                        }

                        if (activeTicket.status == "ENCERRADO" && !activeTicket.rated) {
                            var stars by remember { mutableIntStateOf(5) }
                            var comment by remember { mutableStateOf("") }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Atendimento encerrado! Avalie o suporte:", fontWeight = FontWeight.Bold)
                                    Row {
                                        (1..5).forEach { s ->
                                            IconButton(onClick = { stars = s }) {
                                                Icon(
                                                    imageVector = Icons.Filled.Star,
                                                    contentDescription = "$s estrelas",
                                                    tint = if (s <= stars) DramaGold else Color.Gray,
                                                )
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = comment,
                                        onValueChange = { comment = it },
                                        label = { Text("Comentário (opcional)") },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Button(
                                        onClick = { onRateTicket(activeTicket.id, stars.toLong(), comment) },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("Enviar Avaliação")
                                    }
                                }
                            }
                        } else if (activeTicket.status != "ENCERRADO") {
                            var humanMsg by remember { mutableStateOf("") }
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                OutlinedTextField(
                                    value = humanMsg,
                                    onValueChange = { humanMsg = it },
                                    placeholder = { Text("Mensagem para o atendente...") },
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    enabled = humanMsg.isNotBlank(),
                                    onClick = {
                                        val txt = humanMsg
                                        humanMsg = ""
                                        onSendTicketMessage(activeTicket, txt)
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = { selectedTicketId = "" },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            ) {
                                Text("Abrir Novo Ticket")
                            }
                        }
                    }
                }
            }
        }
    }
}

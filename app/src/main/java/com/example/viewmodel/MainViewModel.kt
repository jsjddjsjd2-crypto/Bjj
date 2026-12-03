package com.example.viewmodel

import android.graphics.Bitmap
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiChatBubble
import com.example.data.AiLogicService
import com.example.data.AppConfig
import com.example.data.AppNotification
import com.example.data.DramaPixCatalogDefaults
import com.example.data.DramaPixRepository
import com.example.data.GameConfig
import com.example.data.Raffle
import com.example.data.RaffleEntry
import com.example.data.ReceiptValidationResult
import com.example.data.RouletteSegment
import com.example.data.StoreOrder
import com.example.data.SupportMessage
import com.example.data.SupportTicket
import com.example.data.ToastRewardEvent
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VideoItem
import com.example.data.WalletTransaction
import com.example.data.WithdrawalRequest
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val VM_TAG = "MainViewModel"
private const val STOP_TIMEOUT_MS = 5000L

class MainViewModel(
    private val repository: DramaPixRepository,
    private val aiService: AiLogicService,
    val currentUserId: String,
    val isAdmin: Boolean,
    private val initialDisplayName: String,
    private val initialEmail: String,
    private val initialPhotoUrl: String,
    private val networkFingerprint: String,
    private val deviceInstallId: String,
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(VM_TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Erro ao carregar $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading,
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("perfil")

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeTransactions(currentUserId).toUiState("transações")

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeWithdrawals(currentUserId, isAdmin).toUiState("saques")

    val storeOrdersState: StateFlow<UiState<List<StoreOrder>>> =
        repository.observeStoreOrders(currentUserId, isAdmin).toUiState("pedidos")

    val videosState: StateFlow<UiState<List<VideoItem>>> =
        repository.observeVideos().toUiState("vídeos")

    val gamesState: StateFlow<UiState<List<GameConfig>>> =
        repository.observeGames().toUiState("jogos")

    val rouletteSegmentsState: StateFlow<UiState<List<RouletteSegment>>> =
        repository.observeRouletteSegments().toUiState("roleta")

    val rafflesState: StateFlow<UiState<List<Raffle>>> =
        repository.observeRaffles().toUiState("sorteios")

    val ticketsState: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeTickets(currentUserId, isAdmin).toUiState("tickets")

    val appConfigState: StateFlow<UiState<AppConfig>> =
        repository.observeAppConfig().toUiState("configurações")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId).toUiState("notificações")

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        if (isAdmin) {
            repository.observeAllUsersAdmin().toUiState("usuários")
        } else {
            MutableStateFlow<UiState<List<UserProfile>>>(UiState.Success(emptyList())).asStateFlow()
        }

    private val _toastEvent = MutableStateFlow<ToastRewardEvent?>(null)
    val toastEvent: StateFlow<ToastRewardEvent?> = _toastEvent.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _aiMessages = MutableStateFlow(
        listOf(
            AiChatBubble(
                id = "welcome_ai",
                fromUser = false,
                text = "Olá! Sou a Assistente Virtual 24h do Drama Pix. Pergunte qualquer coisa sobre pontos, saques PIX, jogos, filmes ou compras na Loja!",
            )
        )
    )
    val aiMessages: StateFlow<List<AiChatBubble>> = _aiMessages.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _receiptAnalysisState = MutableStateFlow<UiState<ReceiptValidationResult>?>(null)
    val receiptAnalysisState: StateFlow<UiState<ReceiptValidationResult>?> = _receiptAnalysisState.asStateFlow()

    private val _activeTicketMessages = MutableStateFlow<List<SupportMessage>>(emptyList())
    val activeTicketMessages: StateFlow<List<SupportMessage>> = _activeTicketMessages.asStateFlow()

    private val _activeRaffleEntries = MutableStateFlow<List<RaffleEntry>>(emptyList())
    val activeRaffleEntries: StateFlow<List<RaffleEntry>> = _activeRaffleEntries.asStateFlow()

    // Cached applied visual config so un-updated users keep previous theme until clicking "Baixar Nova Atualização"
    private val _appliedVisualConfig = MutableStateFlow(DramaPixCatalogDefaults.defaultAppConfig)
    val appliedVisualConfig: StateFlow<AppConfig> = _appliedVisualConfig.asStateFlow()

    private val claimedOrderIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            repository.ensureUserInitialized(
                displayName = initialDisplayName,
                email = initialEmail,
                photoUrl = initialPhotoUrl,
                networkFingerprint = networkFingerprint,
                deviceInstallId = deviceInstallId,
            )
            if (isAdmin) {
                repository.seedAdminDefaultsIfEmpty()
            }
        }

        // Auto-deliver approved StoreOrders in < 1 second
        viewModelScope.launch {
            storeOrdersState.collect { ordersUi ->
                val profile = (profileState.value as? UiState.Success)?.data ?: return@collect
                val orders = (ordersUi as? UiState.Success)?.data ?: return@collect
                orders.filter { it.status == "APROVADO" && !it.delivered && it.id !in claimedOrderIds }
                    .forEach { order ->
                        claimedOrderIds.add(order.id)
                        val res = repository.claimApprovedOrderIfNeeded(profile, order)
                        if (res.isSuccess) {
                            showToast("Compra Liberada!", 0L, 0L)
                            _statusMessage.value = "+${order.roundsCount} rodadas de ${order.gameName} adicionadas!"
                        } else {
                            claimedOrderIds.remove(order.id)
                        }
                    }
            }
        }

        // Keep appliedVisualConfig synced ONLY when user's appliedConfigVersion >= config.publishedVersion
        viewModelScope.launch {
            appConfigState.collect { cfgUi ->
                val cfg = (cfgUi as? UiState.Success)?.data ?: return@collect
                val profile = (profileState.value as? UiState.Success)?.data
                val userVer = profile?.appliedConfigVersion ?: 1L
                if (userVer >= cfg.publishedVersion || isAdmin) {
                    _appliedVisualConfig.value = cfg
                }
            }
        }
        viewModelScope.launch {
            profileState.collect { profUi ->
                val prof = (profUi as? UiState.Success)?.data ?: return@collect
                val cfg = (appConfigState.value as? UiState.Success)?.data ?: return@collect
                if (prof.appliedConfigVersion >= cfg.publishedVersion || isAdmin) {
                    _appliedVisualConfig.value = cfg
                }
            }
        }
    }

    fun clearToast() {
        _toastEvent.value = null
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showToast(title: String, points: Long, cents: Long) {
        _toastEvent.value = ToastRewardEvent(
            id = System.currentTimeMillis(),
            title = title,
            pointsAdded = points,
            centsAdded = cents,
        )
    }

    fun setOnline(online: Boolean) {
        viewModelScope.launch {
            repository.setOnlineStatus(online)
        }
    }

    fun validateVideoReward(video: VideoItem, isAd: Boolean, customPoints: Long? = null) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = repository.validateVideoReward(profile, video, isAd, customPoints)
            res.onSuccess { pts ->
                playSoundTone(ToneGenerator.TONE_PROP_ACK, 160)
                showToast(
                    title = if (isAd) "Anúncio validado!" else "Vídeo validado!",
                    points = pts,
                    cents = 0L,
                )
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Erro ao validar recompensa."
            }
        }
    }

    fun convertPoints(points: Long) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.convertPointsToReais(profile, points)
                .onSuccess { cents ->
                    playSoundTone(ToneGenerator.TONE_PROP_BEEP2, 180)
                    showToast("Pontos convertidos em PIX!", 0L, cents)
                }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun requestWithdrawal(pixKey: String, pixKeyType: String, amountCents: Long, minWithdrawReais: Double) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.requestPixWithdrawal(profile, pixKey, pixKeyType, amountCents, minWithdrawReais)
                .onSuccess {
                    _statusMessage.value = "Saque solicitado! Status: Pendente • Cairá em até 7 dias úteis."
                }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun playRoulette(segment: RouletteSegment, useFreeDaily: Boolean) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.playRouletteSpin(profile, segment, useFreeDaily)
                .onSuccess {
                    val pts = if (segment.rewardType == "POINTS") segment.rewardValue.toLong() else 0L
                    val cts = if (segment.rewardType == "REAIS") segment.rewardValue.toLong() else 0L
                    if (pts > 0L || cts > 0L) {
                        playSoundTone(ToneGenerator.TONE_PROP_BEEP2, 220)
                        showToast("Roleta: ${segment.label}", pts, cts)
                    } else if (segment.rewardType == "RETRY") {
                        _statusMessage.value = segment.label
                    } else {
                        _statusMessage.value = "Não foi desta vez! Tente novamente na próxima rodada."
                    }
                }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun playTreasure(wonCents: Long, useFreeDaily: Boolean, payWithPoints: Boolean) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.playTreasureHunt(profile, wonCents, useFreeDaily, payWithPoints)
                .onSuccess {
                    if (wonCents > 0L) {
                        playSoundTone(ToneGenerator.TONE_PROP_BEEP2, 250)
                        showToast("Tesouro Encontrado!", 0L, wonCents)
                    }
                }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun playAviator(
        betCents: Long,
        useWalletBalance: Boolean,
        useFreeDaily: Boolean,
        wonCents: Long,
        cashedOutMultiplier: Double?,
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.playAviatorRound(profile, betCents, useWalletBalance, useFreeDaily, wonCents, cashedOutMultiplier)
                .onSuccess {
                    if (wonCents > 0L) {
                        playSoundTone(ToneGenerator.TONE_PROP_BEEP2, 200)
                        showToast("Aviator ${"%.2fx".format(cashedOutMultiplier ?: 1.0)}!", 0L, wonCents)
                    }
                }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun playArcade(game: GameConfig, wonCents: Long, useFreeDaily: Boolean) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.playArcadeGame(profile, game, wonCents, useFreeDaily)
                .onSuccess {
                    if (wonCents > 0L) {
                        playSoundTone(ToneGenerator.TONE_PROP_BEEP2, 180)
                        showToast("${game.name}!", 0L, wonCents)
                    } else {
                        _statusMessage.value = "Rodada concluída em ${game.name}. Tente novamente!"
                    }
                }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun createStoreOrder(
        gameId: String,
        gameName: String,
        roundsCount: Long,
        priceCents: Long,
        pixKey: String,
        receiptSummary: String,
        aiVerified: Boolean,
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.createStoreOrder(profile, gameId, gameName, roundsCount, priceCents, pixKey, receiptSummary, aiVerified)
                .onSuccess {
                    _statusMessage.value = "Pedido enviado! Assim que o administrador aprovar, as rodadas chegam em 1 segundo."
                }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun analyzePixReceiptImage(bitmap: Bitmap, expectedAmountBrl: Double, pixKey: String) {
        viewModelScope.launch {
            _receiptAnalysisState.value = UiState.Loading
            try {
                val result = aiService.verifyPixReceipt(bitmap, expectedAmountBrl, pixKey)
                _receiptAnalysisState.value = UiState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Receipt AI analysis failed", e)
                _receiptAnalysisState.value = UiState.Error(e.localizedMessage ?: "Falha ao validar comprovante com IA.")
            }
        }
    }

    fun clearReceiptAnalysis() {
        _receiptAnalysisState.value = null
    }

    fun sendAiMessage(userText: String) {
        val clean = userText.trim()
        if (clean.isEmpty() || _aiLoading.value) return
        val profile = (profileState.value as? UiState.Success)?.data
        val config = (appConfigState.value as? UiState.Success)?.data ?: DramaPixCatalogDefaults.defaultAppConfig

        val userBubble = AiChatBubble(id = "u_${UUID.randomUUID()}", fromUser = true, text = clean)
        val botBubbleId = "a_${UUID.randomUUID()}"
        val historySnapshot = _aiMessages.value
        _aiMessages.value = historySnapshot + userBubble + AiChatBubble(
            id = botBubbleId,
            fromUser = false,
            text = "",
            isStreaming = true,
        )
        _aiLoading.value = true
        _aiError.value = null

        viewModelScope.launch {
            try {
                val reaisText = "R$ %.2f".format((profile?.walletBalanceCents ?: 0L) / 100.0)
                aiService.streamAssistantReply(
                    history = historySnapshot,
                    userMessage = clean,
                    userPoints = profile?.points ?: 0L,
                    walletReaisFormatted = reaisText,
                    pixKey = config.pixReceiverKey,
                ).collect { accumulated ->
                    _aiMessages.value = _aiMessages.value.map {
                        if (it.id == botBubbleId) it.copy(text = accumulated, isStreaming = true) else it
                    }
                }
                _aiMessages.value = _aiMessages.value.map {
                    if (it.id == botBubbleId) it.copy(isStreaming = false) else it
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI Assistant chat error", e)
                _aiMessages.value = _aiMessages.value.filterNot { it.id == botBubbleId }
                _aiError.value = e.localizedMessage ?: "Erro ao conectar com a Assistente Virtual."
            } finally {
                _aiLoading.value = false
            }
        }
    }

    fun redeemInvite(code: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.redeemInviteCode(profile, code, networkFingerprint, deviceInstallId)
                .onSuccess { msg ->
                    showToast("Convite Resgatado!", 0L, 0L)
                    _statusMessage.value = msg
                }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun redeemQr(code: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val cfg = (appConfigState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.redeemQrCode(profile, code, cfg)
                .onSuccess { msg -> _statusMessage.value = msg }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun applyPublishedUpdate(version: Long) {
        viewModelScope.launch {
            repository.applyConfigUpdate(version)
                .onSuccess {
                    val cfg = (appConfigState.value as? UiState.Success)?.data
                    if (cfg != null) _appliedVisualConfig.value = cfg
                    _statusMessage.value = "Atualização aplicada com sucesso!"
                }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun updateSecurityAndLang(twoFa: Boolean, bio: Boolean, lang: String) {
        viewModelScope.launch {
            repository.updateSecurityAndLanguage(twoFa, bio, lang)
                .onSuccess { _statusMessage.value = "Configurações de segurança e idioma salvas." }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun observeRaffleEntries(raffleId: String) {
        viewModelScope.launch {
            repository.observeRaffleEntries(raffleId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(VM_TAG, "Raffle entries error", error)
                }
                .collect { _activeRaffleEntries.value = it }
        }
    }

    fun joinRaffle(raffleId: String, name: String) {
        viewModelScope.launch {
            repository.joinRaffle(raffleId, name)
                .onSuccess { _statusMessage.value = "Inscrição confirmada no sorteio ao vivo!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun openTicketMessages(ticket: SupportTicket) {
        viewModelScope.launch {
            repository.observeTicketMessages(ticket.id, ticket.userId, isAdmin)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(VM_TAG, "Ticket messages error", error)
                }
                .collect { _activeTicketMessages.value = it }
        }
    }

    fun createTicket(subject: String, msg: String, onCreated: (String) -> Unit) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.createSupportTicket(profile, subject, msg)
                .onSuccess { id ->
                    _statusMessage.value = "Ticket aberto! Aguarde, em breve você será atendido."
                    onCreated(id)
                }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun sendTicketMsg(ticket: SupportTicket, text: String, asAdmin: Boolean) {
        val profile = (profileState.value as? UiState.Success)?.data
        val senderName = if (asAdmin) "Suporte Drama Pix" else (profile?.displayName ?: "Usuário")
        viewModelScope.launch {
            repository.sendTicketMessage(ticket, senderName, text, asAdmin)
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun rateTicket(ticketId: String, stars: Long, comment: String) {
        viewModelScope.launch {
            repository.rateTicket(ticketId, stars, comment)
                .onSuccess { _statusMessage.value = "Obrigado pela sua avaliação!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    // --- ADMIN ACTIONS ---
    fun adminCloseTicket(ticketId: String) {
        viewModelScope.launch {
            repository.adminCloseTicket(ticketId)
                .onSuccess { _statusMessage.value = "Atendimento encerrado. Cliente convidado a avaliar." }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun adminUpdateWithdrawal(withdrawal: WithdrawalRequest, status: String, note: String) {
        viewModelScope.launch {
            repository.adminUpdateWithdrawalStatus(withdrawal, status, note)
                .onSuccess { _statusMessage.value = "Saque atualizado para $status." }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun adminUpdateOrder(order: StoreOrder, status: String) {
        viewModelScope.launch {
            repository.adminUpdateOrderStatus(order, status)
                .onSuccess { _statusMessage.value = "Pedido atualizado para $status." }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun adminSetUserAccess(targetUid: String, blocked: Boolean, deleted: Boolean) {
        viewModelScope.launch {
            repository.adminSetUserBlockedOrDeleted(targetUid, blocked, deleted)
                .onSuccess { _statusMessage.value = "Status da conta atualizado." }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun adminGrantRoundsAll(roulette: Long, aviator: Long, treasure: Long, arcade: Long) {
        val users = (adminUsersState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.adminGrantRoundsToAllUsers(users, roulette, aviator, treasure, arcade)
                .onSuccess { _statusMessage.value = "Rodadas grátis enviadas para ${users.size} usuários!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun adminSaveVideo(video: VideoItem) {
        viewModelScope.launch {
            repository.adminSaveVideo(video)
                .onSuccess { _statusMessage.value = "Vídeo salvo no catálogo!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun adminSaveGame(game: GameConfig) {
        viewModelScope.launch {
            repository.adminSaveGame(game)
                .onSuccess { _statusMessage.value = "Jogo ${game.name} atualizado!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun adminSaveSegment(segment: RouletteSegment) {
        viewModelScope.launch {
            repository.adminSaveRouletteSegment(segment)
                .onSuccess { _statusMessage.value = "Prêmio da roleta atualizado!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun adminSaveConfig(config: AppConfig, publishNewUpdate: Boolean) {
        viewModelScope.launch {
            repository.adminSaveAppConfig(config, publishNewUpdate)
                .onSuccess {
                    if (publishNewUpdate) {
                        _statusMessage.value = "Nova atualização v${config.publishedVersion + 1} publicada para todos os usuários!"
                    } else {
                        _statusMessage.value = "Configurações salvas."
                    }
                }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun adminSaveRaffle(raffle: Raffle) {
        viewModelScope.launch {
            repository.adminSaveRaffle(raffle)
                .onSuccess { _statusMessage.value = "Sorteio salvo!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun adminSendNotification(targetUid: String, title: String, body: String, category: String) {
        viewModelScope.launch {
            repository.adminSendNotification(targetUid, title, body, category)
                .onSuccess { _statusMessage.value = "Notificação enviada!" }
                .onFailure { _statusMessage.value = it.message }
        }
    }

    fun playRouletteTick() {
        playSoundTone(ToneGenerator.TONE_PROP_BEEP, 38)
    }

    private fun playSoundTone(toneType: Int, durationMs: Int) {
        viewModelScope.launch(Dispatchers.Default) {
            withContext(Dispatchers.IO) {
                try {
                    val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 55)
                    tg.startTone(toneType, durationMs)
                    kotlinx.coroutines.delay(durationMs.toLong() + 40L)
                    tg.release()
                } catch (_: Exception) {
                }
            }
        }
    }
}

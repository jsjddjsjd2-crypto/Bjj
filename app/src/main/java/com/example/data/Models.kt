package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val points: Long = 0L,
    val walletBalanceCents: Long = 0L,
    val videosWatchedToday: Long = 0L,
    val lastWatchDate: String = "",
    val rouletteSpins: Long = 1L,
    val aviatorRounds: Long = 1L,
    val treasureRounds: Long = 1L,
    val arcadeRounds: Long = 1L,
    val lastFreeSpinEpochMs: Long = 0L,
    val lastFreeAviatorEpochMs: Long = 0L,
    val lastFreeTreasureEpochMs: Long = 0L,
    val lastFreeArcadeEpochMs: Long = 0L,
    val inviteCode: String = "",
    val invitedByCode: String = "",
    val networkFingerprint: String = "",
    val deviceInstallId: String = "",
    val blocked: Boolean = false,
    val deleted: Boolean = false,
    val online: Boolean = true,
    val appliedConfigVersion: Long = 1L,
    val twoFactorEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val languageCode: String = "pt",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "",
    val title: String = "",
    val pointsDelta: Long = 0L,
    val amountCentsDelta: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InviteCode(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val code: String = "",
    val networkFingerprint: String = "",
    val deviceInstallId: String = "",
    val usesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val pixKey: String = "",
    val pixKeyType: String = "CPF",
    val amountCents: Long = 10L,
    val status: String = "PENDENTE",
    val adminNote: String = "",
    val estimatedDays: Long = 7L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StoreOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val gameId: String = "",
    val gameName: String = "",
    val packageTitle: String = "",
    val roundsCount: Long = 2L,
    val priceCents: Long = 200L,
    val pixKey: String = "83 921486887",
    val receiptSummary: String = "",
    val aiVerified: Boolean = false,
    val status: String = "AGUARDANDO_PAGAMENTO",
    val delivered: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VideoItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "Doramas",
    val platform: String = "Streaming",
    val videoUrl: String = "",
    val thumbnailUrl: String = "",
    val durationSeconds: Long = 90L,
    val episodeNumber: Long = 1L,
    val active: Boolean = true,
    val featured: Boolean = false,
    val rewardMinPoints: Long = 1L,
    val rewardMaxPoints: Long = 20L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GameConfig(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "Arcade",
    val description: String = "",
    val freeRoundsPerDay: Long = 1L,
    val roundPriceCents: Long = 200L,
    val roundsPerPackage: Long = 2L,
    val maxWinReais: Double = 10.0,
    val winRatePercent: Long = 35L,
    val maxMultiplier: Double = 25.0,
    val minBetCents: Long = 50L,
    val maxBetCents: Long = 10000L,
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RouletteSegment(
    @DocumentId val id: String = "",
    val label: String = "",
    val rewardType: String = "POINTS",
    val rewardValue: Double = 10.0,
    val weight: Long = 10L,
    val colorHex: String = "#F5C542",
    val sortOrder: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Raffle(
    @DocumentId val id: String = "",
    val title: String = "",
    val prizeDescription: String = "",
    val prizeType: String = "REAIS",
    val prizeValue: Double = 50.0,
    val drawDateLabel: String = "",
    val active: Boolean = true,
    val liveNow: Boolean = false,
    val winnerName: String = "",
    val winnerUserId: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RaffleEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val participantName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val subject: String = "",
    val status: String = "ABERTO",
    val queuePosition: Long = 1L,
    val rating: Long = 0L,
    val ratingComment: String = "",
    val rated: Boolean = false,
    val lastMessagePreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportMessage(
    @DocumentId val id: String = "",
    val ticketId: String = "",
    val userId: String = "",
    val senderId: String = "",
    val senderRole: String = "USER",
    val senderName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val publishedVersion: Long = 1L,
    val draftPrimaryColorHex: String = "#F5C542",
    val publishedPrimaryColorHex: String = "#F5C542",
    val draftAccentColorHex: String = "#38BDF8",
    val publishedAccentColorHex: String = "#38BDF8",
    val draftBallStyle: String = "DOURADO_CLASSICO",
    val publishedBallStyle: String = "DOURADO_CLASSICO",
    val draftSeasonalTheme: String = "FIM_DE_ANO_2027",
    val publishedSeasonalTheme: String = "FIM_DE_ANO_2027",
    val updateTitle: String = "Drama Pix 2027",
    val updateNotes: String = "Novo visual festivo e mais jogos liberados!",
    val maintenanceEnabled: Boolean = false,
    val maintenanceMessage: String = "Estamos realizando melhorias no servidor.",
    val maintenanceReturnTime: String = "Em 15 minutos",
    val supportOnline: Boolean = true,
    val supportHoursLabel: String = "Seg a Dom • 08h às 22h",
    val pixReceiverKey: String = "83 921486887",
    val pixReceiverName: String = "Drama Pix Oficial",
    val minWithdrawReais: Double = 0.10,
    val dailyRouletteLimit: Long = 1L,
    val qrScanActive: Boolean = true,
    val qrScanRewardType: String = "POINTS",
    val qrScanRewardAmount: Double = 50.0,
    val qrScanCode: String = "DRAMAPIX2027",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val targetUserId: String = "ALL",
    val title: String = "",
    val body: String = "",
    val category: String = "SISTEMA",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class ToastRewardEvent(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val pointsAdded: Long = 0L,
    val centsAdded: Long = 0L,
)

data class AiChatBubble(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
)

data class ReceiptValidationResult(
    val isValidReceipt: Boolean,
    val amountBrl: Double,
    val dateText: String,
    val receiverFound: Boolean,
    val summary: String,
)

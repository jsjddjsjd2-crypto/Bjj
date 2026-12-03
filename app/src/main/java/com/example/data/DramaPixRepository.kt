package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToLong

class DramaPixRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Usuário precisa estar autenticado com Google.")

    private fun <T> Flow<T>.unwrapFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val ex = fsErr ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .unwrapFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.online }
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, "users")
        )
    }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    fun observeWithdrawals(userId: String, isAdmin: Boolean): Flow<List<WithdrawalRequest>> = flow {
        val query = if (isAdmin) {
            db.collection("withdrawals")
        } else {
            db.collection("withdrawals").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapFirestoreErrors(userId, OperationType.LIST, "withdrawals")
        )
    }

    fun observeStoreOrders(userId: String, isAdmin: Boolean): Flow<List<StoreOrder>> = flow {
        val query = if (isAdmin) {
            db.collection("store_orders")
        } else {
            db.collection("store_orders").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(StoreOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapFirestoreErrors(userId, OperationType.LIST, "store_orders")
        )
    }

    fun observeVideos(): Flow<List<VideoItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("videos")
                .snapshots()
                .map { snap ->
                    val remote = snap.toObjects(VideoItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (remote.isEmpty()) DramaPixCatalogDefaults.defaultVideos
                    else (remote + DramaPixCatalogDefaults.defaultVideos.filter { def -> remote.none { it.id == def.id } })
                        .sortedByDescending { it.featured }
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, "videos")
        )
    }

    fun observeGames(): Flow<List<GameConfig>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("games")
                .snapshots()
                .map { snap ->
                    val remote = snap.toObjects(GameConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (remote.isEmpty()) DramaPixCatalogDefaults.defaultGames
                    else (remote + DramaPixCatalogDefaults.defaultGames.filter { def -> remote.none { it.id == def.id } })
                        .sortedBy { it.sortOrder }
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, "games")
        )
    }

    fun observeRouletteSegments(): Flow<List<RouletteSegment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("roulette_segments")
                .snapshots()
                .map { snap ->
                    val remote = snap.toObjects(RouletteSegment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (remote.isEmpty()) DramaPixCatalogDefaults.defaultRouletteSegments
                    else remote.sortedBy { it.sortOrder }
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, "roulette_segments")
        )
    }

    fun observeRaffles(): Flow<List<Raffle>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("raffles")
                .snapshots()
                .map { snap ->
                    val remote = snap.toObjects(Raffle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (remote.isEmpty()) listOf(DramaPixCatalogDefaults.defaultRaffle) else remote
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, "raffles")
        )
    }

    fun observeRaffleEntries(raffleId: String): Flow<List<RaffleEntry>> = flow {
        val uid = requireUserId()
        val path = "raffles/$raffleId/entries"
        emitAll(
            db.collection("raffles").document(raffleId).collection("entries")
                .snapshots()
                .map { snap ->
                    snap.toObjects(RaffleEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeTickets(userId: String, isAdmin: Boolean): Flow<List<SupportTicket>> = flow {
        val query = if (isAdmin) {
            db.collection("support_tickets")
        } else {
            db.collection("support_tickets").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .unwrapFirestoreErrors(userId, OperationType.LIST, "support_tickets")
        )
    }

    fun observeTicketMessages(ticketId: String, ticketOwnerId: String, isAdmin: Boolean): Flow<List<SupportMessage>> = flow {
        val uid = requireUserId()
        val path = "support_tickets/$ticketId/messages"
        val base = db.collection("support_tickets").document(ticketId).collection("messages")
        val query = if (isAdmin) base else base.whereEqualTo("userId", ticketOwnerId)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SupportMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .unwrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAppConfig(): Flow<AppConfig> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("app_config").document("global")
                .snapshots()
                .map { snap ->
                    snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: DramaPixCatalogDefaults.defaultAppConfig
                }
                .unwrapFirestoreErrors(uid, OperationType.GET, "app_config/global")
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        emitAll(
            db.collection("notifications")
                .whereIn("targetUserId", listOf(userId, "ALL"))
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .unwrapFirestoreErrors(userId, OperationType.LIST, "notifications")
        )
    }

    suspend fun ensureUserInitialized(
        displayName: String,
        email: String,
        photoUrl: String,
        networkFingerprint: String,
        deviceInstallId: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Não autenticado"))
        val userRef = db.collection("users").document(uid)
        return try {
            val snap = userRef.get().await()
            val safeName = displayName.ifBlank { "Usuário Drama Pix" }.take(80)
            val inviteCode = "DP${uid.take(6).uppercase(Locale.US)}"
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.take(120),
                    "photoUrl" to photoUrl.take(500),
                    "points" to 0L,
                    "walletBalanceCents" to 0L,
                    "videosWatchedToday" to 0L,
                    "lastWatchDate" to todayDateString(),
                    "rouletteSpins" to 1L,
                    "aviatorRounds" to 1L,
                    "treasureRounds" to 1L,
                    "arcadeRounds" to 1L,
                    "lastFreeSpinEpochMs" to 0L,
                    "lastFreeAviatorEpochMs" to 0L,
                    "lastFreeTreasureEpochMs" to 0L,
                    "lastFreeArcadeEpochMs" to 0L,
                    "inviteCode" to inviteCode,
                    "invitedByCode" to "",
                    "networkFingerprint" to networkFingerprint,
                    "deviceInstallId" to deviceInstallId,
                    "blocked" to false,
                    "deleted" to false,
                    "online" to true,
                    "appliedConfigVersion" to 1L,
                    "twoFactorEnabled" to false,
                    "biometricEnabled" to false,
                    "languageCode" to "pt",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                userRef.set(payload).await()
                val codeRef = db.collection("invite_codes").document(inviteCode)
                if (!codeRef.get().await().exists()) {
                    codeRef.set(
                        mapOf(
                            "ownerId" to uid,
                            "code" to inviteCode,
                            "networkFingerprint" to networkFingerprint,
                            "deviceInstallId" to deviceInstallId,
                            "usesCount" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            } else {
                val blocked = snap.getBoolean("blocked") == true
                val deleted = snap.getBoolean("deleted") == true
                if (!blocked && !deleted) {
                    userRef.update(
                        mapOf(
                            "online" to true,
                            "networkFingerprint" to networkFingerprint,
                            "deviceInstallId" to deviceInstallId,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun setOnlineStatus(online: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val userRef = db.collection("users").document(uid)
        return try {
            val snap = userRef.get().await()
            if (snap.exists() && snap.getBoolean("blocked") != true && snap.getBoolean("deleted") != true) {
                userRef.update(
                    mapOf(
                        "online" to online,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun seedAdminDefaultsIfEmpty(): Result<Unit> {
        return try {
            if (!auth.currentUser.isVerifiedAdmin()) return Result.success(Unit)
            val cfgRef = db.collection("app_config").document("global")
            if (!cfgRef.get().await().exists()) {
                val d = DramaPixCatalogDefaults.defaultAppConfig
                cfgRef.set(
                    mapOf(
                        "publishedVersion" to d.publishedVersion,
                        "draftPrimaryColorHex" to d.draftPrimaryColorHex,
                        "publishedPrimaryColorHex" to d.publishedPrimaryColorHex,
                        "draftAccentColorHex" to d.draftAccentColorHex,
                        "publishedAccentColorHex" to d.publishedAccentColorHex,
                        "draftBallStyle" to d.draftBallStyle,
                        "publishedBallStyle" to d.publishedBallStyle,
                        "draftSeasonalTheme" to d.draftSeasonalTheme,
                        "publishedSeasonalTheme" to d.publishedSeasonalTheme,
                        "updateTitle" to d.updateTitle,
                        "updateNotes" to d.updateNotes,
                        "maintenanceEnabled" to d.maintenanceEnabled,
                        "maintenanceMessage" to d.maintenanceMessage,
                        "maintenanceReturnTime" to d.maintenanceReturnTime,
                        "supportOnline" to d.supportOnline,
                        "supportHoursLabel" to d.supportHoursLabel,
                        "pixReceiverKey" to d.pixReceiverKey,
                        "pixReceiverName" to d.pixReceiverName,
                        "minWithdrawReais" to d.minWithdrawReais,
                        "dailyRouletteLimit" to d.dailyRouletteLimit,
                        "qrScanActive" to d.qrScanActive,
                        "qrScanRewardType" to d.qrScanRewardType,
                        "qrScanRewardAmount" to d.qrScanRewardAmount,
                        "qrScanCode" to d.qrScanCode,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            val segSnap = db.collection("roulette_segments").limit(1).get().await()
            if (segSnap.isEmpty) {
                DramaPixCatalogDefaults.defaultRouletteSegments.forEach { seg ->
                    db.collection("roulette_segments").document(seg.id).set(
                        mapOf(
                            "label" to seg.label,
                            "rewardType" to seg.rewardType,
                            "rewardValue" to seg.rewardValue,
                            "weight" to seg.weight,
                            "colorHex" to seg.colorHex,
                            "sortOrder" to seg.sortOrder,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            val gamesSnap = db.collection("games").limit(1).get().await()
            if (gamesSnap.isEmpty) {
                DramaPixCatalogDefaults.defaultGames.take(12).forEach { game ->
                    db.collection("games").document(game.id).set(gameToMap(game)).await()
                }
            }
            val raffleRef = db.collection("raffles").document(DramaPixCatalogDefaults.defaultRaffle.id)
            if (!raffleRef.get().await().exists()) {
                val r = DramaPixCatalogDefaults.defaultRaffle
                raffleRef.set(
                    mapOf(
                        "title" to r.title,
                        "prizeDescription" to r.prizeDescription,
                        "prizeType" to r.prizeType,
                        "prizeValue" to r.prizeValue,
                        "drawDateLabel" to r.drawDateLabel,
                        "active" to r.active,
                        "liveNow" to r.liveNow,
                        "winnerName" to "",
                        "winnerUserId" to "",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed_admin")
            Result.failure(e)
        }
    }

    suspend fun validateVideoReward(
        profile: UserProfile,
        video: VideoItem,
        isAd: Boolean,
        customPoints: Long? = null,
    ): Result<Long> {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        return try {
            val today = todayDateString()
            val watchedToday = if (profile.lastWatchDate == today) profile.videosWatchedToday else 0L
            val minP = video.rewardMinPoints.coerceIn(1L, 20L)
            val maxP = video.rewardMaxPoints.coerceIn(minP, 20L)
            val basePoints = customPoints?.coerceIn(1L, 20L)
                ?: ((minP + maxP) / 2L).coerceIn(1L, 20L)

            // Reward decay after 10th video watched in the same day
            val finalPoints = if (watchedToday >= 10L) {
                val penalty = (watchedToday - 9L) * 2L
                max(1L, basePoints - penalty)
            } else {
                basePoints
            }

            userRef.update(
                mapOf(
                    "points" to (profile.points + finalPoints),
                    "videosWatchedToday" to (watchedToday + 1L),
                    "lastWatchDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            recordTransaction(
                uid = uid,
                type = if (isAd) "AD_REWARD" else "VIDEO_REWARD",
                title = "${if (isAd) "Anúncio" else "Vídeo"}: ${video.title.take(60)}",
                pointsDelta = finalPoints,
                amountCentsDelta = 0L,
            )
            Result.success(finalPoints)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun convertPointsToReais(profile: UserProfile, pointsToConvert: Long): Result<Long> {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        return try {
            require(pointsToConvert >= 100L) { "Mínimo de 100 pontos para converter (100 pts = R$ 0,01)." }
            require(profile.points >= pointsToConvert) { "Pontos insuficientes." }
            val centsEarned = pointsToConvert / 100L
            val pointsUsed = centsEarned * 100L
            userRef.update(
                mapOf(
                    "points" to (profile.points - pointsUsed),
                    "walletBalanceCents" to (profile.walletBalanceCents + centsEarned),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            recordTransaction(
                uid = uid,
                type = "POINTS_CONVERT",
                title = "Conversão de $pointsUsed pts em saldo PIX",
                pointsDelta = -pointsUsed,
                amountCentsDelta = centsEarned,
            )
            Result.success(centsEarned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun requestPixWithdrawal(
        profile: UserProfile,
        pixKey: String,
        pixKeyType: String,
        amountCents: Long,
        minWithdrawReais: Double,
    ): Result<Unit> {
        val uid = requireUserId()
        val minCents = (minWithdrawReais * 100.0).roundToLong().coerceAtLeast(10L)
        return try {
            require(pixKey.trim().length >= 3) { "Informe uma chave PIX válida." }
            require(amountCents >= minCents) { "Valor mínimo para saque: R$ %.2f".format(minCents / 100.0) }
            require(profile.walletBalanceCents >= amountCents) { "Saldo em carteira insuficiente." }

            val withdrawalId = "wd_${UUID.randomUUID().toString().take(12)}"
            db.collection("users").document(uid).update(
                mapOf(
                    "walletBalanceCents" to (profile.walletBalanceCents - amountCents),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            db.collection("withdrawals").document(withdrawalId).set(
                mapOf(
                    "userId" to uid,
                    "userName" to profile.displayName.ifBlank { "Usuário" },
                    "pixKey" to pixKey.trim().take(140),
                    "pixKeyType" to pixKeyType,
                    "amountCents" to amountCents,
                    "status" to "PENDENTE",
                    "adminNote" to "Aguardando análise • Cairá em até 7 dias úteis",
                    "estimatedDays" to 7L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            recordTransaction(
                uid = uid,
                type = "WITHDRAWAL",
                title = "Saque PIX solicitado (${pixKey.take(24)})",
                pointsDelta = 0L,
                amountCentsDelta = -amountCents,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "withdrawals")
            Result.failure(e)
        }
    }

    suspend fun playRouletteSpin(
        profile: UserProfile,
        segment: RouletteSegment,
        useFreeDaily: Boolean,
    ): Result<Unit> {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        return try {
            val nowMs = System.currentTimeMillis()
            val newSpinsBase = if (useFreeDaily) profile.rouletteSpins else (profile.rouletteSpins - 1L).coerceAtLeast(0L)
            val bonusSpin = if (segment.rewardType == "RETRY") 1L else 0L
            val pointsAdd = if (segment.rewardType == "POINTS") segment.rewardValue.roundToLong() else 0L
            val centsAdd = if (segment.rewardType == "REAIS") segment.rewardValue.roundToLong() else 0L

            val updates = mutableMapOf<String, Any>(
                "rouletteSpins" to (newSpinsBase + bonusSpin),
                "points" to (profile.points + pointsAdd),
                "walletBalanceCents" to (profile.walletBalanceCents + centsAdd),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (useFreeDaily) {
                updates["lastFreeSpinEpochMs"] = nowMs
            }
            userRef.update(updates).await()

            if (pointsAdd > 0L || centsAdd > 0L) {
                recordTransaction(
                    uid = uid,
                    type = "ROULETTE_WIN",
                    title = "Roleta: ${segment.label}",
                    pointsDelta = pointsAdd,
                    amountCentsDelta = centsAdd,
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun playTreasureHunt(
        profile: UserProfile,
        wonReaisCents: Long,
        useFreeDaily: Boolean,
        payWithPoints: Boolean,
    ): Result<Unit> {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        return try {
            val nowMs = System.currentTimeMillis()
            val pointsCost = if (payWithPoints) 100L else 0L
            if (payWithPoints) {
                require(profile.points >= 100L) { "Você precisa de pelo menos 100 pontos." }
            }
            val newRounds = if (!useFreeDaily && !payWithPoints) {
                require(profile.treasureRounds > 0L) { "Sem rodadas disponíveis." }
                profile.treasureRounds - 1L
            } else {
                profile.treasureRounds
            }

            val updates = mutableMapOf<String, Any>(
                "points" to (profile.points - pointsCost),
                "treasureRounds" to newRounds,
                "walletBalanceCents" to (profile.walletBalanceCents + wonReaisCents),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (useFreeDaily) {
                updates["lastFreeTreasureEpochMs"] = nowMs
            }
            userRef.update(updates).await()

            if (pointsCost > 0L || wonReaisCents > 0L) {
                recordTransaction(
                    uid = uid,
                    type = "TREASURE_WIN",
                    title = if (wonReaisCents > 0L) "Tesouro Encontrado!" else "Caça ao Tesouro (Baú vazio)",
                    pointsDelta = -pointsCost,
                    amountCentsDelta = wonReaisCents,
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun playAviatorRound(
        profile: UserProfile,
        betCents: Long,
        useWalletBalance: Boolean,
        useFreeDaily: Boolean,
        wonCents: Long,
        cashedOutMultiplier: Double?,
    ): Result<Unit> {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        return try {
            val nowMs = System.currentTimeMillis()
            var newBalance = profile.walletBalanceCents
            var newRounds = profile.aviatorRounds

            if (useWalletBalance) {
                require(betCents >= 10L && newBalance >= betCents) { "Saldo em carteira insuficiente para apostar." }
                newBalance = newBalance - betCents + wonCents
            } else {
                if (!useFreeDaily) {
                    require(newRounds > 0L) { "Sem rodadas de Aviator disponíveis." }
                    newRounds -= 1L
                }
                newBalance += wonCents
            }

            val updates = mutableMapOf<String, Any>(
                "walletBalanceCents" to newBalance,
                "aviatorRounds" to newRounds,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (useFreeDaily && !useWalletBalance) {
                updates["lastFreeAviatorEpochMs"] = nowMs
            }
            userRef.update(updates).await()

            val netDelta = if (useWalletBalance) (wonCents - betCents) else wonCents
            recordTransaction(
                uid = uid,
                type = "AVIATOR_WIN",
                title = if (cashedOutMultiplier != null) {
                    "Aviator Cash-out ${"%.2fx".format(cashedOutMultiplier)}"
                } else {
                    "Aviator Crashou"
                },
                pointsDelta = 0L,
                amountCentsDelta = netDelta,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun playArcadeGame(
        profile: UserProfile,
        game: GameConfig,
        wonCents: Long,
        useFreeDaily: Boolean,
    ): Result<Unit> {
        val uid = requireUserId()
        val userRef = db.collection("users").document(uid)
        return try {
            val nowMs = System.currentTimeMillis()
            val newRounds = if (useFreeDaily) profile.arcadeRounds else {
                require(profile.arcadeRounds > 0L) { "Compre rodadas para ${game.name} na Loja." }
                profile.arcadeRounds - 1L
            }
            val updates = mutableMapOf<String, Any>(
                "arcadeRounds" to newRounds,
                "walletBalanceCents" to (profile.walletBalanceCents + wonCents),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (useFreeDaily) {
                updates["lastFreeArcadeEpochMs"] = nowMs
            }
            userRef.update(updates).await()
            if (wonCents > 0L) {
                recordTransaction(
                    uid = uid,
                    type = "ARCADE_WIN",
                    title = "${game.name}: Prêmio ganho",
                    pointsDelta = 0L,
                    amountCentsDelta = wonCents,
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun createStoreOrder(
        profile: UserProfile,
        gameId: String,
        gameName: String,
        roundsCount: Long,
        priceCents: Long,
        pixKey: String,
        receiptSummary: String,
        aiVerified: Boolean,
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            val orderId = "ord_${UUID.randomUUID().toString().take(12)}"
            val status = if (receiptSummary.isNotBlank()) "EM_ANALISE" else "AGUARDANDO_PAGAMENTO"
            db.collection("store_orders").document(orderId).set(
                mapOf(
                    "userId" to uid,
                    "userName" to profile.displayName.ifBlank { "Usuário" },
                    "gameId" to gameId,
                    "gameName" to gameName,
                    "packageTitle" to "$roundsCount Rodadas • $gameName",
                    "roundsCount" to roundsCount,
                    "priceCents" to priceCents,
                    "pixKey" to pixKey,
                    "receiptSummary" to receiptSummary.take(500),
                    "aiVerified" to aiVerified,
                    "status" to status,
                    "delivered" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "store_orders")
            Result.failure(e)
        }
    }

    suspend fun claimApprovedOrderIfNeeded(profile: UserProfile, order: StoreOrder): Result<Unit> {
        if (order.status != "APROVADO" || order.delivered || order.id.isBlank()) return Result.success(Unit)
        val uid = requireUserId()
        if (order.userId != uid) return Result.success(Unit)
        return try {
            val orderRef = db.collection("store_orders").document(order.id)
            val userRef = db.collection("users").document(uid)
            val roundField = when (order.gameId) {
                "roleta" -> "rouletteSpins"
                "aviator" -> "aviatorRounds"
                "tesouro" -> "treasureRounds"
                else -> "arcadeRounds"
            }
            val currentRounds = when (roundField) {
                "rouletteSpins" -> profile.rouletteSpins
                "aviatorRounds" -> profile.aviatorRounds
                "treasureRounds" -> profile.treasureRounds
                else -> profile.arcadeRounds
            }
            orderRef.update(
                mapOf(
                    "delivered" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            userRef.update(
                mapOf(
                    roundField to (currentRounds + order.roundsCount),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            recordTransaction(
                uid = uid,
                type = "STORE_CREDIT",
                title = "Compra liberada: ${order.packageTitle}",
                pointsDelta = 0L,
                amountCentsDelta = 0L,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "store_orders/${order.id}")
            Result.failure(e)
        }
    }

    suspend fun redeemInviteCode(
        profile: UserProfile,
        rawCode: String,
        networkFingerprint: String,
        deviceInstallId: String,
    ): Result<String> {
        val uid = requireUserId()
        val code = rawCode.trim().uppercase(Locale.US)
        return try {
            require(code.length >= 4) { "Código de convite inválido." }
            require(profile.invitedByCode.isBlank()) { "Você já resgatou um código de convite anteriormente." }
            require(code != profile.inviteCode) { "Você não pode usar seu próprio código de convite." }

            val codeDoc = db.collection("invite_codes").document(code).get().await()
            require(codeDoc.exists()) { "Código de convite não encontrado." }

            val ownerNet = codeDoc.getString("networkFingerprint").orEmpty()
            val ownerDev = codeDoc.getString("deviceInstallId").orEmpty()
            if (ownerDev == deviceInstallId || (ownerNet.isNotBlank() && ownerNet != "net_fallback" && ownerNet == networkFingerprint)) {
                return Result.failure(
                    IllegalStateException("Bloqueado por proteção antifraude: mesma rede Wi-Fi/IP ou dispositivo detectado.")
                )
            }

            val uses = codeDoc.getLong("usesCount") ?: 0L
            db.collection("invite_codes").document(code).update(
                mapOf(
                    "usesCount" to (uses + 1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            db.collection("users").document(uid).update(
                mapOf(
                    "invitedByCode" to code,
                    "rouletteSpins" to (profile.rouletteSpins + 1L),
                    "aviatorRounds" to (profile.aviatorRounds + 1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            recordTransaction(
                uid = uid,
                type = "INVITE_BONUS",
                title = "Convite $code: +1 Roleta e +1 Aviator",
                pointsDelta = 0L,
                amountCentsDelta = 0L,
            )
            Result.success("Código validado! Você ganhou +1 giro na Roleta e +1 rodada no Aviator.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "invite_codes/$code")
            Result.failure(e)
        }
    }

    suspend fun redeemQrCode(
        profile: UserProfile,
        scannedText: String,
        config: AppConfig,
    ): Result<String> {
        val uid = requireUserId()
        return try {
            require(config.qrScanActive) { "Leitura de QR Code está desativada pelo administrador no momento." }
            val clean = scannedText.trim()
            require(clean.equals(config.qrScanCode, ignoreCase = true)) {
                "QR Code inválido. Código esperado configurado pelo Admin."
            }
            if (config.qrScanRewardType == "REAIS") {
                val cents = (config.qrScanRewardAmount * 100.0).roundToLong().coerceAtLeast(1L)
                db.collection("users").document(uid).update(
                    mapOf(
                        "walletBalanceCents" to (profile.walletBalanceCents + cents),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                recordTransaction(uid, "QR_REWARD", "QR Code resgatado", 0L, cents)
                Result.success("QR Code validado! +R$ %.2f na carteira!".format(cents / 100.0))
            } else {
                val pts = config.qrScanRewardAmount.roundToLong().coerceAtLeast(1L)
                db.collection("users").document(uid).update(
                    mapOf(
                        "points" to (profile.points + pts),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                recordTransaction(uid, "QR_REWARD", "QR Code resgatado", pts, 0L)
                Result.success("QR Code validado! +$pts pontos adicionados!")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun applyConfigUpdate(newVersion: Long): Result<Unit> {
        val uid = requireUserId()
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "appliedConfigVersion" to newVersion,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateSecurityAndLanguage(
        twoFactorEnabled: Boolean,
        biometricEnabled: Boolean,
        languageCode: String,
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "twoFactorEnabled" to twoFactorEnabled,
                    "biometricEnabled" to biometricEnabled,
                    "languageCode" to languageCode,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun joinRaffle(raffleId: String, participantName: String): Result<Unit> {
        val uid = requireUserId()
        return try {
            val clean = participantName.trim()
            require(clean.isNotEmpty()) { "Digite seu nome para participar do sorteio." }
            db.collection("raffles").document(raffleId).collection("entries").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "participantName" to clean.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "raffles/$raffleId/entries/$uid")
            Result.failure(e)
        }
    }

    suspend fun createSupportTicket(
        profile: UserProfile,
        subject: String,
        initialMessage: String,
    ): Result<String> {
        val uid = requireUserId()
        return try {
            val cleanSubject = subject.trim().ifBlank { "Atendimento Drama Pix" }.take(120)
            val cleanMsg = initialMessage.trim().ifBlank { "Olá, preciso de ajuda." }.take(2000)
            val ticketId = "tk_${UUID.randomUUID().toString().take(12)}"
            val ticketRef = db.collection("support_tickets").document(ticketId)

            ticketRef.set(
                mapOf(
                    "userId" to uid,
                    "userName" to profile.displayName.ifBlank { "Usuário" },
                    "subject" to cleanSubject,
                    "status" to "ABERTO",
                    "queuePosition" to 1L,
                    "rating" to 0L,
                    "ratingComment" to "",
                    "rated" to false,
                    "lastMessagePreview" to cleanMsg.take(200),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            ticketRef.collection("messages").document("msg_${UUID.randomUUID().toString().take(10)}").set(
                mapOf(
                    "ticketId" to ticketId,
                    "userId" to uid,
                    "senderId" to uid,
                    "senderRole" to "USER",
                    "senderName" to profile.displayName.ifBlank { "Usuário" },
                    "text" to cleanMsg,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(ticketId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "support_tickets")
            Result.failure(e)
        }
    }

    suspend fun sendTicketMessage(
        ticket: SupportTicket,
        senderName: String,
        text: String,
        asAdmin: Boolean,
    ): Result<Unit> {
        val uid = requireUserId()
        return try {
            val clean = text.trim().take(2000)
            require(clean.isNotEmpty()) { "Digite uma mensagem." }
            val ticketRef = db.collection("support_tickets").document(ticket.id)
            ticketRef.collection("messages").document("msg_${UUID.randomUUID().toString().take(10)}").set(
                mapOf(
                    "ticketId" to ticket.id,
                    "userId" to ticket.userId,
                    "senderId" to uid,
                    "senderRole" to if (asAdmin) "ADMIN" else "USER",
                    "senderName" to senderName.take(80),
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val updatePayload = mutableMapOf<String, Any>(
                "lastMessagePreview" to clean.take(200),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (asAdmin && ticket.status == "ABERTO") {
                updatePayload["status"] = "EM_ATENDIMENTO"
            }
            ticketRef.update(updatePayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "support_tickets/${ticket.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun rateTicket(ticketId: String, stars: Long, comment: String): Result<Unit> {
        requireUserId()
        return try {
            db.collection("support_tickets").document(ticketId).update(
                mapOf(
                    "rating" to stars.coerceIn(1L, 5L),
                    "ratingComment" to comment.trim().take(300),
                    "rated" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "support_tickets/$ticketId")
            Result.failure(e)
        }
    }

    // --- ADMIN ACTIONS ---

    suspend fun adminCloseTicket(ticketId: String): Result<Unit> {
        requireUserId()
        return try {
            db.collection("support_tickets").document(ticketId).update(
                mapOf(
                    "status" to "ENCERRADO",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "support_tickets/$ticketId")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateWithdrawalStatus(
        withdrawal: WithdrawalRequest,
        newStatus: String,
        adminNote: String,
    ): Result<Unit> {
        requireUserId()
        return try {
            db.collection("withdrawals").document(withdrawal.id).update(
                mapOf(
                    "status" to newStatus,
                    "adminNote" to adminNote.take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            if (newStatus == "REJEITADO") {
                val userSnap = db.collection("users").document(withdrawal.userId).get().await()
                val currentCents = userSnap.getLong("walletBalanceCents") ?: 0L
                db.collection("users").document(withdrawal.userId).update(
                    mapOf(
                        "walletBalanceCents" to (currentCents + withdrawal.amountCents),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "withdrawals/${withdrawal.id}")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateOrderStatus(order: StoreOrder, newStatus: String): Result<Unit> {
        requireUserId()
        return try {
            db.collection("store_orders").document(order.id).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "store_orders/${order.id}")
            Result.failure(e)
        }
    }

    suspend fun adminSetUserBlockedOrDeleted(
        targetUserId: String,
        blocked: Boolean,
        deleted: Boolean,
    ): Result<Unit> {
        requireUserId()
        return try {
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "blocked" to blocked,
                    "deleted" to deleted,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
            Result.failure(e)
        }
    }

    suspend fun adminGrantRoundsToAllUsers(
        users: List<UserProfile>,
        rouletteAdd: Long,
        aviatorAdd: Long,
        treasureAdd: Long,
        arcadeAdd: Long,
    ): Result<Unit> {
        requireUserId()
        return try {
            users.forEach { u ->
                db.collection("users").document(u.userId).update(
                    mapOf(
                        "rouletteSpins" to (u.rouletteSpins + rouletteAdd),
                        "aviatorRounds" to (u.aviatorRounds + aviatorAdd),
                        "treasureRounds" to (u.treasureRounds + treasureAdd),
                        "arcadeRounds" to (u.arcadeRounds + arcadeAdd),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users")
            Result.failure(e)
        }
    }

    suspend fun adminSaveVideo(video: VideoItem): Result<Unit> {
        requireUserId()
        return try {
            val id = video.id.ifBlank { "vid_${UUID.randomUUID().toString().take(10)}" }
            val ref = db.collection("videos").document(id)
            val exists = ref.get().await().exists()
            val payload = mutableMapOf<String, Any>(
                "title" to video.title.take(140),
                "category" to video.category.take(40),
                "platform" to video.platform.take(40),
                "videoUrl" to video.videoUrl.take(1000),
                "thumbnailUrl" to video.thumbnailUrl.take(1000),
                "durationSeconds" to video.durationSeconds.coerceAtLeast(5L),
                "episodeNumber" to video.episodeNumber.coerceAtLeast(0L),
                "active" to video.active,
                "featured" to video.featured,
                "rewardMinPoints" to video.rewardMinPoints.coerceIn(1L, 20L),
                "rewardMaxPoints" to video.rewardMaxPoints.coerceIn(video.rewardMinPoints.coerceIn(1L, 20L), 500L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!exists) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "videos")
            Result.failure(e)
        }
    }

    suspend fun adminSaveGame(game: GameConfig): Result<Unit> {
        requireUserId()
        return try {
            val id = game.id.ifBlank { "game_${UUID.randomUUID().toString().take(8)}" }
            db.collection("games").document(id).set(gameToMap(game)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "games/${game.id}")
            Result.failure(e)
        }
    }

    suspend fun adminSaveRouletteSegment(segment: RouletteSegment): Result<Unit> {
        requireUserId()
        return try {
            val id = segment.id.ifBlank { "seg_${UUID.randomUUID().toString().take(8)}" }
            db.collection("roulette_segments").document(id).set(
                mapOf(
                    "label" to segment.label.take(100),
                    "rewardType" to segment.rewardType,
                    "rewardValue" to segment.rewardValue,
                    "weight" to segment.weight.coerceIn(1L, 1000L),
                    "colorHex" to segment.colorHex.take(12),
                    "sortOrder" to segment.sortOrder,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "roulette_segments/${segment.id}")
            Result.failure(e)
        }
    }

    suspend fun adminSaveAppConfig(config: AppConfig, publishNewUpdate: Boolean): Result<Unit> {
        requireUserId()
        return try {
            val nextVersion = if (publishNewUpdate) config.publishedVersion + 1L else config.publishedVersion
            val pubPrimary = if (publishNewUpdate) config.draftPrimaryColorHex else config.publishedPrimaryColorHex
            val pubAccent = if (publishNewUpdate) config.draftAccentColorHex else config.publishedAccentColorHex
            val pubBall = if (publishNewUpdate) config.draftBallStyle else config.publishedBallStyle
            val pubSeason = if (publishNewUpdate) config.draftSeasonalTheme else config.publishedSeasonalTheme

            db.collection("app_config").document("global").set(
                mapOf(
                    "publishedVersion" to nextVersion,
                    "draftPrimaryColorHex" to config.draftPrimaryColorHex,
                    "publishedPrimaryColorHex" to pubPrimary,
                    "draftAccentColorHex" to config.draftAccentColorHex,
                    "publishedAccentColorHex" to pubAccent,
                    "draftBallStyle" to config.draftBallStyle,
                    "publishedBallStyle" to pubBall,
                    "draftSeasonalTheme" to config.draftSeasonalTheme,
                    "publishedSeasonalTheme" to pubSeason,
                    "updateTitle" to config.updateTitle.take(120),
                    "updateNotes" to config.updateNotes.take(500),
                    "maintenanceEnabled" to config.maintenanceEnabled,
                    "maintenanceMessage" to config.maintenanceMessage.take(300),
                    "maintenanceReturnTime" to config.maintenanceReturnTime.take(60),
                    "supportOnline" to config.supportOnline,
                    "supportHoursLabel" to config.supportHoursLabel.take(100),
                    "pixReceiverKey" to config.pixReceiverKey.take(140),
                    "pixReceiverName" to config.pixReceiverName.take(80),
                    "minWithdrawReais" to config.minWithdrawReais.coerceAtLeast(0.01),
                    "dailyRouletteLimit" to config.dailyRouletteLimit.coerceAtLeast(1L),
                    "qrScanActive" to config.qrScanActive,
                    "qrScanRewardType" to config.qrScanRewardType,
                    "qrScanRewardAmount" to config.qrScanRewardAmount.coerceAtLeast(0.0),
                    "qrScanCode" to config.qrScanCode.take(120),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_config/global")
            Result.failure(e)
        }
    }

    suspend fun adminSaveRaffle(raffle: Raffle): Result<Unit> {
        requireUserId()
        return try {
            val id = raffle.id.ifBlank { "raffle_main" }
            db.collection("raffles").document(id).set(
                mapOf(
                    "title" to raffle.title.take(120),
                    "prizeDescription" to raffle.prizeDescription.take(200),
                    "prizeType" to raffle.prizeType,
                    "prizeValue" to raffle.prizeValue,
                    "drawDateLabel" to raffle.drawDateLabel.take(60),
                    "active" to raffle.active,
                    "liveNow" to raffle.liveNow,
                    "winnerName" to raffle.winnerName.take(80),
                    "winnerUserId" to raffle.winnerUserId.take(128),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "raffles/${raffle.id}")
            Result.failure(e)
        }
    }

    suspend fun adminSendNotification(targetUserId: String, title: String, body: String, category: String): Result<Unit> {
        requireUserId()
        return try {
            val id = "ntf_${UUID.randomUUID().toString().take(10)}"
            db.collection("notifications").document(id).set(
                mapOf(
                    "targetUserId" to targetUserId.ifBlank { "ALL" },
                    "title" to title.take(120),
                    "body" to body.take(400),
                    "category" to category.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    private suspend fun recordTransaction(
        uid: String,
        type: String,
        title: String,
        pointsDelta: Long,
        amountCentsDelta: Long,
    ) {
        val txId = "tx_${UUID.randomUUID().toString().take(12)}"
        db.collection("users").document(uid).collection("transactions").document(txId).set(
            mapOf(
                "userId" to uid,
                "type" to type,
                "title" to title.take(160),
                "pointsDelta" to pointsDelta,
                "amountCentsDelta" to amountCentsDelta,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    private fun gameToMap(game: GameConfig): Map<String, Any> = mapOf(
        "name" to game.name.take(80),
        "category" to game.category.take(40),
        "description" to game.description.take(300),
        "freeRoundsPerDay" to game.freeRoundsPerDay,
        "roundPriceCents" to game.roundPriceCents,
        "roundsPerPackage" to game.roundsPerPackage,
        "maxWinReais" to game.maxWinReais,
        "winRatePercent" to game.winRatePercent,
        "maxMultiplier" to game.maxMultiplier,
        "minBetCents" to game.minBetCents,
        "maxBetCents" to game.maxBetCents,
        "active" to game.active,
        "sortOrder" to game.sortOrder,
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    private fun todayDateString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

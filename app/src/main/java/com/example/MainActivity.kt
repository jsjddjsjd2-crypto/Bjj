package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.appcheck.configureAppCheck
import com.example.data.AiLogicService
import com.example.data.DramaPixCatalogDefaults
import com.example.data.DramaPixRepository
import com.example.data.NetworkAntiFraudHelper
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VideoItem
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.isVerifiedAdmin
import com.example.data.signOutUser
import com.example.ui.components.AnimatedBalanceCounter
import com.example.ui.components.AnimatedPointsCounter
import com.example.ui.components.FloatingSupportBubble
import com.example.ui.components.RewardToastBanner
import com.example.ui.components.SeasonalEffectsOverlay
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BlockedAccountScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.FullscreenVideoPlayerOverlay
import com.example.ui.screens.GamesHubScreen
import com.example.ui.screens.MaintenanceOverlayScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.SplashScreen20s
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.SupportFullModal
import com.example.ui.screens.TwoFactorPinDialog
import com.example.ui.screens.UpdateAvailableBanner
import com.example.ui.screens.WalletScreen
import com.example.ui.screens.WelcomeTutorialDialog
import com.example.ui.theme.DramaGold
import com.example.ui.theme.DramaPixTheme
import com.example.ui.theme.DramaSky
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val DAILY_MS = 24L * 60L * 60L * 1000L

private data class NavTab(
    val label: String,
    val icon: ImageVector,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            DramaPixRoot()
        }
    }
}

@Composable
private fun DramaPixRoot() {
    var splashCompleted by rememberSaveable { mutableStateOf(false) }

    if (!splashCompleted) {
        DramaPixTheme(darkTheme = true) {
            SplashScreen20s(onFinished = { splashCompleted = true })
        }
        return
    }

    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    if (currentUser == null) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val credentialManager = remember { CredentialManager.create(context) }

        LaunchedEffect(Unit) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope,
            )
        }

        DramaPixTheme(darkTheme = true) {
            AuthScreen(onAuthSuccess = {})
        }
    } else {
        val user = currentUser!!
        key(user.uid) {
            AuthenticatedDramaPixShell(user = user)
        }
    }
}

@Composable
private fun AuthenticatedDramaPixShell(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val lifecycleOwner = LocalLifecycleOwner.current

    val deviceInstallId by produceState<String?>(initialValue = null, key1 = user.uid) {
        value = NetworkAntiFraudHelper.getOrCreateDeviceInstallId(context)
    }
    val networkFingerprint = remember(user.uid) {
        NetworkAntiFraudHelper.computeNetworkFingerprint(context)
    }

    if (deviceInstallId == null) {
        DramaPixTheme(darkTheme = true) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                CircularProgressIndicator(color = DramaGold)
            }
        }
        return
    }

    val isAdmin = remember(user.uid, user.email, user.isEmailVerified) {
        user.isVerifiedAdmin()
    }

    val viewModel: MainViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    repository = DramaPixRepository(context),
                    aiService = AiLogicService(),
                    currentUserId = user.uid,
                    isAdmin = isAdmin,
                    initialDisplayName = user.displayName.orEmpty().ifBlank { "Usuário Drama Pix" },
                    initialEmail = user.email.orEmpty(),
                    initialPhotoUrl = user.photoUrl?.toString().orEmpty(),
                    networkFingerprint = networkFingerprint,
                    deviceInstallId = deviceInstallId!!,
                )
            }
        },
    )

    // Lifecycle online/offline tracking
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.setOnline(true)
                Lifecycle.Event.ON_PAUSE -> viewModel.setOnline(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val appConfigState by viewModel.appConfigState.collectAsStateWithLifecycle()
    val visualConfig by viewModel.appliedVisualConfig.collectAsStateWithLifecycle()
    val videosState by viewModel.videosState.collectAsStateWithLifecycle()
    val gamesState by viewModel.gamesState.collectAsStateWithLifecycle()
    val segmentsState by viewModel.rouletteSegmentsState.collectAsStateWithLifecycle()
    val rafflesState by viewModel.rafflesState.collectAsStateWithLifecycle()
    val withdrawalsState by viewModel.withdrawalsState.collectAsStateWithLifecycle()
    val storeOrdersState by viewModel.storeOrdersState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val ticketsState by viewModel.ticketsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val toastEvent by viewModel.toastEvent.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiLoading.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val receiptAnalysisState by viewModel.receiptAnalysisState.collectAsStateWithLifecycle()
    val activeTicketMessages by viewModel.activeTicketMessages.collectAsStateWithLifecycle()
    val activeRaffleEntries by viewModel.activeRaffleEntries.collectAsStateWithLifecycle()

    var darkTheme by rememberSaveable { mutableStateOf(true) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var preselectedStoreGameId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAdminScreen by rememberSaveable { mutableStateOf(false) }
    var bypassMaintenanceAdmin by rememberSaveable { mutableStateOf(false) }
    var twoFactorUnlocked by rememberSaveable { mutableStateOf(false) }
    var showTutorialDialog by rememberSaveable { mutableStateOf(false) }
    var autoTutorialChecked by rememberSaveable { mutableStateOf(false) }
    var supportModalTab by rememberSaveable { mutableStateOf<Int?>(null) }

    var playingVideo by remember { mutableStateOf<VideoItem?>(null) }
    var playingPlaylist by remember { mutableStateOf<List<VideoItem>>(emptyList()) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val liveConfig = (appConfigState as? UiState.Success)?.data ?: DramaPixCatalogDefaults.defaultAppConfig
    val effectiveThemeConfig = if (isAdmin && showAdminScreen) liveConfig else visualConfig

    DramaPixTheme(
        darkTheme = darkTheme,
        primaryHex = effectiveThemeConfig.publishedPrimaryColorHex,
        accentHex = effectiveThemeConfig.publishedAccentColorHex,
    ) {
        when (val pState = profileState) {
            is UiState.Loading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text("Carregando perfil e carteira em tempo real...")
                    }
                }
            }

            is UiState.Error -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .safeDrawingPadding()
                        .padding(24.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = pState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    beforeSignOut = { viewModel.setOnline(false) },
                                )
                            }
                        ) {
                            Text("Sair da Conta")
                        }
                    }
                }
            }

            is UiState.Success -> {
                val profile = pState.data ?: UserProfile(
                    userId = user.uid,
                    displayName = user.displayName.orEmpty().ifBlank { "Usuário Drama Pix" },
                    email = user.email.orEmpty(),
                )

                LaunchedEffect(profile.userId, profile.points, profile.videosWatchedToday) {
                    if (!autoTutorialChecked) {
                        autoTutorialChecked = true
                        if (profile.points == 0L && profile.videosWatchedToday == 0L && profile.walletBalanceCents == 0L) {
                            showTutorialDialog = true
                        }
                    }
                }

                if (profile.blocked || profile.deleted) {
                    BlockedAccountScreen(
                        deleted = profile.deleted,
                        onSignOut = {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                beforeSignOut = { viewModel.setOnline(false) },
                            )
                        },
                    )
                    return@DramaPixTheme
                }

                if (liveConfig.maintenanceEnabled && (!isAdmin || !bypassMaintenanceAdmin)) {
                    MaintenanceOverlayScreen(
                        config = liveConfig,
                        isAdmin = isAdmin,
                        onOpenAdminAnyway = {
                            bypassMaintenanceAdmin = true
                            showAdminScreen = true
                        },
                    )
                    return@DramaPixTheme
                }

                val videos = (videosState as? UiState.Success)?.data ?: DramaPixCatalogDefaults.defaultVideos
                val games = (gamesState as? UiState.Success)?.data ?: DramaPixCatalogDefaults.defaultGames
                val segments = (segmentsState as? UiState.Success)?.data ?: DramaPixCatalogDefaults.defaultRouletteSegments
                val raffles = (rafflesState as? UiState.Success)?.data ?: listOf(DramaPixCatalogDefaults.defaultRaffle)
                val withdrawals = (withdrawalsState as? UiState.Success)?.data ?: emptyList()
                val orders = (storeOrdersState as? UiState.Success)?.data ?: emptyList()
                val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
                val tickets = (ticketsState as? UiState.Success)?.data ?: emptyList()
                val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
                val adminUsers = (adminUsersState as? UiState.Success)?.data ?: emptyList()

                var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
                LaunchedEffect(Unit) {
                    while (true) {
                        delay(5000L)
                        nowMs = System.currentTimeMillis()
                    }
                }
                val freeSpinReady = profile.lastFreeSpinEpochMs == 0L ||
                    (nowMs - profile.lastFreeSpinEpochMs) >= DAILY_MS

                Box(modifier = Modifier.fillMaxSize()) {
                    if (showAdminScreen && isAdmin) {
                        BackHandler { showAdminScreen = false }
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier
                                .fillMaxSize()
                                .safeDrawingPadding(),
                        ) {
                            AdminDashboardScreen(
                                users = adminUsers,
                                withdrawals = withdrawals,
                                orders = orders,
                                videos = videos,
                                games = games,
                                segments = segments,
                                config = liveConfig,
                                raffles = raffles,
                                raffleEntries = activeRaffleEntries,
                                tickets = tickets,
                                activeTicketMessages = activeTicketMessages,
                                onBack = { showAdminScreen = false },
                                onSetUserAccess = viewModel::adminSetUserAccess,
                                onGrantRoundsAll = viewModel::adminGrantRoundsAll,
                                onUpdateWithdrawal = viewModel::adminUpdateWithdrawal,
                                onUpdateOrder = viewModel::adminUpdateOrder,
                                onSaveVideo = viewModel::adminSaveVideo,
                                onSaveGame = viewModel::adminSaveGame,
                                onSaveSegment = viewModel::adminSaveSegment,
                                onSaveConfig = viewModel::adminSaveConfig,
                                onSaveRaffle = viewModel::adminSaveRaffle,
                                onObserveRaffleEntries = viewModel::observeRaffleEntries,
                                onOpenTicket = viewModel::openTicketMessages,
                                onReplyTicket = { ticket, text ->
                                    viewModel.sendTicketMsg(ticket, text, asAdmin = true)
                                },
                                onCloseTicket = viewModel::adminCloseTicket,
                                onSendNotification = viewModel::adminSendNotification,
                            )
                        }
                    } else if (playingVideo != null) {
                        FullscreenVideoPlayerOverlay(
                            playlist = playingPlaylist,
                            initialVideo = playingVideo!!,
                            totalPoints = profile.points,
                            ballStyle = effectiveThemeConfig.publishedBallStyle,
                            onValidateReward = { vid, isAd ->
                                viewModel.validateVideoReward(vid, isAd)
                            },
                            onClose = { playingVideo = null },
                        )
                    } else {
                        val navTabs = remember {
                            listOf(
                                NavTab("Vídeos", Icons.Filled.PlayCircle),
                                NavTab("Jogue", Icons.Filled.Casino),
                                NavTab("Loja", Icons.Filled.Storefront),
                                NavTab("Carteira", Icons.Filled.AccountBalanceWallet),
                                NavTab("Mais", Icons.Filled.GridView),
                            )
                        }

                        val pulseTransition = rememberInfiniteTransition(label = "roulette_pulse")
                        val pulseScale by pulseTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = if (freeSpinReady) 1.22f else 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse,
                            ),
                            label = "roulette_pulse_scale",
                        )

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val useRail = maxWidth >= 600.dp

                            Row(modifier = Modifier.fillMaxSize()) {
                                if (useRail) {
                                    NavigationRail(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxHeight(),
                                    ) {
                                        Spacer(Modifier.height(16.dp))
                                        navTabs.forEachIndexed { idx, tab ->
                                            NavigationRailItem(
                                                selected = selectedTab == idx,
                                                onClick = { selectedTab = idx },
                                                icon = {
                                                    NavTabIcon(
                                                        icon = tab.icon,
                                                        label = tab.label,
                                                        pulse = idx == 1 && freeSpinReady,
                                                        pulseScale = pulseScale,
                                                    )
                                                },
                                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                modifier = Modifier.testTag("bottom_nav_$idx"),
                                            )
                                        }
                                    }
                                }

                                Scaffold(
                                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                    topBar = {
                                        DramaPixTopBar(
                                            profile = profile,
                                            isAdmin = isAdmin,
                                            darkTheme = darkTheme,
                                            onToggleDarkTheme = { darkTheme = !darkTheme },
                                            onWalletClick = { selectedTab = 3 },
                                            onOpenAdmin = { showAdminScreen = true },
                                        )
                                    },
                                    bottomBar = {
                                        if (!useRail) {
                                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                                navTabs.forEachIndexed { idx, tab ->
                                                    NavigationBarItem(
                                                        selected = selectedTab == idx,
                                                        onClick = { selectedTab = idx },
                                                        icon = {
                                                            NavTabIcon(
                                                                icon = tab.icon,
                                                                label = tab.label,
                                                                pulse = idx == 1 && freeSpinReady,
                                                                pulseScale = pulseScale,
                                                            )
                                                        },
                                                        label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                        modifier = Modifier.testTag("bottom_nav_$idx"),
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) { innerPadding ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(innerPadding),
                                    ) {
                                        SeasonalEffectsOverlay(effectiveThemeConfig.publishedSeasonalTheme)

                                        Column(modifier = Modifier.fillMaxSize()) {
                                            if (profile.appliedConfigVersion < liveConfig.publishedVersion) {
                                                UpdateAvailableBanner(
                                                    config = liveConfig,
                                                    onDownloadUpdate = {
                                                        viewModel.applyPublishedUpdate(liveConfig.publishedVersion)
                                                    },
                                                )
                                            }

                                            Box(modifier = Modifier.weight(1f)) {
                                                when (selectedTab) {
                                                    0 -> FeedScreen(
                                                        profile = profile,
                                                        videos = videos,
                                                        raffles = raffles,
                                                        visualConfig = effectiveThemeConfig,
                                                        onWatchVideo = { video, list ->
                                                            playingPlaylist = list
                                                            playingVideo = video
                                                        },
                                                        onNavigateToGames = { selectedTab = 1 },
                                                        onNavigateToRaffles = { selectedTab = 4 },
                                                        onStatusMessage = { msg ->
                                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                                        },
                                                    )

                                                    1 -> GamesHubScreen(
                                                        profile = profile,
                                                        games = games,
                                                        segments = segments,
                                                        onPlayRoulette = viewModel::playRoulette,
                                                        onPlayRouletteTick = viewModel::playRouletteTick,
                                                        onPlayTreasure = viewModel::playTreasure,
                                                        onPlayAviator = viewModel::playAviator,
                                                        onPlayArcade = viewModel::playArcade,
                                                        onBuyRoundsForGame = { game ->
                                                            preselectedStoreGameId = game.id
                                                            selectedTab = 2
                                                        },
                                                    )

                                                    2 -> StoreScreen(
                                                        games = games,
                                                        orders = orders,
                                                        config = liveConfig,
                                                        preselectedGameId = preselectedStoreGameId,
                                                        receiptAnalysisState = receiptAnalysisState,
                                                        onAnalyzeReceipt = viewModel::analyzePixReceiptImage,
                                                        onClearReceiptAnalysis = viewModel::clearReceiptAnalysis,
                                                        onCreateOrder = viewModel::createStoreOrder,
                                                        onStatusMessage = { msg ->
                                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                                        },
                                                    )

                                                    3 -> WalletScreen(
                                                        profile = profile,
                                                        config = liveConfig,
                                                        withdrawals = withdrawals,
                                                        transactions = transactions,
                                                        onConvertPoints = viewModel::convertPoints,
                                                        onRequestWithdrawal = { key, type, cents ->
                                                            viewModel.requestWithdrawal(key, type, cents, liveConfig.minWithdrawReais)
                                                        },
                                                    )

                                                    else -> MoreHubScreen(
                                                        profile = profile,
                                                        isAdmin = isAdmin,
                                                        config = liveConfig,
                                                        raffles = raffles,
                                                        raffleEntries = activeRaffleEntries,
                                                        notifications = notifications,
                                                        onObserveRaffleEntries = viewModel::observeRaffleEntries,
                                                        onJoinRaffle = viewModel::joinRaffle,
                                                        onRedeemInvite = viewModel::redeemInvite,
                                                        onRedeemQr = viewModel::redeemQr,
                                                        onUpdateSecurityAndLang = viewModel::updateSecurityAndLang,
                                                        onOpenSupport = { tabIdx -> supportModalTab = tabIdx },
                                                        onOpenTutorial = { showTutorialDialog = true },
                                                        onOpenAdminPanel = { if (isAdmin) showAdminScreen = true },
                                                        onSignOut = {
                                                            signOutUser(
                                                                credentialManager = credentialManager,
                                                                scope = scope,
                                                                beforeSignOut = { viewModel.setOnline(false) },
                                                            )
                                                        },
                                                        onStatusMessage = { msg ->
                                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                                        },
                                                    )
                                                }
                                            }
                                        }

                                        FloatingSupportBubble(
                                            onOpenAi = { supportModalTab = 0 },
                                            onOpenHuman = { supportModalTab = 1 },
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(end = 16.dp, bottom = 14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Global Reward Toast Banner (shows even above Fullscreen Video Player)
                    RewardToastBanner(
                        event = toastEvent,
                        onDismiss = { viewModel.clearToast() },
                    )
                }

                if (profile.twoFactorEnabled && !twoFactorUnlocked) {
                    TwoFactorPinDialog(onUnlocked = { twoFactorUnlocked = true })
                }

                if (showTutorialDialog) {
                    WelcomeTutorialDialog(onDismiss = { showTutorialDialog = false })
                }

                if (supportModalTab != null) {
                    SupportFullModal(
                        initialTab = supportModalTab!!,
                        profile = profile,
                        config = liveConfig,
                        aiMessages = aiMessages,
                        aiLoading = aiLoading,
                        aiError = aiError,
                        tickets = tickets,
                        activeTicketMessages = activeTicketMessages,
                        onSendAiMessage = viewModel::sendAiMessage,
                        onCreateTicket = viewModel::createTicket,
                        onOpenTicket = viewModel::openTicketMessages,
                        onSendTicketMessage = { ticket, txt ->
                            viewModel.sendTicketMsg(ticket, txt, asAdmin = false)
                        },
                        onRateTicket = viewModel::rateTicket,
                        onDismiss = { supportModalTab = null },
                    )
                }
            }
        }
    }
}

@Composable
private fun NavTabIcon(
    icon: ImageVector,
    label: String,
    pulse: Boolean,
    pulseScale: Float,
) {
    if (pulse) {
        BadgedBox(
            badge = {
                Badge(containerColor = DramaGold)
            },
            modifier = Modifier.scale(pulseScale),
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = label)
    }
}

@Composable
private fun DramaPixTopBar(
    profile: UserProfile,
    isAdmin: Boolean,
    darkTheme: Boolean,
    onToggleDarkTheme: () -> Unit,
    onWalletClick: () -> Unit,
    onOpenAdmin: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.drama_pix_icon_full),
                    contentDescription = "Drama Pix",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, DramaGold, CircleShape),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Drama Pix",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DramaGold,
                    )
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onWalletClick() }
                        .testTag("topbar_wallet_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        AnimatedPointsCounter(
                            targetPoints = profile.points,
                            color = DramaSky,
                            fontSizeSp = 12,
                        )
                        Text(" • ", color = Color.Gray)
                        AnimatedBalanceCounter(
                            targetCents = profile.walletBalanceCents,
                            color = DramaGold,
                            fontSizeSp = 13,
                        )
                    }
                }

                IconButton(
                    onClick = onToggleDarkTheme,
                    modifier = Modifier.testTag("toggle_theme_button"),
                ) {
                    Icon(
                        imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = if (darkTheme) "Modo claro" else "Modo escuro",
                        tint = DramaGold,
                    )
                }

                if (isAdmin) {
                    IconButton(
                        onClick = onOpenAdmin,
                        modifier = Modifier.testTag("topbar_admin_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = "Painel Administrativo",
                            tint = DramaGold,
                        )
                    }
                }
            }
        }
    }
}

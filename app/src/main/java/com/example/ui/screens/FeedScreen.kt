package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.VideoView
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.AppConfig
import com.example.data.Raffle
import com.example.data.UserProfile
import com.example.data.VideoItem
import com.example.ui.components.SpinningPointOrb
import com.example.ui.theme.DramaEmerald
import com.example.ui.theme.DramaGold
import com.example.ui.theme.DramaSky
import kotlinx.coroutines.delay

@Composable
fun FeedScreen(
    profile: UserProfile,
    videos: List<VideoItem>,
    raffles: List<Raffle>,
    visualConfig: AppConfig,
    onWatchVideo: (VideoItem, List<VideoItem>) -> Unit,
    onNavigateToGames: () -> Unit,
    onNavigateToRaffles: () -> Unit,
    onStatusMessage: (String) -> Unit,
) {
    val categories = remember {
        listOf("Todos", "Doramas", "Séries", "Filmes", "Novelinhas", "YouTube", "Netflix", "Ação", "Romance", "Anúncios")
    }
    var selectedCategory by remember { mutableStateOf("Todos") }

    val activeFeedVideos = remember(videos, selectedCategory) {
        val nonAds = videos.filter { it.category != "Anúncios" }
        if (selectedCategory == "Todos") nonAds
        else if (selectedCategory == "Anúncios") videos.filter { it.category == "Anúncios" }
        else videos.filter { it.category.equals(selectedCategory, ignoreCase = true) || it.platform.equals(selectedCategory, ignoreCase = true) }
    }

    val offerwallAds = remember(videos) {
        videos.filter { it.category == "Anúncios" && it.active }
    }

    val liveRaffle = raffles.firstOrNull { it.active && it.liveNow }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Live Raffle Banner when enabled by Admin
        if (liveRaffle != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF28193D)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(1.dp, DramaGold, RoundedCornerShape(18.dp))
                        .clickable { onNavigateToRaffles() }
                        .testTag("home_live_raffle_banner"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "Sorteio ao Vivo",
                            tint = DramaGold,
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AO VIVO • ${liveRaffle.title}",
                                color = DramaGold,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = if (liveRaffle.winnerName.isNotBlank()) {
                                    "Sorteado agora: ${liveRaffle.winnerName} (${liveRaffle.prizeDescription})"
                                } else {
                                    "${liveRaffle.prizeDescription} • Toque para participar!"
                                },
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }

        // Promotional Carousel at Top of Feed
        item {
            val promos = listOf(
                Triple("Roleta Premiada Diária", "1 giro grátis todo dia + prêmios em PIX", DramaGold),
                Triple("Aviator Crash 2027", "Aposte com rodadas ou saldo da carteira!", DramaSky),
                Triple("Filmes & Doramas Longos", "Assista sem pausas e acumule na bola girando", DramaEmerald),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(promos) { (title, sub, color) ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .width(270.dp)
                            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                            .clickable { onNavigateToGames() },
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = title,
                                color = color,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = sub,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }

        // Category filter chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(categories) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        modifier = Modifier.testTag("category_chip_$cat"),
                    )
                }
            }
        }

        // Daily Reward Decay Status Pill
        item {
            val decayActive = profile.videosWatchedToday >= 10L
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = if (decayActive) {
                            "Assistidos hoje: ${profile.videosWatchedToday} • Decaimento progressivo ativo (1–20 pts)"
                        } else {
                            "Assistidos hoje: ${profile.videosWatchedToday}/10 • Recompensa máxima (até 20 pts/vídeo)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (decayActive) DramaGold else DramaEmerald,
                    )
                }
            }
        }

        // Offerwall Partner Video Ads ("Parede de Ofertas" 1–20 pts)
        if (offerwallAds.isNotEmpty() && selectedCategory == "Todos") {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Campaign,
                            contentDescription = null,
                            tint = DramaGold,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Parede de Ofertas • Anúncios (1 a 20 pts)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(offerwallAds, key = { it.id }) { ad ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .width(210.dp)
                                    .clickable { onWatchVideo(ad, offerwallAds) }
                                    .testTag("offerwall_ad_${ad.id}"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF141923)),
                                    ) {
                                        AsyncImage(
                                            model = ad.thumbnailUrl,
                                            contentDescription = ad.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Surface(
                                            color = DramaGold,
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp),
                                        ) {
                                            Text(
                                                text = "+1–20 pts",
                                                color = Color.Black,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = ad.title,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Text(
                                        text = "${ad.durationSeconds}s • Tela cheia",
                                        color = MaterialTheme.colorScheme.secondary,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Catalog Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Text(
                    text = "Catálogo ($selectedCategory • ${activeFeedVideos.size} títulos)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Videos List
        items(activeFeedVideos, key = { it.id }) { video ->
            VideoCatalogCard(
                video = video,
                onClick = {
                    if (!video.active) {
                        onStatusMessage("Este episódio ainda está sendo sincronizado no catálogo do servidor. Aguarde a ativação pelo administrador.")
                    } else {
                        onWatchVideo(video, activeFeedVideos.filter { it.active })
                    }
                },
            )
        }
    }
}

@Composable
private fun VideoCatalogCard(
    video: VideoItem,
    onClick: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable { onClick() }
            .testTag("video_card_${video.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(126.dp)
                    .height(82.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF101520)),
            ) {
                if (video.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        tint = DramaGold,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f)),
                ) {
                    Icon(
                        imageVector = if (video.active) Icons.Filled.PlayArrow else Icons.Filled.HourglassTop,
                        contentDescription = "Reproduzir",
                        tint = if (video.active) DramaGold else Color.LightGray,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = "${video.platform} • ${video.category}",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    if (video.featured) {
                        Surface(
                            color = DramaEmerald.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "LONGO",
                                color = DramaEmerald,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = video.title,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                if (video.active) {
                    Text(
                        text = "${video.durationSeconds}s • +${video.rewardMinPoints} a ${video.rewardMaxPoints} pts",
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text(
                        text = "Este episódio ainda está sendo sincronizado no catálogo do servidor. Aguarde a ativação pelo administrador.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                    )
                }
            }
        }
    }
}

@Composable
fun FullscreenVideoPlayerOverlay(
    playlist: List<VideoItem>,
    initialVideo: VideoItem,
    totalPoints: Long,
    ballStyle: String,
    onValidateReward: (VideoItem, Boolean) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val safePlaylist = remember(playlist, initialVideo) {
        if (playlist.isEmpty()) listOf(initialVideo) else playlist
    }
    var currentIndex by remember {
        mutableIntStateOf(safePlaylist.indexOfFirst { it.id == initialVideo.id }.coerceAtLeast(0))
    }
    val currentVideo = safePlaylist.getOrElse(currentIndex) { initialVideo }
    val isAd = currentVideo.category == "Anúncios"

    var orbProgress by remember { mutableFloatStateOf(0f) }

    // Automatic spinning ball point accumulation loop (never pauses!)
    LaunchedEffect(currentVideo.id) {
        orbProgress = 0f
        val cycleSeconds = if (isAd) 12 else 16
        while (true) {
            delay(250L)
            orbProgress += (0.25f / cycleSeconds)
            if (orbProgress >= 1f) {
                orbProgress = 0f
                onValidateReward(currentVideo, isAd)
            }
        }
    }

    val url = currentVideo.videoUrl.trim()
    val isDirectStream = url.endsWith(".mp4", ignoreCase = true) ||
        url.endsWith(".m3u8", ignoreCase = true) ||
        url.endsWith(".webm", ignoreCase = true) ||
        url.contains("gtv-videos-bucket", ignoreCase = true)

    val embedUrl = remember(url) {
        when {
            url.contains("youtube.com/watch?v=", ignoreCase = true) -> {
                val vidId = url.substringAfter("v=").substringBefore("&")
                "https://www.youtube.com/embed/$vidId?autoplay=1&playsinline=1"
            }
            url.contains("youtu.be/", ignoreCase = true) -> {
                val vidId = url.substringAfter("youtu.be/").substringBefore("?")
                "https://www.youtube.com/embed/$vidId?autoplay=1&playsinline=1"
            }
            else -> url
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        if (url.isBlank()) {
            // Metadata-only episode fallback view with continuous timer
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF141824), Color.Black))),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                    Icon(Icons.Filled.Movie, contentDescription = null, tint = DramaGold, modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(currentVideo.title, color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Episódio em reprodução contínua • A bola girando acumula seus pontos automaticamente.", color = Color.LightGray)
                }
            }
        } else if (isDirectStream) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        keepScreenOn = true
                        setOnPreparedListener { mp ->
                            mp.setVolume(1f, 1f) // Original audio at full clarity
                            mp.isLooping = false
                            start()
                        }
                        setOnCompletionListener {
                            onValidateReward(currentVideo, isAd)
                            currentIndex = (currentIndex + 1) % safePlaylist.size
                        }
                        setOnErrorListener { _, _, _ ->
                            true
                        }
                    }
                },
                update = { view ->
                    if (view.tag != url) {
                        view.tag = url
                        view.setVideoURI(Uri.parse(url))
                        view.start()
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        keepScreenOn = true
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.cacheMode = WebSettings.LOAD_DEFAULT
                        webChromeClient = WebChromeClient()
                        webViewClient = WebViewClient()
                        loadUrl(embedUrl)
                    }
                },
                update = { webView ->
                    if (webView.tag != embedUrl) {
                        webView.tag = embedUrl
                        webView.loadUrl(embedUrl)
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Top Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_player_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar do player",
                    tint = Color.White,
                )
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text(
                    text = currentVideo.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${currentVideo.platform} • ${currentVideo.category} • Áudio Original",
                    color = DramaGold,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            if (url.isNotBlank() && !isDirectStream) {
                IconButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = "Abrir plataforma externa",
                        tint = Color.White,
                    )
                }
            }
            IconButton(
                onClick = { currentIndex = (currentIndex + 1) % safePlaylist.size },
                modifier = Modifier.testTag("next_video_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = "Próximo vídeo",
                    tint = Color.White,
                )
            }
        }

        // Auto-Spinning Points Orb floating on the right side
        SpinningPointOrb(
            progress = orbProgress,
            totalPoints = totalPoints,
            ballStyle = ballStyle,
            isPlaying = true,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp),
        )
    }
}

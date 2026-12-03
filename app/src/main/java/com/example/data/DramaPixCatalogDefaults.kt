package com.example.data

object DramaPixCatalogDefaults {

    // Playable HTTPS MP4 video streams with original audio (no synthetic TTS!)
    private val sampleVideoStreams = listOf(
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoy.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerMeltdowns.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/WeAreGoingOnBullrun.mp4",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/WhatCarCanYouGetForAGrand.mp4",
    )

    private val coverThumbnails = listOf(
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/TearsOfSteel.jpg",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/BigBuckBunny.jpg",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ElephantsDream.jpg",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerBlazes.jpg",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerEscapes.jpg",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerFun.jpg",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerJoy.jpg",
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerMeltdowns.jpg",
    )

    val defaultAppConfig = AppConfig(
        id = "global",
        publishedVersion = 1L,
        draftPrimaryColorHex = "#F5C542",
        publishedPrimaryColorHex = "#F5C542",
        draftAccentColorHex = "#38BDF8",
        publishedAccentColorHex = "#38BDF8",
        draftBallStyle = "DOURADO_CLASSICO",
        publishedBallStyle = "DOURADO_CLASSICO",
        draftSeasonalTheme = "FIM_DE_ANO_2027",
        publishedSeasonalTheme = "FIM_DE_ANO_2027",
        updateTitle = "Drama Pix 2027 • Nova Era",
        updateNotes = "Visual renovado, bola contadora automática e catálogo expandido de filmes, séries e jogos.",
        maintenanceEnabled = false,
        maintenanceMessage = "Voltamos já com novidades incríveis!",
        maintenanceReturnTime = "Em 15 minutos",
        supportOnline = true,
        supportHoursLabel = "Atendimento Humano: 08:00 às 22:00",
        pixReceiverKey = "83 921486887",
        pixReceiverName = "Drama Pix Oficial",
        minWithdrawReais = 0.10,
        dailyRouletteLimit = 1L,
        qrScanActive = true,
        qrScanRewardType = "POINTS",
        qrScanRewardAmount = 50.0,
        qrScanCode = "DRAMAPIX2027",
    )

    val defaultRouletteSegments: List<RouletteSegment> = listOf(
        RouletteSegment(id = "seg_1", label = "15 Pontos", rewardType = "POINTS", rewardValue = 15.0, weight = 25, colorHex = "#F5C542", sortOrder = 0),
        RouletteSegment(id = "seg_2", label = "R$ 0,50", rewardType = "REAIS", rewardValue = 50.0, weight = 12, colorHex = "#22C55E", sortOrder = 1),
        RouletteSegment(id = "seg_3", label = "Não foi desta vez, você tem mais uma chance", rewardType = "RETRY", rewardValue = 1.0, weight = 18, colorHex = "#38BDF8", sortOrder = 2),
        RouletteSegment(id = "seg_4", label = "20 Pontos", rewardType = "POINTS", rewardValue = 20.0, weight = 18, colorHex = "#A855F7", sortOrder = 3),
        RouletteSegment(id = "seg_5", label = "R$ 2,00", rewardType = "REAIS", rewardValue = 200.0, weight = 5, colorHex = "#F97316", sortOrder = 4),
        RouletteSegment(id = "seg_6", label = "5 Pontos", rewardType = "POINTS", rewardValue = 5.0, weight = 20, colorHex = "#EC4899", sortOrder = 5),
        RouletteSegment(id = "seg_7", label = "R$ 5,00", rewardType = "REAIS", rewardValue = 500.0, weight = 2, colorHex = "#EAB308", sortOrder = 6),
        RouletteSegment(id = "seg_8", label = "Quase! Tente amanhã", rewardType = "EMPTY", rewardValue = 0.0, weight = 10, colorHex = "#475569", sortOrder = 7),
    )

    val defaultGames: List<GameConfig> by lazy {
        val coreGames = listOf(
            GameConfig(
                id = "roleta",
                name = "Roleta Premiada",
                category = "Roleta",
                description = "Gire 1x grátis por dia ou compre pacotes de rodadas exclusivas.",
                freeRoundsPerDay = 1L,
                roundPriceCents = 200L,
                roundsPerPackage = 2L,
                maxWinReais = 10.0,
                winRatePercent = 65L,
                sortOrder = 0L,
            ),
            GameConfig(
                id = "aviator",
                name = "Aviator Crash",
                category = "Crash",
                description = "Aposte com rodadas ou saldo da carteira e faça cash-out antes do avião voar!",
                freeRoundsPerDay = 1L,
                roundPriceCents = 200L,
                roundsPerPackage = 2L,
                maxWinReais = 25.0,
                winRatePercent = 45L,
                maxMultiplier = 25.0,
                minBetCents = 50L,
                maxBetCents = 10000L,
                sortOrder = 1L,
            ),
            GameConfig(
                id = "tesouro",
                name = "Caça ao Tesouro",
                category = "Tesouro",
                description = "Abra os baús secretos! Custa 100 pontos ou 1 rodada para concorrer a R$ 10,00.",
                freeRoundsPerDay = 1L,
                roundPriceCents = 200L,
                roundsPerPackage = 2L,
                maxWinReais = 10.0,
                winRatePercent = 28L,
                sortOrder = 2L,
            ),
        )

        val arcadeTitles = listOf(
            "Fortune Tiger Pix" to "Slots",
            "Blackjack Ouro" to "Cartas",
            "Dados da Fortuna" to "Arcade",
            "Bingo Real" to "Cartas",
            "Mines Tesouro" to "Crash",
            "Plinko Estrelar" to "Arcade",
            "Crash Foguete 2027" to "Crash",
            "Raspadinha Diamante" to "Tesouro",
            "Cartas do Rei" to "Cartas",
            "Slot Neon Rio" to "Slots",
            "Pinball Premiado" to "Arcade",
            "Torre de Ouro" to "Crash",
            "Cofre Secreto" to "Tesouro",
            "Roleta Relâmpago" to "Roleta",
            "Mega Sena Pix" to "Cartas",
            "Corrida Turbo" to "Arcade",
            "Dragão Dourado" to "Slots",
            "Pesca Milionária" to "Arcade",
            "Pênalti Premiado" to "Arcade",
            "Baú do Pirata" to "Tesouro",
            "Keno Express" to "Cartas",
            "Diamante Azul" to "Slots",
            "Salto Lunar" to "Crash",
            "Poker Rápido" to "Cartas",
            "Caça-Níquel Imperial" to "Slots",
            "Estrela da Sorte" to "Arcade",
            "Meteoro X" to "Crash",
            "Ilha Perdida" to "Tesouro",
            "Dominó Ouro" to "Cartas",
            "Cassino Vip" to "Slots",
            "Esfera Mágica" to "Arcade",
            "Submarino Pix" to "Crash",
            "Relíquia Maia" to "Tesouro",
            "Truco Premiado" to "Cartas",
            "Tigre Dourado II" to "Slots",
            "Flecha Certa" to "Arcade",
            "Jato Supersônico" to "Crash",
            "Chave Mestra" to "Tesouro",
            "Baccarat Prime" to "Cartas",
            "Bônus Natalino 2027" to "Slots",
        )

        val extras = arcadeTitles.mapIndexed { idx, (title, cat) ->
            GameConfig(
                id = "arcade_${idx + 1}",
                name = title,
                category = cat,
                description = "1 rodada grátis a cada 24h • Prêmios reais via PIX.",
                freeRoundsPerDay = 1L,
                roundPriceCents = if (idx % 3 == 0) 200L else if (idx % 3 == 1) 300L else 400L,
                roundsPerPackage = if (idx % 3 == 0) 2L else if (idx % 3 == 1) 3L else 4L,
                maxWinReais = 5.0 + (idx % 5) * 2.5,
                winRatePercent = 35L + (idx % 15),
                sortOrder = (idx + 3).toLong(),
            )
        }
        coreGames + extras
    }

    val defaultVideos: List<VideoItem> by lazy {
        val dramaSeries = listOf(
            Triple("Lágrimas de Aço • Filme Completo (Dublado)", "Filmes", "Streaming"),
            Triple("Sintel • A Busca pelo Dragão (Longa)", "Filmes", "YouTube"),
            Triple("Amor Secreto em Seul • Episódio 1", "Doramas", "Netflix"),
            Triple("O Herdeiro Bilionário • Episódio 1", "Novelinhas", "Streaming"),
            Triple("Contrato de Casamento • Episódio 1", "Doramas", "YouTube"),
            Triple("Sombras da Metrópole • Temporada 1 Ep 1", "Séries", "Netflix"),
            Triple("Sonhos de Elefante • Ficção Completa", "Filmes", "Streaming"),
            Triple("A Vingança da Herdeira • Ep 1", "Novelinhas", "Streaming"),
            Triple("Noites de Tóquio • Episódio 1", "Doramas", "Netflix"),
            Triple("Código Vermelho • Ação Extrema", "Ação", "YouTube"),
            Triple("Destino Cruzado • Romance Completo", "Romance", "Streaming"),
            Triple("Big Buck • Animação Clássica HD", "Filmes", "YouTube"),
        )

        val list = mutableListOf<VideoItem>()

        // Featured long videos & series
        dramaSeries.forEachIndexed { index, (title, cat, plat) ->
            val stream = sampleVideoStreams[index % sampleVideoStreams.size]
            val thumb = coverThumbnails[index % coverThumbnails.size]
            list.add(
                VideoItem(
                    id = "curated_${index + 1}",
                    title = title,
                    category = cat,
                    platform = plat,
                    videoUrl = stream,
                    thumbnailUrl = thumb,
                    durationSeconds = if (index < 2) 730L else 180L + (index * 20L),
                    episodeNumber = (index + 1).toLong(),
                    active = true,
                    featured = index < 5,
                    rewardMinPoints = 5L,
                    rewardMaxPoints = 20L,
                )
            )
        }

        // Expand curated catalog across Doramas, Séries, Filmes, Novelinhas, YouTube, Netflix
        val extraPrefixes = listOf(
            "Dorama: Coração em Chamas",
            "Série: Horizonte Oculto",
            "Novelinha: Segredo de Família",
            "Filme: Resgate no Pacífico",
            "Dorama: Promessa de Outono",
            "Série: Império Digital",
            "Novelinha: O Retorno do CEO",
            "YouTube Originals: Aventuras Urbanas",
            "Netflix Hits: Mistério na Neve",
            "Filme: Corrida Pela Liberdade",
        )
        val extraCats = listOf("Doramas", "Séries", "Novelinhas", "Filmes", "Doramas", "Séries", "Novelinhas", "YouTube", "Netflix", "Filmes")
        val extraPlats = listOf("Streaming", "Netflix", "Streaming", "YouTube", "Netflix", "Streaming", "YouTube", "YouTube", "Netflix", "Streaming")

        for (i in 0 until 44) {
            val pIdx = i % extraPrefixes.size
            val ep = (i / extraPrefixes.size) + 1
            val stream = sampleVideoStreams[(i + 2) % sampleVideoStreams.size]
            val thumb = coverThumbnails[(i + 3) % coverThumbnails.size]
            list.add(
                VideoItem(
                    id = "curated_ext_${i + 1}",
                    title = "${extraPrefixes[pIdx]} • Ep $ep",
                    category = extraCats[pIdx],
                    platform = extraPlats[pIdx],
                    videoUrl = stream,
                    thumbnailUrl = thumb,
                    durationSeconds = 95L + (i % 6) * 35L,
                    episodeNumber = ep.toLong(),
                    active = i != 43, // 1 episode shown as syncing to demonstrate admin activation status
                    featured = i < 2,
                    rewardMinPoints = 1L,
                    rewardMaxPoints = 20L,
                )
            )
        }

        // Offerwall partner video ads ("Parede de Ofertas" 1–20 pts)
        val partnerAds = listOf(
            "Anúncio Parceiro: Pix Instantâneo Bank",
            "Anúncio Parceiro: Super Mercado Ofertas",
            "Anúncio Parceiro: Streaming Plus 4K",
            "Anúncio Parceiro: Game Boost Turbo",
            "Anúncio Parceiro: Viagem Club Brasil",
            "Anúncio Parceiro: Moda Express 2027",
        )
        partnerAds.forEachIndexed { idx, adTitle ->
            list.add(
                VideoItem(
                    id = "ad_offer_${idx + 1}",
                    title = adTitle,
                    category = "Anúncios",
                    platform = "Parceiro",
                    videoUrl = sampleVideoStreams[(idx + 4) % sampleVideoStreams.size],
                    thumbnailUrl = coverThumbnails[(idx + 4) % coverThumbnails.size],
                    durationSeconds = 15L + (idx % 3) * 5L,
                    episodeNumber = (idx + 1).toLong(),
                    active = true,
                    featured = false,
                    rewardMinPoints = 1L,
                    rewardMaxPoints = 20L,
                )
            )
        }

        list
    }

    val defaultRaffle = Raffle(
        id = "raffle_main",
        title = "Mega Sorteio Drama Pix 2027",
        prizeDescription = "R$ 100,00 direto via PIX ao vivo",
        prizeType = "REAIS",
        prizeValue = 100.0,
        drawDateLabel = "Hoje às 21:00 • Ao Vivo",
        active = true,
        liveNow = true,
        winnerName = "",
        winnerUserId = "",
    )
}

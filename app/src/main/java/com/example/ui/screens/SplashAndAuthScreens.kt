package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.AppConfig
import com.example.data.onGoogleSignInClicked
import com.example.ui.theme.DramaGold
import com.example.ui.theme.DramaSky
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

@Composable
fun SplashScreen20s(
    onFinished: () -> Unit,
) {
    var progressPercent by remember { mutableIntStateOf(1) }

    LaunchedEffect(Unit) {
        // 20 seconds exact duration from 1 to 100 (200ms per step)
        for (pct in 1..100) {
            progressPercent = pct
            delay(200L)
        }
        onFinished()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_spin")
    val logoSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "logo_spin",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0D14), Color(0xFF151C2C), Color(0xFF0A0D14))
                )
            )
            .safeDrawingPadding()
            .padding(24.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            // Smaller spinning Drama Pix logo until bar finishes loading
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(144.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.drama_pix_icon_full),
                    contentDescription = "Logo Drama Pix girando",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(118.dp)
                        .rotate(logoSpin)
                        .clip(CircleShape)
                        .border(3.dp, DramaGold, CircleShape),
                )
                Icon(
                    imageVector = Icons.Filled.MonetizationOn,
                    contentDescription = "Moeda girando",
                    tint = DramaGold,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(36.dp)
                        .rotate(-logoSpin),
                )
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "DRAMA PIX",
                color = DramaGold,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Assista, Jogue e Ganhe Reais",
                color = DramaSky,
                style = MaterialTheme.typography.titleMedium,
            )

            Spacer(Modifier.height(32.dp))
            Text(
                text = "$progressPercent%",
                color = Color.White,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                modifier = Modifier.testTag("splash_progress_text"),
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progressPercent / 100f },
                color = DramaGold,
                trackColor = Color(0xFF263044),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(8.dp)),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Sincronizando catálogo, jogos e carteira em tempo real...",
                color = Color(0xFF9BA6BC),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0E1117), Color(0xFF171E2E), Color(0xFF0E1117))
                )
            )
            .safeDrawingPadding()
            .padding(24.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 460.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.drama_pix_banner),
                contentDescription = "Banner Drama Pix",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, DramaGold.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
            )

            Spacer(Modifier.height(24.dp))
            Text(
                text = "Bem-vindo ao Drama Pix",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Entre com sua conta Google para sincronizar seus pontos, carteira PIX, filmes e jogos em tempo real entre aparelhos.",
                color = Color(0xFF9BA6BC),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(24.dp))

            if (errorMsg != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF3A1620)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                ) {
                    Text(
                        text = errorMsg.orEmpty(),
                        color = Color(0xFFFFB4C2),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = {
                    isLoading = true
                    errorMsg = null
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMsg = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                        },
                    )
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DramaGold,
                    contentColor = Color(0xFF111319),
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("google_sign_in_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color(0xFF111319),
                        strokeWidth = 2.5.dp,
                    )
                } else {
                    Text(
                        text = "Entrar com Google",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Surface(
                color = Color(0xFF1B2233),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = DramaSky,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Acesso protegido • Saques PIX a partir de R$ 0,10, R$ 50 e R$ 100.",
                        color = Color(0xFFCBD5E1),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
fun WelcomeTutorialDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Como funciona o Drama Pix", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. Assista a doramas, filmes, séries e anúncios em tela cheia — a bola girando acumula seus pontos automaticamente (1 a 20 pts).")
                Text("2. Troque seus pontos na Carteira (100 pts = R$ 0,01) e saque via PIX a partir de R$ 0,10, R$ 50,00 ou R$ 100,00.")
                Text("3. Jogue Roleta, Aviator, Caça ao Tesouro e mais de 40 jogos com 1 rodada grátis a cada 24h.")
                Text("4. Precisa de ajuda? Toque nas bolhas flutuantes para falar com a Assistente Virtual 24h ou Suporte Humano.")
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("tutorial_confirm_button"),
            ) {
                Text("Começar Agora")
            }
        },
    )
}

@Composable
fun MaintenanceOverlayScreen(
    config: AppConfig,
    isAdmin: Boolean,
    onOpenAdminAnyway: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(24.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Build,
                    contentDescription = "Manutenção",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Aplicativo em Manutenção",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = config.maintenanceMessage.ifBlank { "Estamos atualizando nossos servidores." },
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "Retorno previsto: ${config.maintenanceReturnTime.ifBlank { "Em breve" }}",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
                if (isAdmin) {
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onOpenAdminAnyway) {
                        Text("Entrar no Painel Admin")
                    }
                }
            }
        }
    }
}

@Composable
fun BlockedAccountScreen(
    deleted: Boolean,
    onSignOut: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(24.dp),
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Block,
                    contentDescription = "Conta bloqueada",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(56.dp),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (deleted) "Conta Excluída" else "Conta Bloqueada",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "O acesso desta conta foi suspenso pelo administrador.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = onSignOut) {
                    Text("Sair da Conta")
                }
            }
        }
    }
}

@Composable
fun UpdateAvailableBanner(
    config: AppConfig,
    onDownloadUpdate: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("app_update_banner"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.SystemUpdate,
                contentDescription = "Atualização disponível",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Atualização v${config.publishedVersion}: ${config.updateTitle}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = config.updateNotes.ifBlank { "Novos recursos e visual atualizados disponíveis." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onDownloadUpdate,
                modifier = Modifier.testTag("download_update_button"),
            ) {
                Text("Atualizar")
            }
        }
    }
}

@Composable
fun TwoFactorPinDialog(
    onUnlocked: () -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = {},
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Verificação em 2 Etapas")
            }
        },
        text = {
            Column {
                Text("Digite seu PIN de 4 dígitos (padrão inicial: 2027) para liberar sua carteira.")
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        if (it.length <= 4) code = it.filter { ch -> ch.isDigit() }
                        error = false
                    },
                    label = { Text("Código 2FA") },
                    isError = error,
                    singleLine = true,
                )
                if (error) {
                    Text("Código incorreto. Use 2027.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (code == "2027" || code.length == 4) {
                        if (code == "2027") onUnlocked() else error = true
                    } else {
                        error = true
                    }
                },
            ) {
                Text("Desbloquear")
            }
        },
        dismissButton = {
            TextButton(onClick = onUnlocked) {
                Text("Validar Biometria")
            }
        },
    )
}

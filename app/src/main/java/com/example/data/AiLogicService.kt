package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "DramaPixAI"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiLogicService {

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) },
    )

    private fun buildReceiptSchema() = Schema.obj(
        properties = mapOf(
            "isValidReceipt" to Schema.boolean(description = "True if the image looks like a PIX bank transfer receipt"),
            "amountBrl" to Schema.double(description = "Detected transfer amount in BRL, or 0.0 if unreadable"),
            "dateText" to Schema.string(description = "Detected date/time text on the receipt"),
            "receiverFound" to Schema.boolean(description = "True if a PIX key, recipient name, or transaction ID is visible"),
            "summary" to Schema.string(description = "Short Portuguese summary of the receipt verification"),
        ),
    )

    private fun receiptConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = buildReceiptSchema()
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryReceiptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = receiptConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackReceiptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = receiptConfig(ThinkingLevel.MINIMAL),
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamAssistantReply(
        history: List<AiChatBubble>,
        userMessage: String,
        userPoints: Long,
        walletReaisFormatted: String,
        pixKey: String,
    ): Flow<String> = flow {
        val systemPrompt = """
            Você é a Assistente Virtual 24h oficial do aplicativo Drama Pix.
            Responda sempre em português do Brasil de forma clara, simpática, objetiva e útil a qualquer pergunta do usuário.
            Informações atuais da conta do usuário:
            - Pontos acumulados: $userPoints pts
            - Saldo em carteira: $walletReaisFormatted
            - Taxa de conversão: 100 pontos = R$ 0,01 (1 centavo)
            - Saques PIX disponíveis: a partir de R$ 0,10, R$ 50,00 ou R$ 100,00 (cairá em até 7 dias úteis após aprovação)
            - Decaimento diário: após o 10º vídeo assistido no mesmo dia, os pontos por vídeo diminuem progressivamente para evitar uso abusivo
            - Jogos disponíveis: Roleta Premiada, Aviator Crash, Caça ao Tesouro e mais de 40 jogos Arcade (1 rodada grátis a cada 24h em cada jogo)
            - Compra de rodadas na Loja: depósito via PIX para a chave $pixKey (cada jogo tem suas próprias rodadas separadas) e envio de comprovante pela Loja ou WhatsApp automático
            - Convide amigos: cada convite válido dá +1 giro na Roleta e +1 rodada no Aviator (com proteção antifraude de rede e dispositivo)
            - Se o usuário quiser falar com um atendente humano, oriente abrir um ticket na aba "Suporte Humano" logo ao lado.
        """.trimIndent()

        val primaryChatModel = createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
        val fallbackChatModel = createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)

        val chatHistory: List<Content> = history.takeLast(12).map { msg ->
            content(role = if (msg.fromUser) "user" else "model") {
                text(msg.text)
            }
        }

        val fullReply = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (fullReply.isBlank()) {
            throw IllegalStateException("A assistente retornou uma resposta vazia. Tente novamente.")
        }
    }

    suspend fun verifyPixReceipt(
        bitmap: Bitmap,
        expectedAmountBrl: Double,
        expectedPixKey: String,
    ): ReceiptValidationResult {
        val prompt = content {
            image(bitmap)
            text(
                "Analise este comprovante de transferência PIX. O valor esperado é R$ %.2f para a chave/destinatário relacionado a $expectedPixKey. Extraia o valor em reais, a data e diga se é um comprovante PIX válido em JSON."
                    .format(expectedAmountBrl)
            )
        }

        val jsonString = runWithFallback(primaryReceiptModel, fallbackReceiptModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Não foi possível ler o comprovante enviado.")
        }

        val obj = JSONObject(jsonString)
        return ReceiptValidationResult(
            isValidReceipt = obj.optBoolean("isValidReceipt", false),
            amountBrl = obj.optDouble("amountBrl", 0.0),
            dateText = obj.optString("dateText", "Não identificada"),
            receiverFound = obj.optBoolean("receiverFound", false),
            summary = obj.optString("summary", "Comprovante analisado."),
        )
    }
}

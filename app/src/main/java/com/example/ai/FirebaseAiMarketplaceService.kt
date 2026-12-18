package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ai.AiAnalyticsInsight
import com.example.data.ai.AiClarificationMessage
import com.example.data.ai.AiProblemClassification
import com.example.data.analytics.DashboardAnalyticsSummary
import com.example.data.monetization.SubscriptionPlan
import com.example.data.remote.ServiceCatalog
import com.example.data.remote.ServiceCategory
import com.example.data.remote.ServiceListing
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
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
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Locale

private const val TAG = "FirebaseAiMarketplace"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_INLINE_IMAGE_BYTES = 18 * 1024 * 1024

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
    "deadline exceeded"
)

class FirebaseAiMarketplaceService {

    private val clientProblemSchema = Schema.obj(
        properties = mapOf(
            "replyText" to Schema.string(description = "Полезен и учтив отговор на български език."),
            "category" to Schema.enumeration(
                values = ServiceCategory.entries.map { it.name },
                description = "Точното име на категорията от платформата УслугиБГ."
            ),
            "subcategory" to Schema.string(description = "Най-подходяща подкатегория на български."),
            "clarifyingQuestions" to Schema.array(
                items = Schema.string(),
                description = "От 0 до 3 кратки уточняващи въпроса, ако проблемът има нужда от детайли."
            ),
            "readyForMatching" to Schema.boolean(
                description = "true, ако описанието е достатъчно ясно за подбор на майстори/специалисти."
            ),
            "urgencyHint" to Schema.string(description = "Кратък съвет за спешност или безопасност.")
        ),
        optionalProperties = listOf("urgencyHint")
    )

    private val clientSystemInstruction = content {
        text(
            buildString {
                appendLine("Ти си интелигентният клиентски асистент на българската платформа за услуги УслугиБГ.")
                appendLine("Отговаряй САМО на естествен, ясен и професионален български език.")
                appendLine("Разпознавай проблема на клиента от текста и/или снимката, класифицирай го в най-точната категория и подкатегория от каталога.")
                appendLine("ВАЖНО: Никога не давай ветеринарни медицински диагнози или лечение за домашни любимци (PETS е само за разхождане, гледане, груминг, къпане и грижа).")
                appendLine("НИКОГА не измисляй майстори, цени на конкретни профили или рейтинги — изборът на реални специалисти се прави от системата по базата данни.")
                appendLine("Налични категории и подкатегории:")
                ServiceCategory.entries.forEach { cat ->
                    val subs = ServiceCatalog.subcategoriesFor(cat).take(12).joinToString(", ")
                    appendLine("- ${cat.name} (${cat.displayName}): $subs")
                }
            }
        )
    }

    private fun createClientModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            systemInstruction = clientSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = clientProblemSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryClientModel by lazy {
        createClientModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackClientModel by lazy {
        createClientModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val analystSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Кратко заглавие с основния извод."),
            "summary" to Schema.string(description = "Анализ на реалното представяне на български без измислени числа."),
            "actionItems" to Schema.array(
                items = Schema.string(),
                description = "До 4 конкретни стъпки за подобряване на запитванията, цените или офертите."
            )
        )
    )

    private val analystSystemInstruction = content {
        text(
            "Ти си бизнес анализатор в УслугиБГ. Анализирай САМО подадените реални данни на български език. " +
                "Ако стойностите са 0 или липсват данни, кажи го честно и предложи практични стъпки за старт. " +
                "Не измисляй метрики, числа или прогнози."
        )
    }

    private fun createAnalystModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            systemInstruction = analystSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = analystSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryAnalystModel by lazy {
        createAnalystModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackAnalystModel by lazy {
        createAnalystModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun analyzeClientProblem(
        problemText: String,
        bitmap: Bitmap?,
        history: List<AiClarificationMessage>
    ): Result<AiProblemClassification> {
        return try {
            val safeBitmap = bitmap?.let(::ensureWithinInlineLimit)
            val historySummary = history.takeLast(6).joinToString("\n") { msg ->
                val who = if (msg.fromUser) "Клиент" else "Асистент"
                "$who: ${msg.text}"
            }
            val promptContent = content {
                if (safeBitmap != null) {
                    image(safeBitmap)
                }
                text(
                    buildString {
                        if (historySummary.isNotBlank()) {
                            appendLine("История на разговора:")
                            appendLine(historySummary)
                            appendLine()
                        }
                        appendLine("Ново запитване от клиента:")
                        appendLine(problemText.ifBlank { "Анализирай прикачената снимка и опиши каква услуга е необходима." })
                    }
                )
            }

            val jsonString = runWithFallback(primaryClientModel, fallbackClientModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI моделът върна празен отговор."))
            }

            val json = JSONObject(jsonString)
            val category = ServiceCategory.fromKey(json.optString("category", ServiceCategory.OTHER.name))
            val subcategory = json.optString("subcategory", "").trim()
            val replyText = json.optString("replyText", "").trim()
                .ifBlank { "Разпознахме категория „${category.displayName}“." }
            val questionsJson = json.optJSONArray("clarifyingQuestions")
            val questions = if (questionsJson != null) {
                (0 until questionsJson.length())
                    .mapNotNull { idx -> questionsJson.optString(idx).trim().takeIf { it.isNotEmpty() } }
                    .take(3)
            } else {
                emptyList()
            }
            val readyForMatching = json.optBoolean("readyForMatching", true)
            val urgencyHint = json.optString("urgencyHint", "").trim()

            Result.success(
                AiProblemClassification(
                    replyText = replyText,
                    category = category,
                    subcategory = subcategory,
                    clarifyingQuestions = questions,
                    readyForMatching = readyForMatching,
                    urgencyHint = urgencyHint
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Client AI analysis timed out", e)
            Result.failure(IllegalStateException("Заявката към AI отне твърде дълго време. Опитайте отново.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Client AI analysis failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Грешка при AI анализа.", e))
        }
    }

    suspend fun analyzePromotionPerformance(
        plan: SubscriptionPlan,
        summary: DashboardAnalyticsSummary,
        listings: List<ServiceListing>
    ): Result<AiAnalyticsInsight> {
        return try {
            val ctrText = summary.ctrPercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "няма данни"
            val convText = summary.inquiryConversionPercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "няма данни"
            val offerText = summary.offerAcceptancePercent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "няма данни"

            val listingDetails = summary.listingBreakdown.take(10).joinToString("\n") { item ->
                "- ${item.listingTitle} (${item.category}): импресии=${item.impressions}, отваряния=${item.views}, " +
                    "кликове за контакт=${item.contactClicks}, запитвания=${item.inquiriesTotal}, завършени=${item.completedOrders}"
            }

            val campaignDetails = summary.campaignBreakdown.take(8).joinToString("\n") { camp ->
                "- Кампания „${camp.listingTitle}“ (${camp.packageLabel}, ${camp.status.displayName}): " +
                    "импресии=${camp.impressions}, отваряния=${camp.views}, запитвания=${camp.inquiries}"
            }

            val prompt = buildString {
                appendLine("Абонаментен план: ${plan.displayName} (${plan.priceDisplay})")
                appendLine("Период: ${summary.range.label}")
                appendLine("Общи реални метрики:")
                appendLine("- Импресии: ${summary.impressions}")
                appendLine("- Посещения на профил: ${summary.profileVisits}")
                appendLine("- Отваряния на обяви: ${summary.listingViews}")
                appendLine("- CTR (импресии -> отваряния): $ctrText")
                appendLine("- Натискания за контакт: ${summary.contactClicks}")
                appendLine("- Започнати чатове: ${summary.messagesStarted}")
                appendLine("- Запитвания за услуга: ${summary.serviceRequests}")
                appendLine("- Конверсия към запитвания: $convText")
                appendLine("- Изпратени оферти: ${summary.offersSubmitted}, приети: ${summary.offersAccepted} ($offerText)")
                appendLine("- Завършени поръчки: ${summary.completedOrders}")
                appendLine("- Активни обяви: ${listings.size}")
                if (listingDetails.isNotBlank()) {
                    appendLine("Обяви:")
                    appendLine(listingDetails)
                }
                if (campaignDetails.isNotBlank()) {
                    appendLine("Рекламни кампании:")
                    appendLine(campaignDetails)
                }
                appendLine("Дай конкретни и честни препоръки според плана ${plan.displayName} (без измислени числа).")
            }

            val jsonString = runWithFallback(primaryAnalystModel, fallbackAnalystModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("AI анализаторът върна празен отговор."))
            }

            val json = JSONObject(jsonString)
            val headline = json.optString("headline", "AI анализ на представянето").trim()
            val summaryText = json.optString("summary", "").trim()
            val actionsJson = json.optJSONArray("actionItems")
            val actions = if (actionsJson != null) {
                (0 until actionsJson.length())
                    .mapNotNull { idx -> actionsJson.optString(idx).trim().takeIf { it.isNotEmpty() } }
                    .take(4)
            } else {
                emptyList()
            }

            Result.success(
                AiAnalyticsInsight(
                    headline = headline,
                    summary = summaryText,
                    actionItems = actions
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI promotion analysis timed out", e)
            Result.failure(IllegalStateException("AI анализът отне твърде дълго време. Опитайте отново.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI promotion analysis failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Грешка при AI анализа.", e))
        }
    }

    private fun ensureWithinInlineLimit(bitmap: Bitmap): Bitmap {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, stream)
        if (stream.size() <= MAX_INLINE_IMAGE_BYTES) return bitmap
        val maxSide = 1280f
        val scale = (maxSide / maxOf(bitmap.width, bitmap.height)).coerceAtMost(1f)
        val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }
}

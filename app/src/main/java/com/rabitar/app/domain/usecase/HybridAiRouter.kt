package com.rabitar.app.domain.usecase

import kotlin.coroutines.cancellation.CancellationException

enum class AiProviderTier {
    LOCAL_RUBRIC,
    FREE_GEMINI_FLASH,
    PAID_FALLBACK
}

enum class AiTaskType {
    JOB_MATCH_SCORE,
    CHAT_SIMPLE,
    CHAT_COMPLEX,
    CV_CRITIQUE,
    OUTREACH_DRAFT
}

data class AiRoutingConfig(
    val isOnline: Boolean,
    val freeGeminiApiKey: String,
    val paidFallbackApiKey: String = "",
    val preferLocal: Boolean = false,
    val allowPaidFallback: Boolean = false
)

data class AiRouteDecision(
    val primaryTier: AiProviderTier,
    val fallbackOrder: List<AiProviderTier>,
    val reason: String
)

data class AiRequest(
    val taskType: AiTaskType,
    val prompt: String,
    val untrustedJobContext: String = ""
)

data class AiRouterResult(
    val text: String,
    val providerUsed: AiProviderTier,
    val usedFallback: Boolean,
    val attempts: List<AiProviderTier>,
    val sanitizedContext: String
)

fun interface RemoteModelClient {
    suspend fun generate(prompt: String, sanitizedContext: String): Result<String>
}

object NoOpPaidModelClient : RemoteModelClient {
    override suspend fun generate(prompt: String, sanitizedContext: String): Result<String> {
        return Result.failure(IllegalStateException("PAID_PROVIDER_NOT_CONFIGURED"))
    }
}

private object NoOpFreeModelClient : RemoteModelClient {
    override suspend fun generate(prompt: String, sanitizedContext: String): Result<String> {
        return Result.failure(IllegalStateException("FREE_PROVIDER_NOT_CONFIGURED"))
    }
}

class HybridAiRouter(
    private val freeGeminiClient: RemoteModelClient = NoOpFreeModelClient,
    private val paidFallbackClient: RemoteModelClient = NoOpPaidModelClient
) {

    fun decideRoute(taskType: AiTaskType, config: AiRoutingConfig): AiRouteDecision {
        if (taskType == AiTaskType.JOB_MATCH_SCORE) {
            return AiRouteDecision(
                primaryTier = AiProviderTier.LOCAL_RUBRIC,
                fallbackOrder = emptyList(),
                reason = "deterministic_local_rubric"
            )
        }
        if (!config.isOnline) {
            return AiRouteDecision(
                primaryTier = AiProviderTier.LOCAL_RUBRIC,
                fallbackOrder = emptyList(),
                reason = "offline"
            )
        }
        if (config.preferLocal) {
            return AiRouteDecision(
                primaryTier = AiProviderTier.LOCAL_RUBRIC,
                fallbackOrder = emptyList(),
                reason = "prefer_local"
            )
        }

        val hasFreeKey = config.freeGeminiApiKey.isNotBlank()
        val canUsePaid = config.allowPaidFallback && config.paidFallbackApiKey.isNotBlank()

        if (hasFreeKey) {
            val fallbacks = mutableListOf<AiProviderTier>()
            val reason = if (canUsePaid && taskType in PAID_ELIGIBLE_TASKS) {
                fallbacks.add(AiProviderTier.PAID_FALLBACK)
                "free_primary_with_paid_fallback"
            } else {
                "free_primary_local_fallback"
            }
            fallbacks.add(AiProviderTier.LOCAL_RUBRIC)
            return AiRouteDecision(
                primaryTier = AiProviderTier.FREE_GEMINI_FLASH,
                fallbackOrder = fallbacks,
                reason = reason
            )
        }

        if (canUsePaid) {
            return AiRouteDecision(
                primaryTier = AiProviderTier.PAID_FALLBACK,
                fallbackOrder = listOf(AiProviderTier.LOCAL_RUBRIC),
                reason = "paid_fallback_no_free_key"
            )
        }

        return AiRouteDecision(
            primaryTier = AiProviderTier.LOCAL_RUBRIC,
            fallbackOrder = emptyList(),
            reason = "api_key_missing"
        )
    }

    suspend fun execute(
        request: AiRequest,
        config: AiRoutingConfig,
        localFallback: () -> String
    ): AiRouterResult {
        val sanitizedContext = MatchJobUseCase.sanitizeJobText(request.untrustedJobContext)
        val sanitizedPrompt = request.prompt.trim()
        val decision = decideRoute(request.taskType, config)
        val tierSequence = (listOf(decision.primaryTier) + decision.fallbackOrder).distinct()
        val attempts = mutableListOf<AiProviderTier>()

        for (tier in tierSequence) {
            when (tier) {
                AiProviderTier.FREE_GEMINI_FLASH -> {
                    if (config.freeGeminiApiKey.isBlank()) continue
                    attempts.add(tier)
                    val result = invokeClient(freeGeminiClient, sanitizedPrompt, sanitizedContext)
                    val text = result.getOrNull()?.trim().orEmpty()
                    if (result.isSuccess && text.isNotEmpty()) {
                        return AiRouterResult(
                            text = text,
                            providerUsed = tier,
                            usedFallback = attempts.size > 1,
                            attempts = attempts.toList(),
                            sanitizedContext = sanitizedContext
                        )
                    }
                }

                AiProviderTier.PAID_FALLBACK -> {
                    if (!config.allowPaidFallback || config.paidFallbackApiKey.isBlank()) continue
                    attempts.add(tier)
                    val result = invokeClient(paidFallbackClient, sanitizedPrompt, sanitizedContext)
                    val text = result.getOrNull()?.trim().orEmpty()
                    if (result.isSuccess && text.isNotEmpty()) {
                        return AiRouterResult(
                            text = text,
                            providerUsed = tier,
                            usedFallback = attempts.size > 1,
                            attempts = attempts.toList(),
                            sanitizedContext = sanitizedContext
                        )
                    }
                }

                AiProviderTier.LOCAL_RUBRIC -> {
                    attempts.add(tier)
                    return AiRouterResult(
                        text = localFallback(),
                        providerUsed = AiProviderTier.LOCAL_RUBRIC,
                        usedFallback = attempts.size > 1,
                        attempts = attempts.toList(),
                        sanitizedContext = sanitizedContext
                    )
                }
            }
        }

        attempts.add(AiProviderTier.LOCAL_RUBRIC)
        return AiRouterResult(
            text = localFallback(),
            providerUsed = AiProviderTier.LOCAL_RUBRIC,
            usedFallback = attempts.size > 1,
            attempts = attempts.toList(),
            sanitizedContext = sanitizedContext
        )
    }

    private suspend fun invokeClient(
        client: RemoteModelClient,
        prompt: String,
        sanitizedContext: String
    ): Result<String> {
        return try {
            client.generate(prompt, sanitizedContext)
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    companion object {
        private val PAID_ELIGIBLE_TASKS = setOf(
            AiTaskType.CHAT_COMPLEX,
            AiTaskType.CV_CRITIQUE,
            AiTaskType.OUTREACH_DRAFT
        )
    }
}

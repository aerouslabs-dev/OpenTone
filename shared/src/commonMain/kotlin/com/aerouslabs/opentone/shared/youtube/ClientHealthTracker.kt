package com.aerouslabs.opentone.shared.youtube

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min

/** Failure taxonomy adapted from Meld's client health tracker. */
enum class ClientFailureKind {
    PLAYABILITY,
    PLAYER_REQUEST,
    HTTP_403,
    NETWORK,
    OTHER,
}

data class ClientHealth(
    val successes: Int = 0,
    val failures: Int = 0,
    val consecutiveFailures: Int = 0,
    val lastFailure: ClientFailureKind? = null,
    val lastFailureAtMs: Long? = null,
    val cooldownUntilMs: Long? = null,
)

/**
 * Tracks per-client YouTube stream resolution health, consecutive failures, and adaptive cooldowns.
 * Adapted from Meld (`ClientHealthTracker`) so repeatedly refused clients/formats step aside fast.
 */
class ClientHealthTracker(
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    private val healthByClient = ConcurrentHashMap<String, ClientHealth>()

    fun health(clientId: String, scope: String? = null): ClientHealth =
        healthByClient[key(clientId, scope)] ?: ClientHealth()

    fun scoreAdjustment(clientId: String, scope: String? = null): Int =
        adjustment(health(clientId)) + (scope?.let { adjustment(health(clientId, it)) } ?: 0)

    fun isInCooldown(clientId: String, scope: String? = null): Boolean {
        val now = nowMs()
        val globalCd = healthByClient[key(clientId, null)]?.cooldownUntilMs ?: 0L
        val scopedCd = scope?.let { healthByClient[key(clientId, it)]?.cooldownUntilMs ?: 0L } ?: 0L
        return globalCd > now || scopedCd > now
    }

    fun recordSuccess(clientId: String, scope: String? = null) {
        updateKey(key(clientId, null)) { prev ->
            prev.copy(
                successes = (prev.successes + 1).coerceAtMost(MAX_SUCCESS_COUNT),
                consecutiveFailures = 0,
                cooldownUntilMs = null,
            )
        }
        if (!scope.isNullOrBlank()) {
            updateKey(key(clientId, scope)) { prev ->
                prev.copy(
                    successes = (prev.successes + 1).coerceAtMost(MAX_SUCCESS_COUNT),
                    consecutiveFailures = 0,
                    cooldownUntilMs = null,
                )
            }
        }
    }

    fun recordFailure(
        clientId: String,
        kind: ClientFailureKind,
        scope: String? = null,
    ) {
        val now = nowMs()
        applyFailure(key(clientId, null), kind, now, isGlobal = true)
        if (!scope.isNullOrBlank()) {
            applyFailure(key(clientId, scope), kind, now, isGlobal = false)
        }
    }

    fun reset(scope: String? = null) {
        if (scope == null) {
            healthByClient.clear()
        } else {
            val suffix = "|$scope"
            healthByClient.keys.removeAll { it.endsWith(suffix) }
        }
    }

    private fun applyFailure(
        key: String,
        kind: ClientFailureKind,
        now: Long,
        isGlobal: Boolean,
    ) {
        updateKey(key) { prev ->
            val streak = prev.consecutiveFailures + 1
            val cooldownMs = when (kind) {
                ClientFailureKind.HTTP_403 -> if (isGlobal && streak >= 2) 45_000L else 20_000L
                ClientFailureKind.PLAYABILITY -> if (streak >= 2) 60_000L else 15_000L
                ClientFailureKind.PLAYER_REQUEST -> if (streak >= 2) 30_000L else 10_000L
                ClientFailureKind.NETWORK -> if (streak >= 3) 12_000L else 0L
                ClientFailureKind.OTHER -> if (streak >= 3) 15_000L else 0L
            }
            prev.copy(
                failures = prev.failures + 1,
                consecutiveFailures = streak,
                lastFailure = kind,
                lastFailureAtMs = now,
                cooldownUntilMs = if (cooldownMs > 0L) now + cooldownMs else prev.cooldownUntilMs,
            )
        }
    }

    private inline fun updateKey(key: String, crossinline transform: (ClientHealth) -> ClientHealth) {
        healthByClient.compute(key) { _, current -> transform(current ?: ClientHealth()) }
    }

    private fun adjustment(h: ClientHealth): Int {
        val bonus = min(h.successes, MAX_SUCCESS_BONUS_COUNT) * SUCCESS_BONUS
        val penalty = min(h.consecutiveFailures, MAX_CONSECUTIVE_FAILURES) * FAILURE_PENALTY
        val cdPenalty = if ((h.cooldownUntilMs ?: 0L) > nowMs()) COOLDOWN_PENALTY else 0
        return bonus - penalty - cdPenalty
    }

    private fun key(clientId: String, scope: String?): String =
        if (scope.isNullOrBlank()) clientId else "$clientId|$scope"

    private companion object {
        const val SUCCESS_BONUS = 20
        const val FAILURE_PENALTY = 45
        const val COOLDOWN_PENALTY = 250
        const val MAX_SUCCESS_BONUS_COUNT = 10
        const val MAX_CONSECUTIVE_FAILURES = 6
        const val MAX_SUCCESS_COUNT = 1_000
    }
}

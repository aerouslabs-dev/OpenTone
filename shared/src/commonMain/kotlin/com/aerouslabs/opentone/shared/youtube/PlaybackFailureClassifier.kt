package com.aerouslabs.opentone.shared.youtube

/**
 * Classifies playback and stream loading failures so Meld range streaming and ExoPlayer recovery
 * choose between in-place HTTP 403 URL renewal, client re-resolution, and clean backoff.
 */
enum class PlaybackFailureCategory {
    URL_EXPIRED_403,
    NOT_FOUND_404,
    NETWORK_TRANSIENT,
    UNSUPPORTED_FORMAT,
    PLAYER_ILLEGAL_STATE,
    UNKNOWN,
}

object PlaybackFailureClassifier {
    fun classifyHttpStatus(code: Int?): PlaybackFailureCategory = when (code) {
        403, 401, 410 -> PlaybackFailureCategory.URL_EXPIRED_403
        404 -> PlaybackFailureCategory.NOT_FOUND_404
        408, 429, in 500..599 -> PlaybackFailureCategory.NETWORK_TRANSIENT
        else -> PlaybackFailureCategory.UNKNOWN
    }

    fun classifyThrowable(error: Throwable?): PlaybackFailureCategory {
        var cursor: Throwable? = error
        var depth = 0
        while (cursor != null && depth++ < 8) {
            when (cursor) {
                is IllegalStateException -> return PlaybackFailureCategory.PLAYER_ILLEGAL_STATE
            }
            val msg = cursor.message?.lowercase().orEmpty()
            when {
                "403" in msg || "forbidden" in msg || "expired" in msg ->
                    return PlaybackFailureCategory.URL_EXPIRED_403
                "404" in msg ->
                    return PlaybackFailureCategory.NOT_FOUND_404
                "timeout" in msg || "reset" in msg || "broken pipe" in msg ||
                    "unable to connect" in msg || "unknownhost" in msg || "eof" in msg ->
                    return PlaybackFailureCategory.NETWORK_TRANSIENT
                "unrecognizedinputformat" in msg || "decoder" in msg ->
                    return PlaybackFailureCategory.UNSUPPORTED_FORMAT
            }
            cursor = cursor.cause
        }
        return PlaybackFailureCategory.UNKNOWN
    }

    fun isRecoverable(category: PlaybackFailureCategory): Boolean =
        category == PlaybackFailureCategory.URL_EXPIRED_403 ||
            category == PlaybackFailureCategory.NETWORK_TRANSIENT ||
            category == PlaybackFailureCategory.PLAYER_ILLEGAL_STATE
}

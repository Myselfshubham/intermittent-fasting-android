package com.arcfuel.fasting.domain

enum class FastTimeError { START_IN_FUTURE, END_IN_FUTURE, END_BEFORE_START }

/** Times can be typed in by hand, so a fast may start in the past but never in the future, and must end after it starts. */
object FastTimeRules {

    fun validate(startedAtMillis: Long, endedAtMillis: Long?, nowMillis: Long): FastTimeError? = when {
        startedAtMillis > nowMillis -> FastTimeError.START_IN_FUTURE
        endedAtMillis == null -> null
        endedAtMillis > nowMillis -> FastTimeError.END_IN_FUTURE
        endedAtMillis < startedAtMillis -> FastTimeError.END_BEFORE_START
        else -> null
    }
}

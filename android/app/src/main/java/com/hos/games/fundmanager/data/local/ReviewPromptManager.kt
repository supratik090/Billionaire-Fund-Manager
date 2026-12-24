package com.hos.games.fundmanager.data.local

import android.content.Context
import java.time.LocalDate

/**
 * Tracks when to surface the in-app review modal:
 * - Surface after 5 turns played.
 * - If submitted, never ask again.
 * - If dismissed ("Not now"), ask at most once per day after 20 additional turns played.
 * - Never ask more than once per calendar day.
 */
class ReviewPromptManager(context: Context) {

    private val prefs = context.getSharedPreferences("fund_manager_review_prefs", Context.MODE_PRIVATE)

    fun onTurnCompleted() {
        if (isSubmitted()) return
        val total = prefs.getInt(KEY_TOTAL_TURNS, 0) + 1
        val editor = prefs.edit().putInt(KEY_TOTAL_TURNS, total)
        if (prefs.getBoolean(KEY_FIRST_PROMPT_SHOWN, false)) {
            val since = prefs.getInt(KEY_TURNS_SINCE_PROMPT, 0) + 1
            editor.putInt(KEY_TURNS_SINCE_PROMPT, since)
        }
        editor.apply()
    }

    fun shouldShowNow(): Boolean {
        if (isSubmitted()) return false
        val today = LocalDate.now().toEpochDay()
        val lastDay = prefs.getLong(KEY_LAST_PROMPT_DAY, -1L)
        if (lastDay == today) return false

        val firstShown = prefs.getBoolean(KEY_FIRST_PROMPT_SHOWN, false)
        return if (!firstShown) {
            prefs.getInt(KEY_TOTAL_TURNS, 0) >= 5
        } else {
            prefs.getInt(KEY_TURNS_SINCE_PROMPT, 0) >= 20 && lastDay < today
        }
    }

    fun markPromptShown() {
        val today = LocalDate.now().toEpochDay()
        prefs.edit()
            .putBoolean(KEY_FIRST_PROMPT_SHOWN, true)
            .putInt(KEY_TURNS_SINCE_PROMPT, 0)
            .putLong(KEY_LAST_PROMPT_DAY, today)
            .apply()
    }

    fun markSubmitted() {
        val today = LocalDate.now().toEpochDay()
        prefs.edit()
            .putBoolean(KEY_REVIEW_SUBMITTED, true)
            .putBoolean(KEY_FIRST_PROMPT_SHOWN, true)
            .putInt(KEY_TURNS_SINCE_PROMPT, 0)
            .putLong(KEY_LAST_PROMPT_DAY, today)
            .apply()
    }

    fun isSubmitted(): Boolean = prefs.getBoolean(KEY_REVIEW_SUBMITTED, false)

    private companion object {
        const val KEY_REVIEW_SUBMITTED = "review_submitted"
        const val KEY_FIRST_PROMPT_SHOWN = "first_prompt_shown"
        const val KEY_TOTAL_TURNS = "total_turns_played"
        const val KEY_TURNS_SINCE_PROMPT = "turns_since_last_prompt"
        const val KEY_LAST_PROMPT_DAY = "last_prompt_epoch_day"
    }
}

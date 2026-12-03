// Copyright 2023 Uwe Trottmann
// SPDX-License-Identifier: GPL-3.0-or-later

package com.battlelancer.seriesguide.history

import android.content.Context
import androidx.annotation.StringRes
import com.battlelancer.seriesguide.R
import com.battlelancer.seriesguide.SgApp
import com.battlelancer.seriesguide.traktapi.TraktUserHistory
import com.uwetrottmann.androidutils.GenericSimpleLoader
import com.uwetrottmann.trakt5.entities.HistoryEntry
import com.uwetrottmann.trakt5.entities.UserSlug
import com.uwetrottmann.trakt5.enums.HistoryType
import retrofit2.Call
import java.util.Calendar

/**
 * Loads the last few episodes watched on Trakt.
 */
open class TraktEpisodeHistoryLoader(context: Context) :
    GenericSimpleLoader<TraktEpisodeHistoryLoader.Result>(context) {

    data class HistoryItem(val headerTime: Long, val historyEntry: HistoryEntry)

    data class Result(
        val results: List<HistoryItem> = emptyList(),
        val emptyText: String
    )

    override fun loadInBackground(): Result {
        val history = when (val result = TraktUserHistory.load(context, action) { buildCall() }) {
            is TraktUserHistory.Result.Success -> result.entries
            is TraktUserHistory.Result.Failure -> {
                return Result(emptyText = result.getMessage(context))
            }
        }

        val calendar = Calendar.getInstance()
        return Result(
            history.mapNotNull { entry ->
                entry?.watched_at?.let {
                    HistoryItem(
                        calculateHeaderTime(calendar, it.toInstant().toEpochMilli()),
                        entry
                    )
                }
            },
            context.getString(emptyText)
        )
    }

    open val action: String
        get() = "get user episode history"

    @get:StringRes
    open val emptyText: Int
        get() = R.string.now_empty

    protected open fun buildCall(): Call<List<HistoryEntry?>?> {
        val traktUsers = SgApp.getServicesComponent(context).trakt().users()
        return traktUsers.history(
            UserSlug.ME,
            HistoryType.EPISODES,
            1,
            MAX_HISTORY_SIZE,
            null,
            null,
            null
        )
    }

    /**
     * Takes the action timestamp and "rounds" it down to shortly after midnight in the current
     * device time zone.
     */
    private fun calculateHeaderTime(calendar: Calendar, timestampMs: Long): Long {
        calendar.timeInMillis = timestampMs
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 1)
        return calendar.timeInMillis
    }

    companion object {
        const val MAX_HISTORY_SIZE = 50
    }
}

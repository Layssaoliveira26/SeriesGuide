// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: Copyright © 2026 Uwe Trottmann <uwe@uwetrottmann.com>

package com.battlelancer.seriesguide.tmdbapi

import com.uwetrottmann.tmdb2.entities.TmdbDate
import java.util.Calendar
import java.util.Date

/**
 * Builds [TmdbDate] values relative to the current time, for example for discover filters.
 */
object TmdbDates {

    /** The current date. */
    fun now(): TmdbDate = TmdbDate(Date())

    /**
     * The date [days] from now in the default time zone. Use a negative value for dates in the
     * past.
     */
    fun daysFromNow(days: Int): TmdbDate {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, days)
        return TmdbDate(calendar.time)
    }
}

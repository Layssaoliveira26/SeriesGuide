// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: Copyright © 2026 Uwe Trottmann <uwe@uwetrottmann.com>

package com.battlelancer.seriesguide.shows.search.discover

import android.content.Context
import com.uwetrottmann.tmdb2.Tmdb
import com.uwetrottmann.tmdb2.entities.TvShowResultsPage

/**
 * Loads shows of a TMDB discover list, like popular shows or shows with new episodes, in pages.
 *
 * The list is defined by [loadPage], so a new list does not require a new class.
 */
class DiscoverShowsDataSource(
    context: Context,
    tmdb: Tmdb,
    languageCode: String,
    override val action: String,
    private val loadPage: suspend (tmdb: Tmdb, language: String, page: Int) -> TvShowResultsPage?
) : BaseShowResultsDataSource(
    context,
    tmdb,
    languageCode
) {

    override suspend fun loadShows(
        tmdb: Tmdb,
        language: String,
        page: Int,
    ): TvShowResultsPage? = loadPage(tmdb, language, page)
}

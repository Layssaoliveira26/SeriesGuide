// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright 2024 Uwe Trottmann

package com.battlelancer.seriesguide.shows.search.discover

import android.content.Context
import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.battlelancer.seriesguide.R
import com.battlelancer.seriesguide.util.Errors
import com.battlelancer.seriesguide.util.ForwardPaging
import com.battlelancer.seriesguide.util.ServiceErrorMessages
import com.uwetrottmann.tmdb2.Tmdb
import com.uwetrottmann.tmdb2.entities.TvShowResultsPage

/**
 * Loads [TvShowResultsPage] in pages from TMDB.
 */
abstract class BaseShowResultsDataSource(
    private val context: Context,
    private val tmdb: Tmdb,
    private val languageCode: String,
) : PagingSource<Int, SearchResult>() {

    abstract val action: String
    abstract suspend fun loadShows(
        tmdb: Tmdb,
        language: String,
        page: Int,
    ): TvShowResultsPage?

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, SearchResult> {
        val pageNumber = params.key ?: 1
        val result = loadShows(
            tmdb,
            languageCode,
            pageNumber
        )
            // Not checking for connection until here to allow hitting the response cache.
            ?: return ForwardPaging.error(
                ServiceErrorMessages.genericOrOffline(context, R.string.tmdb)
            )

        val totalResults = result.total_results
        if (totalResults == null) {
            Errors.logAndReport(action, IllegalStateException("total_results is null"))
            return buildResultGenericFailure()
        }

        val shows = result.results?.filterNotNull()
        return if (shows.isNullOrEmpty()) {
            // return empty list right away if there are no results
            ForwardPaging.emptyPage()
        } else {
            val searchResults = TmdbSearchResultMapper(context, languageCode)
                .mapToSearchResults(shows)
            ForwardPaging.page(searchResults, pageNumber)
        }
    }

    private fun buildResultGenericFailure(): LoadResult.Error<Int, SearchResult> =
        ForwardPaging.error(ServiceErrorMessages.generic(context, R.string.tmdb))

    override fun getRefreshKey(state: PagingState<Int, SearchResult>): Int? =
        ForwardPaging.refreshKey(state)
}

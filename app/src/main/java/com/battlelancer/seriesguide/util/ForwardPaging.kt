// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: Copyright © 2026 Uwe Trottmann <uwe@uwetrottmann.com>

package com.battlelancer.seriesguide.util

import androidx.paging.PagingSource.LoadResult
import androidx.paging.PagingState
import java.io.IOException

/**
 * Shared results and refresh key for [androidx.paging.PagingSource] implementations that load
 * pages by page number and only page forward (pages have no previous key).
 */
object ForwardPaging {

    /** A page without data and no next page. */
    fun <V : Any> emptyPage(): LoadResult.Page<Int, V> = LoadResult.Page(
        data = emptyList(),
        prevKey = null, // Only paging forward.
        nextKey = null
    )

    /** A page with [data] and the next page number after [pageNumber]. */
    fun <V : Any> page(data: List<V>, pageNumber: Int): LoadResult.Page<Int, V> = LoadResult.Page(
        data = data,
        prevKey = null, // Only paging forward.
        nextKey = pageNumber + 1
    )

    /** An error result that displays [message] to the user. */
    fun <V : Any> error(message: String): LoadResult.Error<Int, V> =
        LoadResult.Error(IOException(message))

    /**
     * Always start loading at the previous page.
     *
     * As refresh is currently only triggered by swipe-to-refresh will always be the first
     * page (prevKey == null).
     */
    fun <V : Any> refreshKey(state: PagingState<Int, V>): Int? {
        return state.anchorPosition?.let { anchorPosition ->
            state.closestPageToPosition(anchorPosition)?.prevKey
        }
    }
}

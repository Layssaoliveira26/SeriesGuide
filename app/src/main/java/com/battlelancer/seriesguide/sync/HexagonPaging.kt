// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: Copyright © 2026 Uwe Trottmann <uwe@uwetrottmann.com>

package com.battlelancer.seriesguide.sync

import com.battlelancer.seriesguide.util.Errors
import java.io.IOException

/**
 * Tracks the cursor of a paged Hexagon (Cloud Endpoints) list request.
 *
 * Use [applyTo] before executing the request for the next page and [update] with the cursor of
 * the response. Once a response has no cursor, [hasMore] is `false`.
 */
internal class HexagonCursor {

    var value: String? = null
        private set

    var hasMore: Boolean = true
        private set

    /**
     * Passes the cursor to [setCursor] if there is a cursor (so not for the first page).
     */
    inline fun applyTo(setCursor: (String) -> Unit) {
        val cursor = value
        if (!cursor.isNullOrEmpty()) {
            setCursor(cursor)
        }
    }

    /**
     * Stores the cursor of a response. If it is `null`, there are no more pages.
     */
    fun update(responseCursor: String?) {
        if (responseCursor != null) {
            value = responseCursor
        } else {
            hasMore = false
        }
    }
}

/**
 * Runs a Hexagon [request]. If it fails due to an [IOException] or an [IllegalArgumentException]
 * (which the JSON parser may throw), reports the error using [action] and calls [onFailure].
 *
 * As this is inline, [onFailure] and [request] may return from the calling function.
 */
internal inline fun <T> executeHexagonRequest(
    action: String,
    onFailure: () -> Nothing,
    request: () -> T
): T {
    return try {
        request()
    } catch (e: IOException) {
        Errors.logAndReportHexagon(action, e)
        onFailure()
    } catch (e: IllegalArgumentException) {
        // Note: JSON parser may throw IllegalArgumentException.
        Errors.logAndReportHexagon(action, e)
        onFailure()
    }
}

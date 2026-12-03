// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: Copyright © 2026 Uwe Trottmann <uwe@uwetrottmann.com>

package com.battlelancer.seriesguide.traktapi

import android.content.Context
import androidx.annotation.StringRes
import com.battlelancer.seriesguide.R
import com.battlelancer.seriesguide.util.Errors
import com.battlelancer.seriesguide.util.ServiceErrorMessages
import com.uwetrottmann.androidutils.AndroidUtils
import retrofit2.Call

/**
 * Loads history entries of the connected Trakt user, like watched episodes or movies.
 */
object TraktUserHistory {

    sealed interface Result<out T> {
        data class Success<T>(val entries: List<T>) : Result<T>

        /**
         * Loading failed. If [messageResId] is `null`, a generic Trakt error message should be
         * displayed, see [getMessage].
         */
        data class Failure(@StringRes val messageResId: Int?) : Result<Nothing> {
            fun getMessage(context: Context): String =
                if (messageResId != null) {
                    context.getString(messageResId)
                } else {
                    ServiceErrorMessages.generic(context, R.string.trakt)
                }
        }
    }

    /**
     * Checks for Trakt credentials, then executes the call built by [buildCall].
     *
     * Fails with a credentials error if there are no or invalid credentials, with an offline error
     * if the request failed without a network connection, or with a generic error otherwise.
     * Errors are reported using [action].
     */
    fun <T> load(
        context: Context,
        action: String,
        buildCall: () -> Call<out List<T>?>
    ): Result<T> {
        if (!TraktCredentials.get(context).hasCredentials()) {
            return Result.Failure(R.string.trakt_error_credentials)
        }

        var history: List<T>? = null
        try {
            val response = buildCall().execute()
            if (response.isSuccessful) {
                history = response.body()
            } else {
                if (SgTrakt.isUnauthorized(context, response)) {
                    return Result.Failure(R.string.trakt_error_credentials)
                }
                Errors.logAndReport(action, response)
            }
        } catch (e: Exception) {
            Errors.logAndReport(action, e)
            return if (AndroidUtils.isNetworkConnected(context)) {
                Result.Failure(null)
            } else {
                Result.Failure(R.string.offline)
            }
        }

        return if (history == null) {
            Result.Failure(null)
        } else {
            Result.Success(history)
        }
    }
}

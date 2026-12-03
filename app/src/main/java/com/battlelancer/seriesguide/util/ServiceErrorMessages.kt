// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: Copyright © 2026 Uwe Trottmann <uwe@uwetrottmann.com>

package com.battlelancer.seriesguide.util

import android.content.Context
import androidx.annotation.StringRes
import com.battlelancer.seriesguide.R
import com.uwetrottmann.androidutils.AndroidUtils

/**
 * Builds user-facing messages for failed requests to a service, like TMDB or Trakt.
 */
object ServiceErrorMessages {

    /**
     * Returns a generic error message for the service named by [serviceNameResId],
     * like [R.string.tmdb] or [R.string.trakt].
     */
    fun generic(context: Context, @StringRes serviceNameResId: Int): String =
        context.getString(R.string.api_error_generic, context.getString(serviceNameResId))

    /**
     * Like [generic], but returns an offline message if there is no network connection.
     *
     * Only call this after a request failed to allow requests to hit the response cache.
     */
    fun genericOrOffline(context: Context, @StringRes serviceNameResId: Int): String =
        if (AndroidUtils.isNetworkConnected(context)) {
            generic(context, serviceNameResId)
        } else {
            context.getString(R.string.offline)
        }
}

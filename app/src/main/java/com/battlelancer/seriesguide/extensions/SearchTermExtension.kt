// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: Copyright © 2026 Uwe Trottmann <uwe@uwetrottmann.com>

package com.battlelancer.seriesguide.extensions

import android.content.Intent
import com.battlelancer.seriesguide.api.Action
import com.battlelancer.seriesguide.api.Episode
import com.battlelancer.seriesguide.api.Movie
import com.battlelancer.seriesguide.api.SeriesGuideExtension

/**
 * An extension that publishes an action to search for an episode (by show and episode title) or
 * a movie (by title).
 *
 * Subclasses only provide the [actionTitle] and how to [buildSearchIntent].
 */
abstract class SearchTermExtension(name: String) : SeriesGuideExtension(name) {

    /** The title of the published action. */
    protected abstract val actionTitle: String

    /** Builds the intent the action should start to search for [searchTerm]. */
    protected abstract fun buildSearchIntent(searchTerm: String): Intent

    override fun onRequest(episodeIdentifier: Int, episode: Episode) {
        // we need at least a show or an episode title
        if (episode.showTitle.isNullOrEmpty() || episode.title.isNullOrEmpty()) {
            return
        }
        publishSearchAction(
            episodeIdentifier,
            String.format("%s %s", episode.showTitle, episode.title)
        )
    }

    override fun onRequest(movieIdentifier: Int, movie: Movie) {
        // we need a movie title to search for
        if (movie.title.isNullOrEmpty()) {
            return
        }
        publishSearchAction(movieIdentifier, movie.title)
    }

    private fun publishSearchAction(identifier: Int, searchTerm: String) {
        publishAction(
            Action.Builder(actionTitle, identifier)
                .viewIntent(buildSearchIntent(searchTerm))
                .build()
        )
    }
}

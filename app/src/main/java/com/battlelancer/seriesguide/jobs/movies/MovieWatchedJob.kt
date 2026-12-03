// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: Copyright © 2019 Uwe Trottmann <uwe@uwetrottmann.com>

package com.battlelancer.seriesguide.jobs.movies

import com.battlelancer.seriesguide.jobs.episodes.JobAction
import com.battlelancer.seriesguide.movies.tools.MovieTools

class MovieWatchedJob(
    movieTmdbId: Int,
    isWatched: Boolean,
    currentPlays: Int
) : MovieJob(
    if (isWatched) JobAction.MOVIE_WATCHED_SET else JobAction.MOVIE_WATCHED_REMOVE,
    movieTmdbId,
    if (isWatched) currentPlays + 1 else 0,
    MovieTools.Lists.WATCHED,
    isAddingToList = isWatched
)

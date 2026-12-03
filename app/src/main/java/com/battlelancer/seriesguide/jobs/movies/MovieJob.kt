// Copyright 2023 Uwe Trottmann
// SPDX-License-Identifier: GPL-3.0-or-later

package com.battlelancer.seriesguide.jobs.movies

import android.content.Context
import com.battlelancer.seriesguide.SgApp
import com.battlelancer.seriesguide.jobs.BaseFlagJob
import com.battlelancer.seriesguide.jobs.SgJobInfo
import com.battlelancer.seriesguide.jobs.episodes.JobAction
import com.battlelancer.seriesguide.movies.details.MovieDetailsFragment.MovieChangedEvent
import com.battlelancer.seriesguide.movies.tools.MovieTools
import com.google.flatbuffers.FlatBufferBuilder
import org.greenrobot.eventbus.EventBus

/**
 * Adds a movie to or removes it from [list] and, if required, prepares a network job.
 *
 * Subclasses only define the [JobAction], the new plays value and the [list].
 */
abstract class MovieJob(
    action: JobAction,
    private val movieTmdbId: Int,
    private val plays: Int,
    private val list: MovieTools.Lists,
    private val isAddingToList: Boolean
) : BaseFlagJob(action) {

    override fun supportsHexagon(): Boolean {
        return true
    }

    override fun supportsTrakt(): Boolean {
        return true
    }

    override suspend fun applyLocalChanges(context: Context, requiresNetworkJob: Boolean): Boolean {
        // prepare network job
        var networkJobInfo: ByteArray? = null
        if (requiresNetworkJob) {
            networkJobInfo = prepareNetworkJob()
            if (networkJobInfo == null) {
                return false
            }
        }

        if (!applyDatabaseUpdate(context, movieTmdbId)) {
            return false
        }

        // persist network job after successful local updates
        if (requiresNetworkJob) {
            if (!persistNetworkJob(context, networkJobInfo!!)) {
                return false
            }
        }

        // post event to update button states
        EventBus.getDefault().post(MovieChangedEvent(movieTmdbId))

        return true
    }

    private suspend fun applyDatabaseUpdate(context: Context, movieTmdbId: Int): Boolean {
        val movieTools = SgApp.getServicesComponent(context).movieTools()
        return if (isAddingToList) {
            movieTools.addToList(movieTmdbId, list)
        } else {
            movieTools.removeFromList(movieTmdbId, list)
        }
    }

    private fun prepareNetworkJob(): ByteArray? {
        val builder = FlatBufferBuilder(0)

        val jobInfo = SgJobInfo.createSgJobInfo(builder, 0, 0, movieTmdbId, plays, 0)

        builder.finish(jobInfo)
        return builder.sizedByteArray()
    }
}

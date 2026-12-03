// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: Copyright © 2026 Uwe Trottmann <uwe@uwetrottmann.com>

package com.battlelancer.seriesguide.shows.history

import android.content.Context
import android.text.TextUtils
import com.battlelancer.seriesguide.R
import com.battlelancer.seriesguide.SgApp
import com.battlelancer.seriesguide.shows.history.ShowsHistoryAdapter.Item
import com.battlelancer.seriesguide.traktapi.SgTrakt
import com.battlelancer.seriesguide.traktapi.TraktCredentials
import com.uwetrottmann.androidutils.GenericSimpleLoader
import com.uwetrottmann.trakt5.entities.HistoryEntry
import com.uwetrottmann.trakt5.entities.User
import com.uwetrottmann.trakt5.entities.UserSlug
import com.uwetrottmann.trakt5.enums.Extended
import com.uwetrottmann.trakt5.enums.HistoryType

/**
 * Loads Trakt friends, then returns the most recently watched item of [historyType] for each
 * friend, latest first and with a header.
 *
 * Subclasses only define which history to load and how to convert an entry to an [Item].
 */
internal abstract class TraktFriendsHistoryLoader(context: Context) :
    GenericSimpleLoader<List<Item>?>(context) {

    /** The type of history to load for each friend. */
    protected abstract val historyType: HistoryType

    /** The action used when reporting errors when loading the history of a friend. */
    protected abstract val friendHistoryAction: String

    /**
     * Called once before loading the history of friends, for example to load data required by
     * [buildItem].
     */
    protected open fun prepare() {}

    /**
     * Returns an item for the latest [entry] of [user], or `null` if required values are missing.
     */
    protected abstract fun buildItem(user: User, entry: HistoryEntry): Item?

    override fun loadInBackground(): List<Item>? {
        if (!TraktCredentials.get(context).hasCredentials()) {
            return null
        }

        // get all trakt friends
        val traktUsers = SgApp.getServicesComponent(context).trakt().users()
        val friends = SgTrakt.executeAuthenticatedCall(
            context,
            traktUsers.friends(UserSlug.ME, Extended.FULL),
            "get friends"
        ) ?: return null

        val size = friends.size
        if (size == 0) {
            return null // no friends, done.
        }

        prepare()

        // add last watched item for each friend
        val friendItems = mutableListOf<Item>()
        for (i in 0 until size) {
            val friend = friends[i]

            // at least need a userSlug
            val user = friend.user ?: continue
            val userSlug = user.ids?.slug
            if (TextUtils.isEmpty(userSlug)) {
                continue
            }

            // get last watched item
            val history = SgTrakt.executeCall(
                traktUsers.history(
                    UserSlug(userSlug), historyType, 1, 1,
                    null, null, null
                ), friendHistoryAction
            )
            if (history == null || history.size == 0) {
                continue  // no history
            }

            val item = buildItem(user, history[0]) ?: continue
            friendItems.add(item)
        }

        return if (friendItems.isEmpty()) {
            emptyList()
        } else {
            // estimate list size
            val items: MutableList<Item> = ArrayList(friendItems.size + 1)
            // add header
            items.add(
                Item().header(context.getString(R.string.friends_recently), true)
            )
            // add latest first
            friendItems.sortByDescending { it.timestamp }
            items.addAll(friendItems)
            items
        }
    }
}

/*
 * Copyright 2026 Sasikanth Miriyampalli
 *
 * Licensed under the GPL, Version 3.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.gnu.org/licenses/gpl-3.0.en.html
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package dev.sasikanth.rss.reader.data.sync.utils

import dev.sasikanth.rss.reader.data.repository.RssRepository
import dev.sasikanth.rss.reader.di.scopes.AppScope
import dev.sasikanth.rss.reader.notifications.AnnouncedArticles
import dev.sasikanth.rss.reader.notifications.Notifier
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import me.tatarka.inject.annotations.Inject

/** Dismisses new article notifications once all the articles they announced are read */
@Inject
@AppScope
class ReadNotificationsDismisser(
  private val rssRepository: RssRepository,
  private val notifier: Notifier,
) {

  @OptIn(FlowPreview::class)
  suspend fun observe() {
    rssRepository.observeUnreadPostsCount().debounce(1.seconds).collect { dismissRead() }
  }

  private suspend fun dismissRead() {
    notifier.activeArticleNotifications().forEach { articles ->
      if (!hasUnread(articles)) {
        notifier.cancelArticleNotification(articles.feedId)
      }
    }
  }

  private suspend fun hasUnread(articles: AnnouncedArticles): Boolean {
    val feedId = articles.feedId
    return if (feedId != null) {
      rssRepository
        .unreadSinceLastSyncPerFeed(
          sources = listOf(feedId),
          postsAfter = articles.postsAfter,
          postsUpperBound = articles.postsUpperBound,
        )
        .first()
        .isNotEmpty()
    } else {
      rssRepository
        .unreadSinceLastSync(
          sources = emptyList(),
          postsAfter = articles.postsAfter,
          postsUpperBound = articles.postsUpperBound,
        )
        .first()
        .hasNewArticles
    }
  }
}

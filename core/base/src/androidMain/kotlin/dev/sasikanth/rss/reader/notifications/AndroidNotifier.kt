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

package dev.sasikanth.rss.reader.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.content.PermissionChecker
import dev.sasikanth.rss.reader.core.base.R
import dev.sasikanth.rss.reader.di.scopes.AppScope
import kotlin.time.Instant
import me.tatarka.inject.annotations.Inject

actual val isNotificationsSupported: Boolean = true

@Inject
@AppScope
class AndroidNotifier(private val context: Context) : Notifier {

  private val notificationManager =
    context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

  companion object {
    private const val CHANNEL_ID = "twine_notifications"
    private const val CHANNEL_NAME = "Twine Notifications"
    private const val EXTRA_FEED_ID = "twine_feed_id"
    private const val EXTRA_POSTS_AFTER = "twine_posts_after"
    private const val EXTRA_POSTS_UPPER_BOUND = "twine_posts_upper_bound"
  }

  init {
    val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH)
    notificationManager.createNotificationChannel(channel)
  }

  override suspend fun show(
    title: String,
    content: String,
    notificationId: Int,
    groupId: String?,
    isSummary: Boolean,
    playSound: Boolean,
  ) {
    post(title, content, notificationId, groupId, isSummary, articles = null)
  }

  override suspend fun showNewArticles(
    title: String,
    content: String,
    articles: AnnouncedArticles,
    notificationId: Int,
    groupId: String?,
    playSound: Boolean,
  ) {
    post(title, content, notificationId, groupId, isSummary = false, articles = articles)
  }

  override fun activeArticleNotifications(): List<AnnouncedArticles> {
    return notificationManager.activeNotifications.mapNotNull { statusBarNotification ->
      val extras = statusBarNotification.notification.extras
      if (!extras.containsKey(EXTRA_POSTS_AFTER)) return@mapNotNull null

      AnnouncedArticles(
        feedId = extras.getString(EXTRA_FEED_ID),
        postsAfter = Instant.fromEpochMilliseconds(extras.getLong(EXTRA_POSTS_AFTER)),
        postsUpperBound = Instant.fromEpochMilliseconds(extras.getLong(EXTRA_POSTS_UPPER_BOUND)),
      )
    }
  }

  override fun cancelArticleNotification(feedId: String?) {
    val active = notificationManager.activeNotifications
    val cancelled =
      active.filter {
        val extras = it.notification.extras
        extras.containsKey(EXTRA_POSTS_AFTER) && extras.getString(EXTRA_FEED_ID) == feedId
      }
    cancelled.forEach { notificationManager.cancel(it.id) }

    // The group summary shouldn't outlive the notifications it groups
    val cancelledIds = cancelled.map { it.id }.toSet()
    val remaining = active.filterNot { it.id in cancelledIds }
    remaining
      .filter { it.isGroupSummary() }
      .filter { summary ->
        remaining.none {
          !it.isGroupSummary() && it.notification.group == summary.notification.group
        }
      }
      .forEach { notificationManager.cancel(it.id) }
  }

  private fun StatusBarNotification.isGroupSummary(): Boolean {
    return notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
  }

  private fun post(
    title: String,
    content: String,
    notificationId: Int,
    groupId: String?,
    isSummary: Boolean,
    articles: AnnouncedArticles?,
  ) {
    val feedId = articles?.feedId
    val intent =
      context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        if (feedId != null) {
          data = Uri.parse("twine://feed/$feedId")
        }
      }

    val pendingIntent =
      PendingIntent.getActivity(
        context,
        if (feedId != null) notificationId else 0,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notificationBuilder =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setContentTitle(title)
        .setContentText(content)
        .setSmallIcon(R.drawable.rss_feed)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)

    if (articles != null) {
      notificationBuilder.addExtras(
        Bundle().apply {
          putString(EXTRA_FEED_ID, articles.feedId)
          putLong(EXTRA_POSTS_AFTER, articles.postsAfter.toEpochMilliseconds())
          putLong(EXTRA_POSTS_UPPER_BOUND, articles.postsUpperBound.toEpochMilliseconds())
        }
      )
    }

    if (groupId != null) {
      notificationBuilder.setGroup(groupId)
      notificationBuilder.setGroupSummary(isSummary)
    }

    notificationManager.notify(notificationId, notificationBuilder.build())
  }

  override suspend fun requestPermission(): Boolean {
    if (Build.VERSION.SDK_INT >= 33) {
      val status =
        PermissionChecker.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)

      if (status != PermissionChecker.PERMISSION_GRANTED) {
        val result =
          PermissionRequestBridge.requestPermission(Manifest.permission.POST_NOTIFICATIONS)?.await()
        if (result == PermissionRequestBridge.PermissionResult.PermanentlyDenied) {
          openSettings()
        }
        return result == PermissionRequestBridge.PermissionResult.Granted
      }
    }
    return true
  }

  override fun openSettings() {
    val intent =
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
    context.startActivity(intent)
  }
}

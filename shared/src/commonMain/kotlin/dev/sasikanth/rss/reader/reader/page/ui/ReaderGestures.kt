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

package dev.sasikanth.rss.reader.reader.page.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp

/**
 * Detects a swipe up that starts when the list can no longer scroll forward. A drag which scrolls
 * the content at any point is ignored, so reaching the end of an article doesn't trigger it.
 */
@Composable
internal fun rememberReaderPullUpConnection(onPullUp: (() -> Unit)?): NestedScrollConnection {
  val currentOnPullUp by rememberUpdatedState(onPullUp)
  val thresholdPx = with(LocalDensity.current) { PULL_UP_THRESHOLD.toPx() }

  return remember(thresholdPx) {
    object : NestedScrollConnection {
      private var pulledPx = 0f
      private var hasScrolled = false

      override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
      ): Offset {
        if (source == NestedScrollSource.UserInput) {
          if (consumed.y != 0f) hasScrolled = true
          pulledPx = (pulledPx - available.y).coerceAtLeast(0f)
        }
        return Offset.Zero
      }

      override suspend fun onPreFling(available: Velocity): Velocity {
        val shouldTrigger = !hasScrolled && pulledPx >= thresholdPx
        pulledPx = 0f
        hasScrolled = false
        if (shouldTrigger) currentOnPullUp?.invoke()
        return Velocity.Zero
      }
    }
  }
}

/**
 * Touch only double tap which leaves taps consumed by links, images and buttons alone. Mouse double
 * clicks are left to text selection.
 */
internal fun Modifier.readerDoubleTap(onDoubleTap: () -> Unit): Modifier =
  pointerInput(onDoubleTap) {
    awaitEachGesture {
      val firstDown = awaitFirstDown()
      if (firstDown.type != PointerType.Touch) return@awaitEachGesture
      awaitTap(firstDown) ?: return@awaitEachGesture

      val secondDown =
        withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) { awaitFirstDown() }
          ?: return@awaitEachGesture
      val distance = (secondDown.position - firstDown.position).getDistance()
      if (distance > DOUBLE_TAP_SLOP.toPx()) return@awaitEachGesture

      val secondUp = awaitTap(secondDown) ?: return@awaitEachGesture
      secondUp.consume()
      onDoubleTap()
    }
  }

private suspend fun AwaitPointerEventScope.awaitTap(down: PointerInputChange): PointerInputChange? {
  val up =
    withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation() }
      ?: return null
  return up.takeIf { (it.position - down.position).getDistance() <= viewConfiguration.touchSlop }
}

private val PULL_UP_THRESHOLD = 96.dp
private val DOUBLE_TAP_SLOP = 48.dp

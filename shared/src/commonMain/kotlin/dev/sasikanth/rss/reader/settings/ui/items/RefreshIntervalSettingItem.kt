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

package dev.sasikanth.rss.reader.settings.ui.items

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.sasikanth.rss.reader.components.DropdownMenu
import dev.sasikanth.rss.reader.components.DropdownMenuItem
import dev.sasikanth.rss.reader.components.TranslucentButton
import dev.sasikanth.rss.reader.data.repository.BackgroundRefreshInterval
import dev.sasikanth.rss.reader.resources.icons.ArrowDown
import dev.sasikanth.rss.reader.resources.icons.TwineIcons
import org.jetbrains.compose.resources.stringResource
import twine.shared.generated.resources.Res
import twine.shared.generated.resources.refreshInterval15Minutes
import twine.shared.generated.resources.refreshInterval1Hour
import twine.shared.generated.resources.refreshInterval30Minutes
import twine.shared.generated.resources.refreshInterval3Hours
import twine.shared.generated.resources.refreshInterval6Hours
import twine.shared.generated.resources.settingsRefreshIntervalTitle

@Composable
internal fun RefreshIntervalSettingItem(
  interval: BackgroundRefreshInterval,
  onIntervalChange: (BackgroundRefreshInterval) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showDropdown by remember { mutableStateOf(false) }

  SettingItem(
    modifier = modifier,
    title = stringResource(Res.string.settingsRefreshIntervalTitle),
    onClick = { showDropdown = !showDropdown },
    action = {
      Box {
        TranslucentButton(
          text = intervalLabel(interval),
          trailingIcon = TwineIcons.ArrowDown,
          onClick = { showDropdown = true },
        )

        DropdownMenu(expanded = showDropdown, onDismissRequest = { showDropdown = false }) {
          BackgroundRefreshInterval.entries.forEach { option ->
            DropdownMenuItem(
              text = intervalLabel(option),
              selected = option == interval,
              onClick = {
                onIntervalChange(option)
                showDropdown = false
              },
            )
          }
        }
      }
    },
  )
}

@Composable
private fun intervalLabel(interval: BackgroundRefreshInterval): String =
  stringResource(
    when (interval) {
      BackgroundRefreshInterval.FifteenMinutes -> Res.string.refreshInterval15Minutes
      BackgroundRefreshInterval.ThirtyMinutes -> Res.string.refreshInterval30Minutes
      BackgroundRefreshInterval.OneHour -> Res.string.refreshInterval1Hour
      BackgroundRefreshInterval.ThreeHours -> Res.string.refreshInterval3Hours
      BackgroundRefreshInterval.SixHours -> Res.string.refreshInterval6Hours
    }
  )

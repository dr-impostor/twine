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

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import dev.sasikanth.rss.reader.components.CircularIconButton
import dev.sasikanth.rss.reader.components.DropdownMenu
import dev.sasikanth.rss.reader.components.DropdownMenuItem
import dev.sasikanth.rss.reader.reader.page.ArticleTranslationState
import dev.sasikanth.rss.reader.reader.page.ArticleTranslationStatus
import dev.sasikanth.rss.reader.translation.TranslationLanguage
import dev.sasikanth.rss.reader.ui.AppTheme
import org.jetbrains.compose.resources.stringResource
import twine.shared.generated.resources.Res
import twine.shared.generated.resources.readerTranslate
import twine.shared.generated.resources.readerTranslateFailed
import twine.shared.generated.resources.readerTranslateSameLanguage
import twine.shared.generated.resources.readerTranslatedByGoogle
import twine.shared.generated.resources.readerTranslating
import twine.shared.generated.resources.readerTranslationOriginal

@Composable
internal fun ArticleTranslationToggle(
  status: ArticleTranslationStatus,
  languages: List<TranslationLanguage>,
  selectedLanguage: String,
  onClick: () -> Unit,
  onLanguageSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val isPressed =
    status == ArticleTranslationStatus.Translating || status == ArticleTranslationStatus.Translated
  val colorScheme = AppTheme.colorScheme
  var showLanguages by remember { mutableStateOf(false) }

  Box(modifier = modifier) {
    CircularIconButton(
      icon = TranslateIcon,
      label =
        stringResource(
          when (status) {
            ArticleTranslationStatus.Translating -> Res.string.readerTranslating
            ArticleTranslationStatus.Translated -> Res.string.readerTranslationOriginal
            else -> Res.string.readerTranslate
          }
        ),
      backgroundColor = if (isPressed) colorScheme.inverseSurface else null,
      contentColor = if (isPressed) colorScheme.inverseOnSurface else null,
      onLongClick = { showLanguages = true },
      onClick = onClick,
    )

    DropdownMenu(expanded = showLanguages, onDismissRequest = { showLanguages = false }) {
      // Current and common languages first, so they don't have to be scrolled to
      val pinned = listOf(selectedLanguage, "ru", "en")
      val sorted =
        languages.sortedBy { language ->
          pinned.indexOf(language.code).takeIf { it >= 0 } ?: pinned.size
        }
      sorted.forEach { language ->
        DropdownMenuItem(
          text = language.name,
          selected = language.code == selectedLanguage,
          onClick = {
            showLanguages = false
            onLanguageSelect(language.code)
          },
        )
      }
    }
  }
}

@Composable
internal fun ArticleTranslationNote(
  status: ArticleTranslationStatus,
  modifier: Modifier = Modifier,
) {
  val message =
    when (status) {
      ArticleTranslationStatus.Translated -> Res.string.readerTranslatedByGoogle
      ArticleTranslationStatus.SameLanguage -> Res.string.readerTranslateSameLanguage
      ArticleTranslationStatus.Failed -> Res.string.readerTranslateFailed
      else -> return
    }
  Text(
    modifier = modifier,
    text = stringResource(message),
    style = MaterialTheme.typography.labelMedium,
    color = AppTheme.colorScheme.onSurfaceVariant,
  )
}

@Immutable
internal data class ArticleTranslationUi(
  val isSupported: Boolean = false,
  val state: ArticleTranslationState = ArticleTranslationState(),
  val onToggle: () -> Unit = {},
)

private val TranslateIcon: ImageVector =
  ImageVector.Builder(
      name = "Translate",
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    )
    .addPath(
      pathData =
        addPathNodes(
          "M12.87,15.07l-2.54,-2.51 0.03,-0.03c1.74,-1.94 2.98,-4.17 3.71,-6.53L17,6L17,4h-7L10,2L8,2v2L1,4v1.99h11.17C11.5,7.92 10.44,9.75 9,11.35 8.07,10.32 7.3,9.19 6.69,8h-2c0.73,1.63 1.73,3.17 2.98,4.56l-5.09,5.02L4,19l5,-5 3.11,3.11 0.76,-2.04zM18.5,10h-2L12,22h2l1.12,-3h4.75L21,22h2l-4.5,-12zM15.88,17l1.62,-4.33L19.12,17h-3.24z"
        ),
      fill = SolidColor(Color.Black),
    )
    .build()

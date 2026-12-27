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

package dev.sasikanth.rss.reader.translation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class MarkdownTranslatorTest {

  private val uppercase: suspend (List<String>) -> List<String> = { texts ->
    texts.map { it.uppercase() }
  }

  @Test
  fun keepsMarkdownStructureCodeAndImages() = runTest {
    val markdown =
      listOf(
          "## Heading",
          "",
          "- A **bold** [link](https://example.com/a_(b)) here",
          "![alt](https://example.com/Image.png)",
          "```",
          "val x = 1",
          "```",
          "| one | two |",
          "| --- | --- |",
        )
        .joinToString("\n")

    val result = translateArticle(title = "title", markdown = markdown, translate = uppercase)

    assertEquals("TITLE", result.title)
    assertEquals(
      listOf(
          "## HEADING",
          "",
          "- A BOLD LINK HERE",
          "![alt](https://example.com/Image.png)",
          "```",
          "val x = 1",
          "```",
          "| ONE | TWO |",
          "| --- | --- |",
        )
        .joinToString("\n"),
      result.content,
    )
  }

  @Test
  fun keepsTargetOfStandaloneLink() = runTest {
    val result =
      translateArticle(
        title = "title",
        markdown = "[read more](https://example.com/Page)",
        translate = uppercase,
      )

    assertEquals("[READ MORE](https://example.com/Page)", result.content)
  }
}

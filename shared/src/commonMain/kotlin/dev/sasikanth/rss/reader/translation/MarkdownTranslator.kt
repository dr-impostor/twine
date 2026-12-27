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

data class TranslatedArticle(val title: String, val content: String)

/**
 * Translates the text of a markdown article line by line. Code, images and link targets are kept.
 * Inline formatting and links inside a sentence are flattened, so the sentence is translated whole.
 */
suspend fun translateArticle(
  title: String,
  markdown: String,
  translate: suspend (List<String>) -> List<String>,
): TranslatedArticle {
  val texts = mutableListOf(title)
  var isInCodeBlock = false
  val lines =
    markdown.lines().map { line ->
      if (codeFence.containsMatchIn(line)) {
        isInCodeBlock = !isInCodeBlock
        listOf(Part.Keep(line))
      } else if (isInCodeBlock || isStructural(line)) {
        listOf(Part.Keep(line))
      } else {
        parseLine(line, texts)
      }
    }

  val translated = translate(texts)
  val content =
    lines.joinToString("\n") { parts ->
      parts.joinToString("") { part ->
        when (part) {
          is Part.Keep -> part.value
          is Part.Text -> {
            val text = translated[part.index]
            if (part.isLineStart) escapeBlockMarker(text) else text
          }
        }
      }
    }

  return TranslatedArticle(title = translated.first(), content = content)
}

private sealed interface Part {
  data class Keep(val value: String) : Part

  data class Text(val index: Int, val isLineStart: Boolean = false) : Part
}

private fun isStructural(line: String): Boolean =
  line.isBlank() ||
    horizontalRule.matches(line) ||
    tableSeparator.matches(line) ||
    referenceDefinition.containsMatchIn(line) ||
    line.trimStart().startsWith("<")

private fun parseLine(line: String, texts: MutableList<String>): List<Part> {
  val parts = mutableListOf<Part>()
  val prefix = blockPrefix.find(line)?.value.orEmpty()
  val body = line.substring(prefix.length)
  parts += Part.Keep(prefix)

  if (body.startsWith("|")) {
    body.split(unescapedPipe).forEachIndexed { index, cell ->
      if (index > 0) parts += Part.Keep("|")
      parseInline(cell, parts, texts, isLineStart = false)
    }
  } else {
    parseInline(body, parts, texts, isLineStart = prefix.isBlank())
  }
  return parts
}

private fun parseInline(
  value: String,
  parts: MutableList<Part>,
  texts: MutableList<String>,
  isLineStart: Boolean,
) {
  var position = 0
  image.findAll(value).forEach { match ->
    addText(value.substring(position, match.range.first), parts, texts, isLineStart)
    parts += Part.Keep(match.value)
    position = match.range.last + 1
  }
  addText(value.substring(position), parts, texts, isLineStart && position == 0)
}

private fun addText(
  value: String,
  parts: MutableList<Part>,
  texts: MutableList<String>,
  isLineStart: Boolean,
) {
  val trimmed = value.trim()
  val standaloneLink = link.matchEntire(trimmed)
  val text = plainText(standaloneLink?.groupValues?.get(1) ?: trimmed)
  if (text.none { it.isLetter() }) {
    parts += Part.Keep(value)
    return
  }

  parts += Part.Keep(value.takeWhile { it.isWhitespace() })
  if (standaloneLink != null) parts += Part.Keep("[")
  parts += Part.Text(texts.size, isLineStart && standaloneLink == null)
  if (standaloneLink != null) parts += Part.Keep("](${standaloneLink.groupValues[2]})")
  parts += Part.Keep(value.takeLastWhile { it.isWhitespace() })
  texts += text
}

private fun plainText(value: String): String =
  value
    .replace(link) { it.groupValues[1] }
    .replace(strongEmphasis) { it.groupValues[2] }
    .replace(emphasis) { it.groupValues[2] }
    .replace(inlineCode) { it.groupValues[1] }
    .replace(escapedCharacter) { it.groupValues[1] }

private fun escapeBlockMarker(text: String): String =
  orderedMarker.find(text)?.let { match ->
    text.replaceRange(match.groups[1]!!.range.last + 1, match.groups[1]!!.range.last + 1, "\\")
  } ?: if (unorderedMarker.containsMatchIn(text)) "\\$text" else text

private val codeFence = Regex("""^\s*(```|~~~)""")
private val horizontalRule = Regex("""^\s*([-=*_])(\s*\1)*\s*$""")
private val tableSeparator = Regex("""^[\s|:-]+$""")
private val referenceDefinition = Regex("""^\s*\[[^\]]+]:\s""")
private val blockPrefix = Regex("""^\s*(>\s*)*(#{1,6}\s+|[-*+]\s+|\d+[.)]\s+)?""")
private val unescapedPipe = Regex("""(?<!\\)\|""")
private const val URL = """\(((?:[^()]|\([^()]*\))*)\)"""
private val image = Regex("""\[!\[[^\]]*]$URL]$URL|!\[[^\]]*]$URL""")
private val link = Regex("""\[((?:\\.|[^\[\]\\])*)]$URL""")
private val strongEmphasis = Regex("""(\*\*|__)(.+?)\1""")
private val emphasis = Regex("""(?<![\w\\])([*_])(?!\s)(.+?)(?<![\s\\])\1(?!\w)""")
private val inlineCode = Regex("""`([^`]+)`""")
private val escapedCharacter = Regex("""\\([\\`*_{}\[\]()#+\-.!>|~])""")
private val orderedMarker = Regex("""^(\d+)[.)]\s""")
private val unorderedMarker = Regex("""^[#>+\-]\s""")

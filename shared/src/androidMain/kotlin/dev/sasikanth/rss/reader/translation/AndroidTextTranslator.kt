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

import com.google.android.gms.tasks.Task
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import me.tatarka.inject.annotations.Inject

@Inject
class AndroidTextTranslator : TextTranslator {

  override val isSupported: Boolean = true

  override val languages: List<TranslationLanguage> by lazy {
    TranslateLanguage.getAllLanguages()
      .map { code ->
        val locale = Locale.forLanguageTag(code)
        val name = locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
        TranslationLanguage(code = code, name = name)
      }
      .sortedBy { it.name }
  }

  override suspend fun translate(texts: List<String>, targetLanguage: String): List<String> {
    val sample = texts.joinToString("\n").take(LANGUAGE_SAMPLE_LENGTH)
    val identifier = LanguageIdentification.getClient()
    val languageTag =
      try {
        identifier.identifyLanguage(sample).await()
      } finally {
        identifier.close()
      }
    val source =
      requireNotNull(TranslateLanguage.fromLanguageTag(languageTag)) {
        "Unsupported language: $languageTag"
      }
    val target = requireNotNull(TranslateLanguage.fromLanguageTag(targetLanguage))
    if (source == target) throw SameLanguageException()

    val translator =
      Translation.getClient(
        TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build()
      )
    return try {
      translator.downloadModelIfNeeded().await()
      texts.map { translator.translate(it).await() }
    } finally {
      translator.close()
    }
  }

  private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { continuation.resume(it) }
    addOnFailureListener { continuation.resumeWithException(it) }
    addOnCanceledListener { continuation.cancel() }
  }
}

private const val LANGUAGE_SAMPLE_LENGTH = 2000

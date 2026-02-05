/* Copyright (C) 2019-2025
 * Julian Valentin, Daniel Spitzer, LTeX+ Development Community
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.bsplines.ltexls.parsing.custom

import org.bsplines.ltexls.parsing.CodeAnnotatedTextBuilder
import org.bsplines.ltexls.settings.Settings
import org.languagetool.markup.AnnotatedText

/**
 * An annotated text builder for custom user-defined languages.
 *
 * This builder supports two modes:
 * 1. Standalone mode: processes text using regex/glob patterns directly
 * 2. Post-processing mode: wraps a base builder and applies additional patterns
 *    after the base builder has processed the text
 *
 * @property codeLanguageId The language ID of the custom language
 * @property baseBuilder Optional base builder to wrap (for extending existing languages)
 * @property definition The custom language definition with patterns
 */
class CustomAnnotatedTextBuilder(
  codeLanguageId: String,
  private val baseBuilder: CodeAnnotatedTextBuilder? = null,
  private val definition: CustomLanguageDefinition,
) : CodeAnnotatedTextBuilder(codeLanguageId) {
  private var code = ""
  private var pos = 0
  private var language: String = "en-US"
  private var dummyCounter = 0

  override fun setSettings(settings: Settings) {
    this.language = settings.languageShortCode
    baseBuilder?.setSettings(settings)
  }

  override fun addCode(code: String): CustomAnnotatedTextBuilder {
    this.code = code
    this.pos = 0

    if (baseBuilder != null) {
      // Post-processing mode: let base builder process first, then apply our patterns
      processWithBaseBuilder(code)
    } else {
      // Standalone mode: process with our patterns only
      processStandalone(code)
    }

    return this
  }

  /**
   * Process code using the base builder, then apply custom patterns as post-processing.
   * This builds the annotated text from the base builder and applies custom ignore patterns
   * to the resulting text segments.
   */
  private fun processWithBaseBuilder(code: String) {
    // First, apply block patterns to extract regions to ignore
    val processedCode = applyBlockPatterns(code)

    // Let the base builder process the code
    baseBuilder!!.addCode(processedCode)
  }

  /**
   * Process code standalone, applying all patterns directly.
   */
  private fun processStandalone(code: String) {
    // Apply block patterns first
    val codeAfterBlockPatterns = applyBlockPatterns(code)

    // Process character by character, applying inline patterns
    var pos = 0
    while (pos < codeAfterBlockPatterns.length) {
      val matchResult = findFirstInlineMatch(codeAfterBlockPatterns, pos)

      if (matchResult != null) {
        // Add text before the match
        if (matchResult.first > pos) {
          addText(codeAfterBlockPatterns.substring(pos, matchResult.first))
        }

        // Handle the matched pattern
        val pattern = matchResult.third
        val matchedText = matchResult.second

        when (pattern.action) {
          IgnorePattern.Action.Ignore -> {
            addMarkup(matchedText)
          }
          IgnorePattern.Action.Dummy -> {
            val dummy = pattern.dummyGenerator.generate(language, dummyCounter++)
            addMarkup(matchedText, dummy)
          }
        }

        pos = matchResult.first + matchedText.length
      } else {
        // No more matches, add remaining text
        addText(codeAfterBlockPatterns.substring(pos))
        break
      }
    }
  }

  /**
   * Apply block patterns to the code, replacing matched blocks with markup.
   * Returns the code with block patterns applied.
   */
  private fun applyBlockPatterns(code: String): String {
    if (definition.blockPatterns.isEmpty()) {
      return code
    }

    val result = StringBuilder()
    var pos = 0

    while (pos < code.length) {
      val blockMatch = findFirstBlockMatch(code, pos)

      if (blockMatch != null) {
        // Add text before the block
        if (blockMatch.startPos > pos) {
          result.append(code.substring(pos, blockMatch.startPos))
        }

        // Handle the block based on action
        val blockContent = code.substring(blockMatch.startPos, blockMatch.endPos)
        when (blockMatch.pattern.action) {
          IgnorePattern.Action.Ignore -> {
            // Add as markup (will be ignored by spell checker)
            addMarkup(blockContent)
          }
          IgnorePattern.Action.Dummy -> {
            val dummy = blockMatch.pattern.dummyGenerator.generate(language, dummyCounter++)
            addMarkup(blockContent, dummy)
          }
        }

        pos = blockMatch.endPos
      } else {
        // No more block matches, add remaining code
        result.append(code.substring(pos))
        break
      }
    }

    return result.toString()
  }

  /**
   * Find the first inline pattern match starting from the given position.
   * Returns a triple of (matchStartPos, matchedText, pattern) or null if no match.
   */
  private fun findFirstInlineMatch(
    code: String,
    startPos: Int,
  ): Triple<Int, String, IgnorePattern>? {
    var earliestMatch: Triple<Int, String, IgnorePattern>? = null

    for (pattern in definition.ignorePatterns) {
      val matchResult = pattern.regex.find(code, startPos)
      if (matchResult != null) {
        val matchPos = matchResult.range.first
        if (earliestMatch == null || matchPos < earliestMatch.first) {
          earliestMatch = Triple(matchPos, matchResult.value, pattern)
        }
      }
    }

    return earliestMatch
  }

  /**
   * Find the first block pattern match starting from the given position.
   */
  private fun findFirstBlockMatch(
    code: String,
    startPos: Int,
  ): BlockMatch? {
    var earliestMatch: BlockMatch? = null

    for (pattern in definition.blockPatterns) {
      val startMatch = pattern.startRegex.find(code, startPos)
      if (startMatch != null) {
        val endMatch = pattern.endRegex.find(code, startMatch.range.last + 1)
        if (endMatch != null) {
          val matchStartPos = startMatch.range.first
          if (earliestMatch == null || matchStartPos < earliestMatch.startPos) {
            earliestMatch = BlockMatch(
              startPos = matchStartPos,
              endPos = endMatch.range.last + 1,
              pattern = pattern,
            )
          }
        }
      }
    }

    return earliestMatch
  }

  override fun build(): AnnotatedText {
    // If using a base builder, get its result
    if (baseBuilder != null) {
      return baseBuilder.build()
    }
    return super.build()
  }

  private data class BlockMatch(
    val startPos: Int,
    val endPos: Int,
    val pattern: BlockPattern,
  )
}

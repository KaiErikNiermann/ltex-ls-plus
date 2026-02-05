/* Copyright (C) 2019-2025
 * Julian Valentin, Daniel Spitzer, LTeX+ Development Community
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.bsplines.ltexls.parsing.custom

import org.bsplines.ltexls.parsing.DummyGenerator

/**
 * Represents a pattern that can match text to be ignored or replaced with a dummy.
 *
 * @property pattern The pattern string (regex or glob depending on type)
 * @property type The type of pattern: "regex" or "glob"
 * @property action The action to take when the pattern matches: "ignore" or "dummy"
 */
data class IgnorePattern(
  val pattern: String,
  val type: PatternType = PatternType.Regex,
  val action: Action = Action.Ignore,
  val dummyGenerator: DummyGenerator = DummyGenerator.getInstance(),
) {
  enum class PatternType {
    Regex,
    Glob,
  }

  enum class Action {
    Ignore,
    Dummy,
  }

  /**
   * Returns the compiled regex for this pattern.
   * For glob patterns, converts them to regex first.
   */
  val regex: Regex by lazy {
    when (type) {
      PatternType.Regex -> Regex(pattern)
      PatternType.Glob -> Regex(GlobToRegex.convert(pattern))
    }
  }
}

/**
 * Represents a block pattern with start and end delimiters.
 *
 * @property start The start delimiter pattern (always treated as literal string)
 * @property end The end delimiter pattern (always treated as literal string)
 * @property action The action to take for content between delimiters
 */
data class BlockPattern(
  val start: String,
  val end: String,
  val action: IgnorePattern.Action = IgnorePattern.Action.Ignore,
  val dummyGenerator: DummyGenerator = DummyGenerator.getInstance(),
) {
  val startRegex: Regex by lazy { Regex(Regex.escape(start)) }
  val endRegex: Regex by lazy { Regex(Regex.escape(end)) }
}

/**
 * Defines a custom language with its parsing configuration.
 *
 * @property baseLanguage Optional base language to extend (e.g., "markdown", "plaintext")
 * @property fileExtensions Optional list of file extensions associated with this language
 * @property ignorePatterns List of inline patterns to ignore or replace
 * @property blockPatterns List of block patterns (start/end delimiters)
 */
data class CustomLanguageDefinition(
  val baseLanguage: String? = null,
  val fileExtensions: List<String> = emptyList(),
  val ignorePatterns: List<IgnorePattern> = emptyList(),
  val blockPatterns: List<BlockPattern> = emptyList(),
)

/**
 * Utility object for converting glob patterns to regex.
 *
 * Supports the following glob syntax:
 * - `*` matches any characters (non-greedy) - equivalent to `.*?`
 * - `**` matches any characters (greedy) - equivalent to `.*`
 * - `?` matches any single character - equivalent to `.`
 * - `\` escapes the next character
 * - All other characters are treated as literals
 */
object GlobToRegex {
  /**
   * Converts a glob pattern to a regex pattern string.
   *
   * @param glob The glob pattern to convert
   * @return The equivalent regex pattern string
   */
  fun convert(glob: String): String {
    val result = StringBuilder()
    var i = 0

    while (i < glob.length) {
      val c = glob[i]

      when {
        // Escape sequence
        c == '\\' && i + 1 < glob.length -> {
          result.append(Regex.escape(glob[i + 1].toString()))
          i += 2
        }
        // ** for greedy match
        c == '*' && i + 1 < glob.length && glob[i + 1] == '*' -> {
          result.append(".*")
          i += 2
        }
        // * for non-greedy match
        c == '*' -> {
          result.append(".*?")
          i++
        }
        // ? for single character
        c == '?' -> {
          result.append(".")
          i++
        }
        // Escape regex special characters
        else -> {
          result.append(Regex.escape(c.toString()))
          i++
        }
      }
    }

    return result.toString()
  }
}

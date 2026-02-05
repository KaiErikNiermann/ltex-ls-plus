/* Copyright (C) 2019-2025
 * Julian Valentin, Daniel Spitzer, LTeX+ Development Community
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.bsplines.ltexls.parsing.custom

import kotlin.test.Test
import kotlin.test.assertEquals

class GlobToRegexTest {
  @Test
  fun testSimpleGlob() {
    // Single asterisk matches any characters (non-greedy)
    val regex = Regex(GlobToRegex.convert("a*b"))
    assertEquals(true, regex.matches("ab"))
    assertEquals(true, regex.matches("aXb"))
    assertEquals(true, regex.matches("aXYZb"))
    assertEquals(false, regex.matches("ac"))
  }

  @Test
  fun testDoubleAsterisk() {
    // Double asterisk matches any characters (greedy)
    val regex = Regex(GlobToRegex.convert("a**b"))
    assertEquals(true, regex.matches("ab"))
    assertEquals(true, regex.matches("aXb"))
    assertEquals(true, regex.matches("aXYZb"))
  }

  @Test
  fun testQuestionMark() {
    // Question mark matches single character
    val regex = Regex(GlobToRegex.convert("a?b"))
    assertEquals(true, regex.matches("aXb"))
    assertEquals(false, regex.matches("ab"))
    assertEquals(false, regex.matches("aXYb"))
  }

  @Test
  fun testEscaping() {
    // Backslash escapes the next character
    val regex1 = Regex(GlobToRegex.convert("a\\*b"))
    assertEquals(true, regex1.matches("a*b"))
    assertEquals(false, regex1.matches("aXb"))

    val regex2 = Regex(GlobToRegex.convert("a\\?b"))
    assertEquals(true, regex2.matches("a?b"))
    assertEquals(false, regex2.matches("aXb"))
  }

  @Test
  fun testSpecialCharacters() {
    // Special regex characters should be escaped
    val regex1 = Regex(GlobToRegex.convert("{{*}}"))
    assertEquals(true, regex1.containsMatchIn("test {{template}} text"))
    assertEquals(false, regex1.containsMatchIn("no braces here"))

    val regex2 = Regex(GlobToRegex.convert("[[*]]"))
    assertEquals(true, regex2.containsMatchIn("wiki [[link]] text"))

    val regex3 = Regex(GlobToRegex.convert("(*)"))
    assertEquals(true, regex3.containsMatchIn("parens (content) here"))
  }

  @Test
  fun testComplexPattern() {
    // Mix of glob features
    val regex = Regex(GlobToRegex.convert("prefix*middle?suffix"))
    assertEquals(true, regex.matches("prefixXYZmiddleAsuffix"))
    assertEquals(true, regex.matches("prefixmiddleXsuffix"))
    assertEquals(false, regex.matches("prefixmiddlesuffix")) // missing ? char
  }

  @Test
  fun testRegexFromGlob() {
    // Test that the resulting regex actually works
    val regex = Regex(GlobToRegex.convert("{{*}}"))
    assertEquals(true, regex.containsMatchIn("This is {{template}} text"))
    assertEquals(false, regex.containsMatchIn("No templates here"))

    val regex2 = Regex(GlobToRegex.convert("[[*|*]]"))
    assertEquals(true, regex2.containsMatchIn("Wiki link: [[Page|Display]]"))
  }
}

/* Copyright (C) 2019-2025
 * Julian Valentin, Daniel Spitzer, LTeX+ Development Community
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package org.bsplines.ltexls.parsing.custom

import org.bsplines.ltexls.parsing.CodeFragment
import org.bsplines.ltexls.parsing.CodeFragmentizer
import org.bsplines.ltexls.settings.Settings
import kotlin.test.Test
import kotlin.test.assertEquals

class CustomFragmentizerTest {
  @Test
  fun testStandaloneCustomLanguage() {
    val definition = CustomLanguageDefinition()
    val settings = Settings(
      _customLanguages = mapOf("my-lang" to definition),
    )

    val fragmentizer = CodeFragmentizer.create("my-lang", settings)
    val fragments = fragmentizer.fragmentize("Hello world", settings)

    assertEquals(1, fragments.size)
    assertEquals("my-lang", fragments[0].codeLanguageId)
    assertEquals("Hello world", fragments[0].code)
  }

  @Test
  fun testCustomLanguageWithBaseMarkdown() {
    val definition = CustomLanguageDefinition(
      baseLanguage = "markdown",
    )
    val settings = Settings(
      _customLanguages = mapOf("my-markdown" to definition),
    )

    val fragmentizer = CodeFragmentizer.create("my-markdown", settings)
    val fragments: List<CodeFragment> = fragmentizer.fragmentize(
      "# Heading\n\nText\n",
      settings,
    )

    // Should delegate to markdown fragmentizer
    assertEquals("my-markdown", fragments[0].codeLanguageId)
  }

  @Test
  fun testUnknownLanguageFallback() {
    // Without custom language definition, unknown language should fall back to plaintext
    val settings = Settings()
    val fragmentizer = CodeFragmentizer.create("unknown-lang", settings)

    // Should create a plaintext fragmentizer (with warning)
    val fragments = fragmentizer.fragmentize("Hello world", settings)
    assertEquals(1, fragments.size)
  }

  @Test
  fun testCustomLanguageInEnabled() {
    // Custom languages should work even if not in the default enabled set
    val definition = CustomLanguageDefinition(
      ignorePatterns = listOf(
        IgnorePattern(
          pattern = "\\{\\{.*?\\}\\}",
          type = IgnorePattern.PatternType.Regex,
          action = IgnorePattern.Action.Ignore,
        ),
      ),
    )
    val settings = Settings(
      _enabled = setOf("my-wiki"),
      _customLanguages = mapOf("my-wiki" to definition),
    )

    val fragmentizer = CodeFragmentizer.create("my-wiki", settings)
    val fragments = fragmentizer.fragmentize("Text with {{template}}", settings)

    assertEquals(1, fragments.size)
    assertEquals("my-wiki", fragments[0].codeLanguageId)
  }
}

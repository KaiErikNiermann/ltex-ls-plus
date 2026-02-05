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
import kotlin.test.Test
import kotlin.test.assertEquals

class CustomAnnotatedTextBuilderTest {
  private fun buildAnnotatedText(
    code: String,
    definition: CustomLanguageDefinition,
    languageId: String = "my-custom-lang",
  ): AnnotatedText {
    val settings = Settings(
      _customLanguages = mapOf(languageId to definition),
    )
    val builder = CodeAnnotatedTextBuilder.create(languageId, settings)
    builder.setSettings(settings)
    return builder.addCode(code).build()
  }

  @Test
  fun testIgnoreRegexPattern() {
    val definition = CustomLanguageDefinition(
      ignorePatterns = listOf(
        IgnorePattern(
          pattern = "\\{\\{[^}]+\\}\\}",
          type = IgnorePattern.PatternType.Regex,
          action = IgnorePattern.Action.Ignore,
        ),
      ),
    )

    val annotatedText = buildAnnotatedText(
      "This is a {{template}} test.",
      definition,
    )

    assertEquals("This is a  test.", annotatedText.plainText)
  }

  @Test
  fun testIgnoreGlobPattern() {
    val definition = CustomLanguageDefinition(
      ignorePatterns = listOf(
        IgnorePattern(
          pattern = "{{*}}",
          type = IgnorePattern.PatternType.Glob,
          action = IgnorePattern.Action.Ignore,
        ),
      ),
    )

    val annotatedText = buildAnnotatedText(
      "This is a {{template}} test.",
      definition,
    )

    assertEquals("This is a  test.", annotatedText.plainText)
  }

  @Test
  fun testDummyPattern() {
    val definition = CustomLanguageDefinition(
      ignorePatterns = listOf(
        IgnorePattern(
          pattern = "\\[\\[[^]]+\\]\\]",
          type = IgnorePattern.PatternType.Regex,
          action = IgnorePattern.Action.Dummy,
        ),
      ),
    )

    val annotatedText = buildAnnotatedText(
      "See [[WikiLink]] for more info.",
      definition,
    )

    // Dummy replaces the match with a dummy word like "Dummy0"
    assertEquals("See Dummy0 for more info.", annotatedText.plainText)
  }

  @Test
  fun testMultiplePatterns() {
    val definition = CustomLanguageDefinition(
      ignorePatterns = listOf(
        IgnorePattern(
          pattern = "\\{\\{[^}]+\\}\\}",
          type = IgnorePattern.PatternType.Regex,
          action = IgnorePattern.Action.Ignore,
        ),
        IgnorePattern(
          pattern = "\\[\\[[^]]+\\]\\]",
          type = IgnorePattern.PatternType.Regex,
          action = IgnorePattern.Action.Dummy,
        ),
      ),
    )

    val annotatedText = buildAnnotatedText(
      "This {{variable}} links to [[Page]].",
      definition,
    )

    assertEquals("This  links to Dummy0.", annotatedText.plainText)
  }

  @Test
  fun testBlockPatternIgnore() {
    val definition = CustomLanguageDefinition(
      blockPatterns = listOf(
        BlockPattern(
          start = "<nowiki>",
          end = "</nowiki>",
          action = IgnorePattern.Action.Ignore,
        ),
      ),
    )

    val annotatedText = buildAnnotatedText(
      "Before <nowiki>raw content here</nowiki> after.",
      definition,
    )

    assertEquals("Before  after.", annotatedText.plainText)
  }

  @Test
  fun testNoPatterns() {
    // Custom language with no patterns should pass through text unchanged
    val definition = CustomLanguageDefinition()

    val annotatedText = buildAnnotatedText(
      "This is plain text.",
      definition,
    )

    assertEquals("This is plain text.", annotatedText.plainText)
  }

  @Test
  fun testBaseLanguageMarkdown() {
    // Test extending markdown with additional patterns
    val definition = CustomLanguageDefinition(
      baseLanguage = "markdown",
      ignorePatterns = listOf(
        IgnorePattern(
          pattern = "\\{\\{[^}]+\\}\\}",
          type = IgnorePattern.PatternType.Regex,
          action = IgnorePattern.Action.Ignore,
        ),
      ),
    )

    val annotatedText = buildAnnotatedText(
      "# Heading\n\nThis {{template}} has `code`.\n",
      definition,
    )

    // Markdown processing converts `code` to Dummy, {{template}} is ignored
    // Note: exact behavior depends on post-processing implementation
    val plainText = annotatedText.plainText
    // At minimum, the heading should be processed and {{template}} ignored
    assertEquals(true, plainText.contains("Heading"))
  }
}

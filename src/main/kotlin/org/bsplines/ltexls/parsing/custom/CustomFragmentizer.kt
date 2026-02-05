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

/**
 * A fragmentizer for custom user-defined languages.
 *
 * This fragmentizer supports delegation to a base language fragmentizer
 * when the custom language extends an existing language.
 *
 * @property codeLanguageId The language ID of the custom language
 * @property baseFragmentizer Optional base fragmentizer to delegate to
 * @property definition The custom language definition
 */
class CustomFragmentizer(
  codeLanguageId: String,
  private val baseFragmentizer: CodeFragmentizer? = null,
  @Suppress("unused")
  private val definition: CustomLanguageDefinition,
) : CodeFragmentizer(codeLanguageId) {
  override fun fragmentize(
    code: String,
    originalSettings: Settings,
  ): List<CodeFragment> {
    // If we have a base fragmentizer, delegate to it but preserve our custom language ID
    // The base fragmentizer handles magic comments and other language-specific fragmentization
    if (baseFragmentizer != null) {
      val baseFragments = baseFragmentizer.fragmentize(code, originalSettings)
      // Replace the base language ID with our custom language ID
      // but keep "nop" fragments as-is (they are magic comment fragments)
      return baseFragments.map { fragment ->
        if (fragment.codeLanguageId == "nop") {
          fragment
        } else {
          fragment.copy(codeLanguageId = codeLanguageId)
        }
      }
    }

    // For standalone custom languages (no base), just return a single fragment
    return listOf(CodeFragment(codeLanguageId, code, 0, originalSettings))
  }
}

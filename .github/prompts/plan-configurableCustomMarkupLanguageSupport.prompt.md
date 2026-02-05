# Plan: Configurable Custom Markup Language Support

Add user-configurable markup language definitions supporting regex + glob patterns, base language inheritance, and file extension mapping — enabling arbitrary markup support without code changes.

## Steps

1. **Create pattern utilities and data models** in new file [parsing/custom/CustomLanguageSupport.kt](src/main/kotlin/org/bsplines/ltexls/parsing/custom/CustomLanguageSupport.kt) — Define `IgnorePattern` (regex/glob, action), `CustomLanguageDefinition` (baseLanguage, patterns list, file extensions), and a `GlobToRegex` utility that converts simplified patterns like `{{*}}` to regex `\{\{.*?\}\}`.

2. **Extend `Settings` class** in [Settings.kt](src/main/kotlin/org/bsplines/ltexls/settings/Settings.kt) — Add `customLanguages: Map<String, CustomLanguageDefinition>` property; parse in `fromJson()` following the existing `markdownNodes`/`latexCommands` pattern; add custom IDs to enabled set automatically.

3. **Create `CustomAnnotatedTextBuilder`** in [parsing/custom/CustomAnnotatedTextBuilder.kt](src/main/kotlin/org/bsplines/ltexls/parsing/custom/) — Extend `CharacterBasedCodeAnnotatedTextBuilder`; apply user-defined regex patterns with ignore/dummy actions; support wrapping a base builder (e.g., Markdown) and post-processing its output with additional patterns.

4. **Create `CustomFragmentizer`** in [parsing/custom/CustomFragmentizer.kt](src/main/kotlin/org/bsplines/ltexls/parsing/custom/) — Extend `RegexCodeFragmentizer`; delegate to base language fragmentizer when `baseLanguage` is set; handle block-level ignore patterns (start/end delimiters).

5. **Modify factory methods to check settings first** — In `CodeFragmentizer.create()` and `CodeAnnotatedTextBuilder.create()`, the issue is settings aren't passed at construction. Change signatures to `create(codeLanguageId: String, settings: Settings?)` and update call sites in [DocumentChecker.kt](src/main/kotlin/org/bsplines/ltexls/server/DocumentChecker.kt) to pass settings; check `settings.customLanguages` before the hardcoded `when` block.

6. **Add tests and documentation** — Create [parsing/custom/CustomAnnotatedTextBuilderTest.kt](src/test/kotlin/org/bsplines/ltexls/parsing/custom/) with cases for regex patterns, glob patterns, and base language extension; document JSON schema for `ltex.customLanguages` in README.

## Further Considerations

1. **Glob pattern syntax specifics?** — Suggest: `*` = `.*?` (non-greedy), `?` = `.`, `**` = `.*` (greedy), literal escaping with `\`; or adopt an existing standard like gitignore/minimatch?

2. **Base language composition order?** — Run base builder first then apply custom patterns (post-processing), or interleave during parsing? Post-processing is simpler but may miss context; recommend post-processing for v1.

3. **Settings JSON structure proposal** — Does this look right?
   ```json
   {
     "ltex.customLanguages": {
       "my-wiki": {
         "baseLanguage": "markdown",
         "fileExtensions": [".wiki", ".mywiki"],
         "ignorePatterns": [
           {"pattern": "{{*}}", "type": "glob", "action": "ignore"},
           {"pattern": "\\[\\[.*?\\]\\]", "type": "regex", "action": "dummy"}
         ],
         "blockPatterns": [
           {"start": "<nowiki>", "end": "</nowiki>", "action": "ignore"}
         ]
       }
     }
   }
   ```

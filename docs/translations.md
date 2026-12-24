# Translations

## Languages

English (`values/`) plus ca, cs, de, el, es, et, fr, he, hu, it, ja, nb, nl, pl, pt-BR, pt-PT, ro,
ru, sk, sv, tr, uk, zh-CN and zh-TW (regions as `values-pt-rBR`).

- Hebrew is kept as `values-iw`, the code Android still reports. Browsers ask for `he`, so
  `core:resources` builds an identical `values-he` in the build, never in the repository.
- Android lays RTL languages out by itself; the web app sets the layout direction and
  `<html dir>` from `isRightToLeft`.
- A new language needs `values-<tag>/strings.xml`, its tag in `AppLanguages` and in
  `locales_config.xml`; `LocalesConfigTest` fails until all three match.
- Long texts in `files/` (changelog, licenses) stay English.

## Workflow

- Strings live in `core:resources` and the Android resources of `apps/shared` and `apps/wear`.
- A new or changed English string comes with its translation into every language in the same
  change, by the rules below: in each `values-<tag>/strings.xml` and uploaded to Transifex
  (https://app.transifex.com/patzly/grocy-kmp/) with the English source, so the next sync keeps
  it. Translators there refine existing translations instead of starting from nothing.
- Transifex pushes a language into the repository once more than 80 % are translated; edits only
  in the repository are overwritten by that sync.
- Changing an English string keeps its key; Transifex marks it untranslated everywhere, old
  translations no longer apply. The change therefore uploads new translations for all languages
  too.
- Every file is in Android's format, also those of `core:resources`: `'` and `"` are escaped, or
  Transifex rejects the file. The build removes the escapes in the copy Compose reads.

## Rules for translators

- Use the terms of Grocy's web frontend in that language (`localization/<language>/*.po` in the
  Grocy repository), so app and web say the same.
- Address the user informally where apps in that language do (German "du", also Dutch, Swedish,
  Norwegian, Catalan, Spanish, Italian, Portuguese, Polish, Hungarian, Estonian, Chinese "你").
  Keep the formal form where it is the convention (French "vous", Czech, Slovak, Greek, Russian,
  Ukrainian, Turkish, Romanian like Grocy's "Adăugați"; Romanian buttons and menu items use the
  short form like Grocy's "Salvează"). Hebrew and Japanese use impersonal phrasing.
- Precise and compact, one term per thing in the whole file. Chores and batteries are
  "recorded", never "followed"; overdue, expired and spoiled stay three distinct words.
- The slogan "ERP beyond your fridge" stays English. Home Assistant's "Long-lived access token"
  uses the name Home Assistant shows in that language. German "theme" is "Farbschema".
- Keep every placeholder (`%1$s`); `translatable="false"` strings are left out.

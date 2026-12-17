# Translations

Languages and the rules for writing a translation. Moved from CLAUDE.md.

Translations: English (`values/`) plus the languages of grocy-android's app resources (ca, cs,
de, el, es, et, fr, he, hu, it, ja, nb, nl, pl, pt-BR, pt-PT, ru, sk, sv, tr, uk, zh-CN,
zh-TW; regions as `values-pt-rBR`). Hebrew is kept as `values-iw`, the old code Android still
reports (Compose Resources match exactly); browsers ask for `he`, so `core:resources` builds an
identical `values-he` from it (`composeResourcesWithHebrew`, never in the repository). The
Android `localeFilters` include `iw` too. Android lays RTL languages out right to left by
itself, the web app sets `LocalLayoutDirection` and `<html dir>` from `isRightToLeft`
(core:model).

## Workflow: English here, everything else in Transifex

Since the first release candidate (1.0.0-rc1) every language was reviewed once more, and from
then on the repository only changes English:

- New or changed strings are written in `values/strings.xml` (and the Android resources of
  `apps/shared` and `apps/wear`) only. Transifex picks them up as source strings.
- Every other language is edited only in Transifex
  (https://app.transifex.com/patzly/grocy-kmp/), by volunteer translators and reviewers;
  Transifex pushes a language's files into the repository once it is translated to more than
  80 %. They are never edited here by hand. A fix to a
  translation goes to Transifex, or it is overwritten by the next pull.
- `transifex.yml` in the repository root lists the three sources (`core:resources`, the Android
  resources of `apps/shared` and `apps/wear`) and maps Transifex's codes to the resource
  qualifiers, Hebrew `he` to `iw`. Downloads hold only translated strings.
- Every file is in Android's format, also those of `core:resources`: `'` and `"` are escaped
  (`\'`, `\"`), or Transifex rejects the file (`LocalesConfigTest`). Compose Resources would
  show the backslash, so `composeResourcesWithHebrew` removes the escapes of `' " @ ?` in its
  copy, which is what Compose reads.
- Changing an English string keeps its key: Transifex marks the string as untranslated in
  every language by itself.
- Until a language has its translation of a new or changed string, the app shows English there.

Rules for translators (also for a translation written for a new language before it goes to
Transifex):

- Use the terms of Grocy's own web frontend, from its translation in the Grocy repository
  (`localization/<language>/*.po`, e.g. "API-Schlüssel verwalten", "Bestand",
  "Hausarbeiten", "Einkaufszettel"), so the app and the web UI say the same.
- Address the user informally where software in that language does (German always "du",
  even where Grocy's web frontend says "Sie"; also Dutch, Swedish, Norwegian, Catalan,
  Spanish, Italian, Portuguese, Polish, Hungarian, Estonian, Chinese "你", ...). Keep the formal
  form where it is the convention of apps (French "vous", Czech, Slovak, Greek, Russian,
  Ukrainian, Turkish); Hebrew and Japanese use impersonal phrasing.
- Precise and compact: one term per thing in the whole file (e.g. one word for product,
  journal, undo), chores and batteries are "recorded", never "followed"; overdue, expired and
  spoiled stay three distinct words; start screen sentences name what they count.
- The slogan "ERP beyond your fridge" stays English. Home Assistant's "Long-lived access token"
  uses the name Home Assistant itself shows in that language (German
  "Long-Lived-Access-Token"). German "theme" is "Farbschema".
- Keep every placeholder (`%1$s`); leave out `translatable="false"` strings.
- A new language: `values-<tag>/strings.xml`, its tag in `AppLanguages` and in
  `locales_config.xml`; `LocalesConfigTest` fails until all three match.
- Long texts in `files/` (changelog, licenses) have no language qualifiers and stay English.
- The few Android resources of `apps/shared` (the widgets' names in the picker) are translated the
  same way, Hebrew only as `values-iw`, apostrophes escaped (`\'`) as Android needs.

# Translations

Languages and the rules for writing a translation. Moved from CLAUDE.md.

Translations: English (`values/`) plus the languages of grocy-android's app resources (ca, cs,
de, el, es, et, fr, he, hu, it, ja, nb, nl, pl, pt-BR, pt-PT, ru, sk, sv, tr, uk, zh-CN,
zh-TW; regions as `values-pt-rBR`). Hebrew exists twice, `values-he` (browsers) and an
identical `values-iw` (Android still reports the old code, Compose Resources match exactly);
the Android `localeFilters` include `iw` too. Android lays RTL languages out right to left by
itself, the web app sets `LocalLayoutDirection` and `<html dir>` from `isRightToLeft`
(core:model).

## Workflow: English here, everything else in Transifex

Since the first release candidate (1.0.0-rc1) every language was reviewed once more, and from
then on the repository only changes English:

- New or changed strings are written in `values/strings.xml` (and `apps/shared`'s Android
  resources) only. Transifex picks them up as source strings.
- Every other language is edited only in Transifex, by translators and reviewers; its files are
  pulled back into the repository as they come, never edited here by hand. A fix to a
  translation goes to Transifex, or it is overwritten by the next pull.
- `values-iw` is not a Transifex language: after a pull it is copied from `values-he`.
- Changing an English string whose meaning changes needs a new key, so Transifex asks for a new
  translation instead of keeping the old one.
- Until a language has its translation of a new string, the app shows English there.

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

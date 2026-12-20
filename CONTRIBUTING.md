# Contributing to Grocy KMP

Thanks for wanting to help!

## Reporting bugs and ideas

Open an [issue](https://github.com/patzly/grocy-kmp/issues) with the app version, the platform
(Android, Wear OS or web) and your Grocy version. For bugs, write the steps that lead to it and
what you expected instead. If the app crashed, add the log from the menu of the settings
("Show logcat" on Android, "Show log" on the web).

Grocy KMP follows Grocy's web frontend, so a wish for something Grocy itself does not have
belongs to [Grocy](https://github.com/grocy/grocy) first.

## Translations

Translations are done on [Transifex](https://app.transifex.com/patzly/grocy-kmp/), never through
pull requests: files in the repository are overwritten by the next sync. The rules for
translators are in [docs/translations.md](docs/translations.md).

## Code

1. Read [AGENTS.md](AGENTS.md). Despite its name it is the guide for everyone who changes the
   code: the rules every change follows, the build commands, the module layout. The matching file
   in [docs/](docs/) explains the area you work on.
2. For anything bigger than a small fix, open an issue first, so we can agree on the way before
   you spend time on it.
3. Every change comes with tests, and `./gradlew allTests` passes before you open the pull
   request.
4. Only edit English strings (`values/strings.xml`); the other languages come from Transifex.

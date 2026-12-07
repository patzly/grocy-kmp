# Triage aller Issues und PRs von patzly/grocy-android

Stand 2026-12-06. Je Eintrag: Status für grocy-kmp. Die 191 Transifex-Übersetzungs-PRs sind
weggelassen (alle ohne Belang, Übersetzungen laufen neu).

Status:

- **Erledigt (A1 … F2):** in dieser Runde umgesetzt oder geprüft. Was genau, steht beim Punkt in
  `plan-grocy-android.md`.
- **Schon erledigt:** war in grocy-kmp schon vorher gelöst.
- **Bewusst nicht:** absichtlich nicht umgesetzt (Grocy-Parität oder Produktentscheidung).
- **Ohne Belang:** Fehler der alten Codebasis, Fragen, Duplikate, Release- und Store-Themen.

## Nicht erledigt

### Offen

Keine.

### Bewusst nicht umgesetzt

| # | Art | Zustand alt | Titel | Status in grocy-kmp |
|---|---|---|---|---|
| 53 | Issue | closed | Feature Request: Local Network setting | Bewusst nicht (D1) |
| 120 | Issue | closed | Filter by product group like in web interface | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 133 | PR | merged | Translate '/app/src/main/res/values/strings.xml' in 'de' | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 176 | Issue | closed | Option for changing start screen | Bewusst nicht (F3) |
| 194 | Issue | closed | Feature Request: Option to use default font | Bewusst nicht (D2) |
| 251 | Issue | closed | Add connection option for Local Lan and External connection. | Bewusst nicht (D1) |
| 342 | Issue | closed | [Feature request] Add database support government food warnings | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 389 | Issue | closed | Google assistant integration | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 411 | Issue | closed | On purchase page give the ability to create new products later | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 443 | Issue | closed | Show description field of an item in shopping list | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 477 | Issue | closed | Support for multiple servers/IPs | Bewusst nicht (D1) |
| 482 | Issue | closed | Option to delete product when swiping to the right | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 531 | Issue | open | Substitute button while in shopping mode | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 539 | Issue | closed | Feature: Setup Wizard for new Grocy Installs | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 541 | Issue | closed | Ignore same barcodes on purchase | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 542 | Issue | closed | User manual (interactive markdown page) | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 556 | Issue | closed | General web scraper feature | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 648 | Issue | closed | Feature request: disable quickmode | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 649 | Issue | closed | Stop scan when not in stock | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 659 | Issue | closed | Request: Quick consume return to main screen after X seconds | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 663 | Issue | closed | Extra Field options > Extend possibilities | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 667 | Issue | open | Remove items in stock from shopping list automatically? | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 677 | Issue | closed | Take Quick Consume Amount from Product instead from Barcode | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 715 | Issue | closed | Request: auto grouping | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 717 | Issue | closed | Initial HTML CardView height not working sometimes | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 763 | Issue | open | [usability] [UI] price setting with automated decimal point | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 769 | Issue | closed | [minor,UI] allow sorting "inventory" and "grocy products" by "added date" | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 783 | Issue | open | Make inital page configurable | Bewusst nicht (F3) |
| 812 | Issue | closed | Shopping list reordering | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 815 | Issue | open | Additional quantity multiplier field on Purchase | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 890 | Issue | open | [Feature suggestion] connect to barcode buddy | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 895 | Issue | open | Server info for On and Off network | Bewusst nicht (D1) |
| 910 | Issue | open | summarize items on shopping list | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 917 | Issue | open | {Feature Request} Sort shopping list by both store and product group at the same | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 927 | Issue | open | Add option to use system default font | Bewusst nicht (D2) |
| 942 | Issue | open | access app data / sync the other way | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 947 | Issue | open | Feature Request: AI image recognition for product name, "best before date", weig | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 960 | Issue | open | Integrate crash reporting library (e.g. get reports via mail) | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 961 | Issue | open | Suggestion: Add grid lines and more fields to the Shopping list view | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 1010 | Issue | open | Master data/Stammdaten show Product group: un-grouped | Bewusst nicht (Grocy-Parität, A7) |

## Alle Einträge

| # | Art | Zustand alt | Titel | Status in grocy-kmp |
|---|---|---|---|---|
| 1 | Issue | closed | Crash after login | Ohne Belang: Fehler der alten Codebasis |
| 2 | Issue | closed | Fix contrast of text on theme colors | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 3 | Issue | closed | Implement open food facts API | Schon erledigt |
| 4 | Issue | closed | Sign release APK with signature v1 and v2 | Ohne Belang: Fehler der alten Codebasis |
| 5 | Issue | closed | Any chance for an option to use the app offline? | Schon erledigt |
| 6 | Issue | closed | Can't login: Cleartext HTTP traffic not permitted | Schon erledigt |
| 7 | Issue | closed | Implement translation contribution possibility | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 8 | Issue | closed | Improve bottom app bar scroll behavior | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 9 | Issue | closed | Add in-app help | Schon erledigt |
| 10 | Issue | closed | Fix sorting of ungrouped items in shopping lists | Ohne Belang: Fehler der alten Codebasis |
| 11 | Issue | closed | Make feedback, about and help accessible from login screen | Schon erledigt |
| 12 | Issue | closed | I don't get how barcode scan works... | Ohne Belang: Frage/Support |
| 13 | Issue | closed | Scanning to Purchase should respect the factor for quantity unit purchase and qu | Schon erledigt |
| 14 | PR | merged | Purchase Scans Respect Settings for Quantity Unit Purchase and Quantity Unit Sto | Schon erledigt |
| 15 | Issue | closed | Feature Request: Self-signed certificates | Schon erledigt |
| 16 | Issue | closed | Right area too empty | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 17 | Issue | closed | Can't open camera: java.lang.NullPointerException | Ohne Belang: Fehler der alten Codebasis |
| 18 | Issue | closed | Allow landscape mode and orientation change for scanning | Schon erledigt |
| 19 | Issue | closed | Ferature Request: Offline mode with sync for shopping list | Schon erledigt |
| 20 | Issue | closed | Port selection non functioning | Ohne Belang: Fehler der alten Codebasis |
| 21 | Issue | closed | Feature Request: In-Store UX | Schon erledigt |
| 22 | PR | merged | Add a Codacy badge to README.md | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 23 | Issue | closed | Heavy RAM usage when scrolling up and down in Recyclerviews | Ohne Belang: Fehler der alten Codebasis |
| 24 | Issue | closed | 1.4.0 Release crashes doing anything, even on demo server. | Ohne Belang: Fehler der alten Codebasis |
| 25 | Issue | closed | Autoscan date | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 26 | Issue | closed | Refreshing the shopping list UI every 10 seconds results in skipping back to the | Schon erledigt |
| 27 | Issue | closed | Opening the app after initial setup crashes | Ohne Belang: Fehler der alten Codebasis |
| 28 | Issue | closed | Setting for screen always on in shopping mode | Schon erledigt |
| 47 | Issue | closed | Shopping list is unusable after using in offline mode | Ohne Belang: Fehler der alten Codebasis |
| 48 | Issue | closed | Improvie API URL matcher | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 52 | Issue | closed | Consume partial amount | Ohne Belang: Fehler der alten Codebasis |
| 53 | Issue | closed | Feature Request: Local Network setting | Bewusst nicht (D1) |
| 54 | Issue | closed | App crashes in dark mode | Ohne Belang: Fehler der alten Codebasis |
| 55 | Issue | closed | Feature request: Barcode scan with front camera | Erledigt (B3) |
| 58 | Issue | closed | Not a valid grocy instance | Ohne Belang: Frage/Support |
| 59 | Issue | closed | Feature request: Translation to Norwegian | Schon erledigt |
| 60 | PR | merged | Fixes a crash which occured after toggling dark mode in app settings | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 65 | PR | closed | Added dutch translation | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 70 | Issue | closed | App crashes when trying to edit Masterdata/Products | Ohne Belang: Fehler der alten Codebasis |
| 71 | Issue | closed | iOS version please! | Ohne Belang: Frage/Support |
| 72 | Issue | closed | External barcode scanner | Schon erledigt |
| 73 | Issue | closed | App Crashes when typing just a period in the price field. | Ohne Belang: Fehler der alten Codebasis |
| 74 | Issue | closed | Migrate to new Activity Result APIs in AndroidX | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 75 | Issue | closed | Move in-app help to new FAQ.md file | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 81 | Issue | closed | Add option to fully expand bottom sheets in landscape mode | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 82 | PR | closed | Grocy 3.0.0 | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 83 | PR | closed | Quantityunits without nestedscroll | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 84 | Issue | closed | Full offline mode support | Schon erledigt |
| 95 | Issue | closed | Add to F-Droid | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 96 | Issue | closed | Consume fails often | Ohne Belang: Fehler der alten Codebasis |
| 101 | Issue | closed | Join grocy's Transifex | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 102 | Issue | closed | Fix layout for RTL languages | Schon erledigt |
| 103 | PR | merged | Typo fixed | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 108 | Issue | closed | Notification Alert for items that will be expiring in a few days | Schon erledigt |
| 111 | Issue | closed | Inconsistent behavior of web interface and app | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 112 | Issue | closed | Fix plurals | Schon erledigt |
| 115 | Issue | closed | Implement inventory feature | Schon erledigt |
| 116 | Issue | closed | Shopping scanning loses progress when screen is rotated | Schon erledigt |
| 117 | Issue | closed | In shopping/scanner mode, set amount | Schon erledigt |
| 118 | Issue | closed | App crashes on barcode scanner and settings page opening | Ohne Belang: Duplikat |
| 119 | Issue | closed | xx below min. stock amount inconsistency | Schon erledigt |
| 120 | Issue | closed | Filter by product group like in web interface | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 121 | Issue | closed | Adding products to stock via e-check | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 122 | Issue | closed | Shopping List: Auto-select shopping list when adding via app icon shortcut | Erledigt (B1) |
| 123 | Issue | closed | Shopping mode improvement: Also display done entries (maybe at the bottom) | Schon erledigt |
| 124 | Issue | closed | Consume: Error occured | Ohne Belang: Fehler der alten Codebasis |
| 125 | Issue | closed | Missing Certificate | Schon erledigt |
| 127 | PR | merged | improve formatting of fastlane app description | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 128 | Issue | closed | login via duckdns.org | Ohne Belang: Frage/Support |
| 129 | Issue | closed | Error: TransactionTooLargeException | Ohne Belang: Fehler der alten Codebasis |
| 130 | Issue | closed | SOCKS proxy support | Erledigt (B6) |
| 133 | PR | merged | Translate '/app/src/main/res/values/strings.xml' in 'de' | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 137 | Issue | closed | Inconsistency between time periods in app and on website | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 138 | Issue | closed | Icons / Pictograms for products | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 139 | Issue | closed | Display a warning on login if stock feature is disabled | Schon erledigt |
| 140 | Issue | closed | Implement stock journal page | Schon erledigt |
| 146 | Issue | closed | Duplicate products in master product edit page | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 147 | Issue | closed | Geschäft für Artikel | Ohne Belang: Frage/Support |
| 148 | Issue | closed | Add Recipes feature | Schon erledigt |
| 149 | Issue | closed | Manage Chores | Schon erledigt |
| 150 | Issue | closed | Error while loading the start page / stock overview | Ohne Belang: Fehler der alten Codebasis |
| 151 | Issue | closed | Add option in settings for timeout duration | Erledigt (B9) |
| 163 | Issue | closed | TLS 1.3 support for Android <= 9 | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 173 | Issue | closed | Add translators section in About | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 174 | Issue | closed | Items in RecyclerViews not recycling if in ScrollView | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 175 | Issue | closed | Select topmost input field by default | Schon erledigt |
| 176 | Issue | closed | Option for changing start screen | Bewusst nicht (F3) |
| 177 | PR | merged | Update DownloadHelper.java | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 178 | PR | closed | Update StockFragment.java | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 179 | Issue | closed | Move volatile items always to top of stock list like on server | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 180 | Issue | closed | Minimize transaction objects size between fragments | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 181 | Issue | closed | Stock overview: list not updating with swipe if missing filter is active | Ohne Belang: Fehler der alten Codebasis |
| 182 | Issue | closed | Implement new barcode system | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 183 | Issue | closed | Translation issue with plural forms | Schon erledigt |
| 184 | Issue | closed | Scan QR codes with login credentials | Schon erledigt |
| 185 | Issue | closed | Change compatible grocy version | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 194 | Issue | closed | Feature Request: Option to use default font | Bewusst nicht (D2) |
| 195 | Issue | closed | Confirm adding the same item twice | Schon erledigt |
| 196 | Issue | closed | Show compatibility warning after new incompatible version was found on Server | Erledigt (B7) |
| 211 | Issue | closed | Implement other languages name of product from OpenFoodFacts | Schon erledigt |
| 212 | Issue | closed | Implement master data overview page | Schon erledigt |
| 213 | Issue | closed | Empty state missing in shopping mode | Schon erledigt |
| 214 | Issue | closed | Product view loses data on rotation | Schon erledigt |
| 215 | Issue | closed | Show only availabe items in stock | Schon erledigt |
| 216 | Issue | closed | Is it possible to use an IP address instead of an URL | Ohne Belang: Frage/Support |
| 217 | Issue | closed | Option to set default scan mode | Schon erledigt |
| 218 | Issue | closed | Replace 'Server URL' string with 'Server address' | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 219 | Issue | closed | Purchase/Consume- If item name ending with space "theITEM ", you can't use it. | Ohne Belang: Fehler der alten Codebasis |
| 220 | Issue | closed | Extended product editing | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 221 | Issue | closed | Option to "Purchase all done items" | Schon erledigt |
| 222 | Issue | closed | Option to select default start screen | Ohne Belang: Duplikat |
| 223 | Issue | closed | Show update warning for server version | Erledigt (B7) |
| 224 | Issue | closed | Failed to edit product | Ohne Belang: Fehler der alten Codebasis |
| 225 | Issue | closed | Impossible to delete product from "Bulk purchase scan" and blocking all other pu | Ohne Belang: Fehler der alten Codebasis |
| 226 | Issue | closed | Crash on missing location id | Erledigt (A4) |
| 232 | Issue | closed | Master Products: Use OpenFoodFact for new products with barcode | Schon erledigt |
| 247 | Issue | closed | Remove extended product edit button | Ohne Belang: Fehler der alten Codebasis |
| 248 | Issue | closed | Different behavior than in server: Location filter in stock view | Ohne Belang: Fehler der alten Codebasis |
| 249 | Issue | closed | Using hass ingress for application login | Schon erledigt |
| 250 | Issue | closed | Allow self-signed certificates or use imported user certificates | Schon erledigt |
| 251 | Issue | closed | Add connection option for Local Lan and External connection. | Bewusst nicht (D1) |
| 252 | Issue | closed | latest version breaks local access? | Ohne Belang: Fehler der alten Codebasis |
| 253 | Issue | closed | Add Server address somewhere in infos | Schon erledigt |
| 254 | Issue | closed | Make due date and price optional in shopping basket | Ohne Belang: Frage/Support |
| 255 | Issue | closed | Not a valid Grocy instance | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 256 | Issue | open | Feature request: desktop widget | Schon erledigt |
| 257 | Issue | closed | Implement Open Beauty Facts API | Schon erledigt |
| 258 | Issue | closed | Problems when adding new item with Purchase barcode scanner? | Ohne Belang: Fehler der alten Codebasis |
| 259 | Issue | closed | Instead of purchase unit, stock unit is used | Ohne Belang: Duplikat |
| 260 | Issue | closed | Cannot buy fraction of product < 1 even if allowed on product page | Schon erledigt |
| 261 | Issue | closed | Enable some settings by default when creating a new product | Schon erledigt |
| 264 | Issue | closed | No factor applied when scanning new product | Ohne Belang: Duplikat |
| 265 | Issue | closed | Scanner UI improvement for QR codes (square) | Schon erledigt |
| 266 | Issue | closed | v2.0.0 Testing | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 272 | Issue | closed | Switch between multiple grocy instances | Schon erledigt |
| 273 | Issue | closed | Allow username:password in server URL | Erledigt (B5) |
| 274 | Issue | closed | feature request: consume all items of a recipe | Schon erledigt |
| 275 | Issue | closed | Test report | Ohne Belang: Fehler der alten Codebasis |
| 288 | Issue | closed | feature request: Please add support for NFC tags | Schon erledigt |
| 290 | PR | closed | Merge branch into master | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 291 | PR | merged | Merge 'dev' branch into master | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 294 | Issue | closed | Suggestion: Reduce margin around items | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 309 | Issue | closed | Use App with Home Assistant and Home Assistant Cloud | Ohne Belang: Frage/Support |
| 322 | Issue | closed | [v2.0.0] Update warning [fixed] + language settings [implemented] | Ohne Belang: Fehler der alten Codebasis |
| 330 | Issue | closed | [v2.0.0] alpha crash when selecting item to consume | Ohne Belang: Fehler der alten Codebasis |
| 331 | Issue | closed | [v2.0.0][fixed] Refreshing Master data -> Quantity Units Crash | Ohne Belang: Fehler der alten Codebasis |
| 332 | Issue | closed | [v2.0.0] Better help text for scan mode | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 333 | Issue | closed | [v2.0.0] [fixed] adding new product with "&" in it truncates product name | Ohne Belang: Fehler der alten Codebasis |
| 334 | Issue | closed | [v2.0.0] Barcode scanner view should not use full width in landscape mode | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 341 | Issue | closed | Shopping list sync loop under some circumstances | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 342 | Issue | closed | [Feature request] Add database support government food warnings | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 343 | Issue | closed | [v2.0.0] Crash when consume/purchase is started in scan mode | Ohne Belang: Duplikat |
| 344 | Issue | closed | [v2.0.0] Add feedback option to all settings fragments | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 345 | Issue | closed | [v2.0.0] "App not installed" with Alpha 1 | Ohne Belang: Frage/Support |
| 346 | Issue | closed | [v2.0.0] Apply localized grocy demo instace url on language change | Schon erledigt |
| 347 | Issue | closed | [v2.0.0][fixed] Crash when choosing a store for purchase. | Ohne Belang: Fehler der alten Codebasis |
| 348 | Issue | closed | [v2.0.0] Wrong QU plural form shown | Ohne Belang: Fehler der alten Codebasis |
| 349 | Issue | closed | [v2.0.0] The "Parent Product" field is not locked if the product is already a pa | Ohne Belang: Fehler der alten Codebasis |
| 350 | Issue | closed | Question: How to edit already translated strings on Transifex | Ohne Belang: Frage/Support |
| 351 | Issue | closed | [fixed] Crash on adding a date | Ohne Belang: Fehler der alten Codebasis |
| 352 | Issue | closed | Stock overview filtering discrepancy | Ohne Belang: Duplikat |
| 353 | Issue | closed | Missing external barcode database (OpenFoodFacts/OFF) | Schon erledigt |
| 354 | Issue | closed | Duplicate FR language in Transifex | Ohne Belang: Frage/Support |
| 355 | PR | merged | Remove total value calculation TODO comment | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 356 | Issue | closed | [fixed] Shopping list: Factor for unit multiplies on edit | Ohne Belang: Fehler der alten Codebasis |
| 357 | Issue | closed | Consume: Amount on stock smaller then standard | Schon erledigt |
| 358 | Issue | closed | Keep screen orientation during scanning | Schon erledigt |
| 359 | Issue | closed | Quick Consume amount not applied | Ohne Belang: Fehler der alten Codebasis |
| 360 | Issue | closed | [v2.0.0] [fixed] Language mix | Ohne Belang: Fehler der alten Codebasis |
| 361 | Issue | closed | [v2.0.0] [implemented] Keyboard hides bottomSheet buttons | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 362 | Issue | closed | [fixed] Shopping list notes: saving empty text field doesn't remove previous not | Ohne Belang: Fehler der alten Codebasis |
| 363 | Issue | closed | [v2.0.0-alpha03] [fixed] Updates to master data are pushed to the wrong server | Ohne Belang: Fehler der alten Codebasis |
| 364 | Issue | closed | [v2.0.0] [fixed] Language not applied | Ohne Belang: Fehler der alten Codebasis |
| 365 | Issue | closed | Menus are missing after login | Ohne Belang: Fehler der alten Codebasis |
| 366 | Issue | closed | White icons on white navigation bar with SDK 23 | Ohne Belang: Fehler der alten Codebasis |
| 367 | Issue | closed | [V2.0.0] Stock overview filter not filtering correctly | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 368 | Issue | closed | System Dark Mode override | Schon erledigt |
| 369 | Issue | closed | [v2.0 alpha 4]  open not an option on consume | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 370 | Issue | closed | Master data/Products: Filter not working | Ohne Belang: Fehler der alten Codebasis |
| 371 | Issue | closed | Sorting of umlaut | Erledigt (A7) |
| 372 | Issue | closed | [v2.0.0] [fixed] Portuguese variants not being applied | Ohne Belang: Fehler der alten Codebasis |
| 373 | Issue | closed | [fixed] Language change does not effect "shortcuts" | Ohne Belang: Fehler der alten Codebasis |
| 374 | Issue | closed | [v2.0.0] Scan Mode only works with one item | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 375 | Issue | closed | [v2.0.0] Searching for items via barcode not possible | Ohne Belang: Fehler der alten Codebasis |
| 376 | Issue | closed | Inconsistent estimate of stock value | Ohne Belang: Fehler der alten Codebasis |
| 377 | Issue | closed | Unable to connect to the server on a non-root location | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 378 | Issue | closed | Scanning issues | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 379 | Issue | closed | [v2.0 alpha 5] Possible to set font size in shopping mode? | Schon erledigt |
| 380 | Issue | closed | Shopping list bug | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 381 | Issue | closed | Unerwarteter Antwort-Code: 400 | Ohne Belang: Frage/Support |
| 382 | Issue | closed | Consume: Inactive Products | Ohne Belang: Fehler der alten Codebasis |
| 383 | Issue | closed | Delete Product does not work | Ohne Belang: Fehler der alten Codebasis |
| 384 | Issue | closed | Offline transactions with sync functionality | Schon erledigt |
| 385 | Issue | closed | Item Transfer | Schon erledigt |
| 386 | Issue | closed | Consume & open work but feedback is "error appeared" | Ohne Belang: Fehler der alten Codebasis |
| 387 | Issue | closed | Gets timeout error when trying to connect to grocy running on hass | Ohne Belang: Frage/Support |
| 388 | Issue | closed | Stock Overview request (2.0 for server 3.x) | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 389 | Issue | closed | Google assistant integration | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 390 | Issue | closed | Shortcut icon for stock overview is wrong | Erledigt (B1) |
| 391 | Issue | closed | Implement barcode page (on master product page) | Schon erledigt |
| 392 | Issue | closed | Show location for stock with next due date | Schon erledigt |
| 393 | Issue | closed | Change text for last intro page | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 394 | Issue | closed | Insert due date via keybord | Schon erledigt |
| 395 | Issue | closed | Add missing options from old settings to new settings page | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 396 | Issue | closed | Implement unit conversions page (on master product page) | Schon erledigt |
| 397 | Issue | closed | Disable features in app which are disabled on server | Schon erledigt |
| 398 | Issue | closed | Shoppinglist: inactive Products | Ohne Belang: Fehler der alten Codebasis |
| 399 | Issue | closed | Version 3.0.1 not supported | Erledigt (B7) |
| 400 | Issue | closed | Inventory: Due date mandatory | Ohne Belang: Fehler der alten Codebasis |
| 401 | Issue | closed | Implement purchase action on shopping list page | Schon erledigt |
| 402 | Issue | closed | Consumption order works only in default location | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 403 | Issue | closed | Implement stock entries page | Schon erledigt |
| 404 | Issue | closed | Product dropdown after scanning barcode | Ohne Belang: Fehler der alten Codebasis |
| 405 | Issue | closed | Save on top | Schon erledigt |
| 406 | Issue | closed | Default amount in shopping-list | Schon erledigt |
| 407 | Issue | closed | App Crash after Importing Server Details [v2.0.0 beta 1] | Ohne Belang: Fehler der alten Codebasis |
| 408 | Issue | closed | Barcode scanning not recognising products | Ohne Belang: Duplikat |
| 409 | Issue | closed | App can show old data if page loading was interrupted | Schon erledigt |
| 410 | Issue | closed | Pressing 'done' on keyboard in amount field starts quick mode even if it's off | Ohne Belang: Fehler der alten Codebasis |
| 411 | Issue | closed | On purchase page give the ability to create new products later | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 412 | Issue | closed | Languages with multiple plural forms | Schon erledigt |
| 413 | Issue | closed | Don't assume port 8123 during setup | Schon erledigt |
| 414 | Issue | closed | Missing "add barcode" button | Ohne Belang: Duplikat |
| 415 | Issue | closed | Add missing open-source licenses in "About" | Schon erledigt |
| 416 | Issue | closed | [2.0.0-beta01] Units in shopping list mixed, purchases wrong amount. | Ohne Belang: Fehler der alten Codebasis |
| 417 | Issue | closed | Cannot select log level on log page when logged out | Ohne Belang: Fehler der alten Codebasis |
| 418 | Issue | closed | Move some normal strings to plural strings | Ohne Belang: Fehler der alten Codebasis |
| 419 | Issue | closed | Shopping list always displays stock quantity unit | Ohne Belang: Fehler der alten Codebasis |
| 420 | Issue | closed | Add beta to play store for testing | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 421 | Issue | closed | 2nd search search window doesn't open | Ohne Belang: Fehler der alten Codebasis |
| 422 | Issue | closed | [v2.0.0-beta02] Invisible date picker in light theme | Ohne Belang: Fehler der alten Codebasis |
| 423 | Issue | closed | Disable automatic dark theme switch | Schon erledigt |
| 424 | Issue | closed | [v2.0.0-beta02] Inventory date picker keeps opening | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 425 | Issue | closed | Cannot scan login QR code with SDK below 24 | Ohne Belang: Fehler der alten Codebasis |
| 426 | Issue | closed | App crashes when trying to consume item | Ohne Belang: Fehler der alten Codebasis |
| 427 | Issue | closed | Openfoodfacts integration doesn't seem to be working | Ohne Belang: Duplikat |
| 428 | Issue | closed | OpenFoodFacts implementation not working in Beta | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 429 | Issue | closed | App language switcher | Schon erledigt |
| 430 | Issue | closed | Sort/group shopping list by store | Schon erledigt |
| 431 | Issue | closed | Make ready for grocy 3.1.0 | Erledigt (B7) |
| 432 | Issue | closed | Add error message for 403 response "no permission" | Schon erledigt |
| 433 | Issue | closed | [Workaround] App can't find product & "Could not upload barcode" | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 434 | Issue | closed | Show price in App | Schon erledigt |
| 435 | Issue | closed | Show tasklist overview in app | Schon erledigt |
| 436 | Issue | closed | network error (because inactive product) | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 437 | Issue | closed | Add backup feature for settings | Erledigt (B8) |
| 438 | Issue | closed | Add support for grocycodes | Schon erledigt |
| 439 | Issue | closed | Bug shopping mode | Ohne Belang: Fehler der alten Codebasis |
| 440 | Issue | closed | Possible to add a counter to subtract from stock amount when consuming? | Schon erledigt |
| 441 | PR | closed | Add Task list | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 442 | Issue | closed | App not accepting valid acme cert | Ohne Belang: Fehler der alten Codebasis |
| 443 | Issue | closed | Show description field of an item in shopping list | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 444 | PR | merged | Make message duration adjustable | Schon erledigt |
| 445 | Issue | closed | Product name doesn’t automatically fill | Ohne Belang: Duplikat |
| 446 | Issue | closed | Spanish translations not working | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 447 | Issue | closed | Unable to "cross off" shopping list items when permissions are set | Ohne Belang: Duplikat |
| 448 | Issue | closed | Unable to connect - Let's Encrypt expired root cert to blame? | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 449 | Issue | closed | Current item location | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 450 | PR | merged | Update FAQ.md | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 451 | Issue | closed | App crashes regularily on typing product name in shopping list | Ohne Belang: Fehler der alten Codebasis |
| 452 | PR | merged | Fix product autocompletion race condition | Schon erledigt |
| 453 | Issue | open | Display/Manage equipment | Schon erledigt |
| 454 | Issue | closed | Android 7 support | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 455 | Issue | open | View / edit Userfields | Schon erledigt |
| 456 | Issue | closed | Fractional default shopping units are not prefilled correctly | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 457 | Issue | closed | Optional due date | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 458 | Issue | closed | Create product -> due date: Ability to enter date instead of days count | Schon erledigt |
| 459 | Issue | closed | 4 digits in decimal numbers | Schon erledigt |
| 460 | Issue | closed | Donations | Ohne Belang: Frage/Support |
| 461 | Issue | closed | Open Food Facts Integration | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 462 | Issue | closed | Update FAQ | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 463 | Issue | closed | Sorting in master products list | Ohne Belang: Fehler der alten Codebasis |
| 464 | Issue | closed | [Question] Transifex organization merge | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 465 | Issue | closed | 'Open' function | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 466 | Issue | closed | OpenFoodFacts implementation | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 467 | PR | merged | Fix sorting of entries in MasterObjectList | Schon erledigt |
| 468 | Issue | closed | Deactivate method and file name obfuscation | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 469 | Issue | closed | Improvement : Add item to shopping list, when stock is below min. stock amount | Schon erledigt |
| 470 | PR | closed | Merge 'barcode edit' functionality | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 471 | Issue | open | Implement battery list | Schon erledigt |
| 472 | Issue | closed | Grocycode not looked up when using external scanner | Schon erledigt |
| 473 | Issue | closed | Unsorted lists when editing master data | Ohne Belang: Fehler der alten Codebasis |
| 474 | PR | merged | Fix/add sorting of quantites, locations and stores | Schon erledigt |
| 475 | Issue | closed | Request: Recipes notebook | Schon erledigt |
| 476 | Issue | closed | F-Droid description compatibility | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 477 | Issue | closed | Support for multiple servers/IPs | Bewusst nicht (D1) |
| 478 | Issue | closed | [Home Assistant] Unerwarteter Antwort-Code - Code: 405 | Ohne Belang: Fehler der alten Codebasis |
| 479 | PR | merged | Fix entering a price with comma as seperator. | Schon erledigt |
| 480 | Issue | closed | Scanning a barcode for the 1st time while purchase/consume/inventory page is pop | Ohne Belang: Fehler der alten Codebasis |
| 481 | Issue | closed | Add product to master data automatically when it isn't already and gets added to | Schon erledigt |
| 482 | Issue | closed | Option to delete product when swiping to the right | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 483 | Issue | closed | Inventory page error | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 484 | Issue | closed | filter malfunction | Ohne Belang: Fehler der alten Codebasis |
| 485 | Issue | closed | Crash when adding item to shopping list | Ohne Belang: Fehler der alten Codebasis |
| 486 | Issue | closed | Change exact product search on stock overview to fuzzy search | Schon erledigt |
| 487 | Issue | closed | Application closes if phone is rotated after successful barcode scan | Ohne Belang: Fehler der alten Codebasis |
| 488 | Issue | closed | Missing translations on product page | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 489 | PR | merged | Create new strings from raw text in product page | Schon erledigt |
| 490 | Issue | closed | [Bug] Conversion Units are wrong on Android Inventory Management Screens | Schon erledigt |
| 491 | Issue | closed | SSLHandshakeError behind reverse proxy with letsencrypt wildcard certificate | Ohne Belang: Fehler der alten Codebasis |
| 492 | Issue | closed | Improve recognition of online/offline changes | Schon erledigt |
| 493 | Issue | closed | Request - Connection to External Accounts | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 494 | Issue | closed | Sort Shopping List by Location | Schon erledigt |
| 495 | Issue | closed | Allow items to be marked as opened through the app. | Schon erledigt |
| 496 | Issue | closed | Product research on openfood fact even with external scanner | Schon erledigt |
| 497 | Issue | closed | Shopping List Batch Mode - Use default purchase unit | Schon erledigt |
| 498 | Issue | closed | Hard to see which items are set as done on shopping list | Schon erledigt |
| 499 | Issue | closed | Cannot edit quantity unit after adding new product to inventory | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 500 | Issue | closed | Mark stock as open | Ohne Belang: Fehler der alten Codebasis |
| 501 | Issue | closed | New Version | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 502 | Issue | closed | Bestand am Lagerort | Ohne Belang: Duplikat |
| 503 | Issue | closed | Standort ändern/hinzufügen | Ohne Belang: Fehler der alten Codebasis |
| 504 | Issue | closed | Product doesn´t appear in master data list after creation | Ohne Belang: Fehler der alten Codebasis |
| 505 | Issue | closed | Special characters in name of new product will be removed and/or deleted | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 506 | Issue | closed | App crash when adding or editing locations | Ohne Belang: Duplikat |
| 507 | Issue | closed | Purchase: store and restore all possible infos with barcodes | Schon erledigt |
| 508 | Issue | closed | Selection of child products in purchase form | Schon erledigt |
| 509 | Issue | closed | Connecting with grocy in home assistant is confusing and buggy | Ohne Belang: Fehler der alten Codebasis |
| 510 | Issue | closed | Feature Request: Client SSL certificate | Schon erledigt |
| 511 | Issue | closed | Implement latest server version changes | Erledigt (B7) |
| 512 | PR | merged | Feature/chores | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 513 | PR | merged | WIP: Add Recipes | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 514 | Issue | closed | Add support for server version 3.3.0 | Erledigt (B7) |
| 515 | Issue | closed | Transfer to location | Ohne Belang: Fehler der alten Codebasis |
| 516 | Issue | closed | API key not working - com.android.volley.AuthFailureError | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 517 | Issue | closed | Transfers not working properly | Ohne Belang: Duplikat |
| 518 | Issue | closed | App crashes when adding unknown product with barcode in purchase mode | Ohne Belang: Fehler der alten Codebasis |
| 519 | Issue | closed | Support Deeplinks | Schon erledigt |
| 520 | Issue | closed | Export for master table | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 521 | Issue | closed | Historical Analytics | Schon erledigt |
| 522 | Issue | closed | Feature request - implement notifications. | Schon erledigt |
| 523 | Issue | closed | App crashes when adding a new product via purchase | Ohne Belang: Duplikat |
| 524 | Issue | open | Add Mealplan feature | Schon erledigt |
| 525 | Issue | closed | Feature Request: Prefill Store for Batch | Schon erledigt |
| 526 | PR | merged | WIP [#108] - Add user settings for notififications. | Schon erledigt |
| 527 | Issue | closed | Occasional crashes using Tor | Ohne Belang: Fehler der alten Codebasis |
| 528 | Issue | open | Open page to product field by default | Erledigt (B2) |
| 529 | Issue | closed | shopping list: one tap/one swipe to mark entry as done | Ohne Belang: Frage/Support |
| 530 | Issue | closed | [Bug]: Only Standard purchase unit possible. | Schon erledigt |
| 531 | Issue | open | Substitute button while in shopping mode | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 532 | Issue | closed | Shopping list keyboard sight obstruction | Ohne Belang: Frage/Support |
| 533 | Issue | closed | Feature Request: Enable continuous update also in "normal" shopping list mode | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 534 | Issue | open | Shopping list notify ton | Schon erledigt |
| 535 | Issue | closed | Warn, but allow attempts to change default qty unit | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 536 | Issue | closed | Product images | Erledigt (C2) |
| 537 | Issue | closed | Feature: Set tare weight of new product from OpenFoodFacts, if known | Schon erledigt |
| 538 | Issue | open | Load energy per serve and other fields from openfoodfacts | Schon erledigt |
| 539 | Issue | closed | Feature: Setup Wizard for new Grocy Installs | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 540 | Issue | closed | Hint for button on main page | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 541 | Issue | closed | Ignore same barcodes on purchase | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 542 | Issue | closed | User manual (interactive markdown page) | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 543 | Issue | open | Master quantity units: make default conversions editable | Schon erledigt |
| 544 | Issue | closed | Crash when pressing volume buttons on startup | Ohne Belang: Fehler der alten Codebasis |
| 545 | Issue | closed | iOS Shopping List Showing Inventory Quantity # with Purchase Quantity Units | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 546 | Issue | closed | Scanner to upload dater | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 547 | Issue | closed | Stock Overview can't search based on Grocy Code | Erledigt (A7) |
| 548 | PR | merged | Feature/html editor | Schon erledigt |
| 549 | Issue | closed | Feature Request: Chores overdue tracking / time display | Schon erledigt |
| 550 | Issue | closed | App Stürtzt ab | Ohne Belang: Fehler der alten Codebasis |
| 551 | Issue | closed | Self-signed certificates not working | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 552 | Issue | closed | FAB displayed after rotation on pages where no FAB is used | Ohne Belang: Fehler der alten Codebasis |
| 553 | Issue | closed | Skip scanner steps on login if no camera available | Ohne Belang: Fehler der alten Codebasis |
| 554 | Issue | closed | Filter cant filt by Location correctly in Stock Overview | Ohne Belang: Fehler der alten Codebasis |
| 555 | Issue | closed | Improve date formats | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 556 | Issue | closed | General web scraper feature | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 557 | Issue | closed | Show images in product description | Schon erledigt |
| 558 | Issue | closed | Server version 3.3.1 | Ohne Belang: Frage/Support |
| 559 | Issue | closed | Feature request, widget | Schon erledigt |
| 560 | Issue | open | Chore tracking page | Schon erledigt |
| 561 | Issue | closed | I downloaded grocy to my symbolmc40 | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 562 | Issue | closed | ingress proxy identifier | Ohne Belang: Frage/Support |
| 563 | Issue | open | Add recipe preparation mode page | Schon erledigt |
| 564 | Issue | closed | Chores reschedule bug | Ohne Belang: Fehler der alten Codebasis |
| 565 | Issue | closed | Crash when loading recipes with NaN recipe_pos | Ohne Belang: Fehler der alten Codebasis |
| 566 | Issue | closed | F-Droid build failed | Ohne Belang: Fehler der alten Codebasis |
| 567 | Issue | closed | No user account change available in app for mobile | Ohne Belang: Frage/Support |
| 568 | Issue | open | Add possibility to change layout /remove items on "Homescreen" | Schon erledigt |
| 569 | Issue | closed | Location of items doesn't change after "opening" them | Schon erledigt |
| 570 | Issue | closed | Label not printing when "purchasing" a product | Schon erledigt |
| 571 | Issue | closed | Donation and Country restrictions | Ohne Belang: Frage/Support |
| 572 | Issue | open | Mark new one as opened as well | Schon erledigt |
| 573 | PR | merged | Added deep link to open app directly into shopping list mode | Schon erledigt |
| 574 | Issue | closed | Feature support : Meal planning | Schon erledigt |
| 575 | Issue | closed | Mealplan | Schon erledigt |
| 576 | Issue | closed | Allow negative keyboard input value (-1) for due dates when editing products | Schon erledigt |
| 577 | Issue | closed | The Notes section of the Purchase and Inventory add screens are limited to 10 ch | Ohne Belang: Fehler der alten Codebasis |
| 578 | Issue | closed | Wrong price calculation | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 579 | Issue | closed | Crash when editing an ingredient of a recipe | Ohne Belang: Fehler der alten Codebasis |
| 580 | Issue | closed | Prevent adding recipe ingredients with a unit for which no conversion exists | Schon erledigt |
| 581 | Issue | closed | Crash when clicking on Preparation of a recipe | Ohne Belang: Fehler der alten Codebasis |
| 582 | Issue | closed | Crash when adding to shopping list | Ohne Belang: Fehler der alten Codebasis |
| 583 | Issue | closed | Bug:  Stuck Notes | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 584 | Issue | closed | Wrong ingredient amount in the recipe view | Schon erledigt |
| 585 | Issue | closed | Ingredient amount set in the recipe view not correctly passed to the server | Schon erledigt |
| 586 | Issue | closed | Permit external access | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 587 | Issue | closed | AuthFailureError when using custom user permissions | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 588 | Issue | closed | M3 redesign | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 589 | Issue | closed | Application crashes when attempting to edit description of a product | Ohne Belang: Fehler der alten Codebasis |
| 590 | Issue | closed | Error when scanning the API-Barcode for the server | Ohne Belang: Fehler der alten Codebasis |
| 591 | Issue | closed | New version missing on F-Droid [2.3.0] | Ohne Belang: Duplikat |
| 592 | Issue | closed | Support translation | Ohne Belang: Frage/Support |
| 593 | Issue | closed | Default due days after freezing | Schon erledigt |
| 594 | Issue | closed | Chore list crash | Ohne Belang: Fehler der alten Codebasis |
| 595 | Issue | closed | F-droid builds stuck at 2.2.1 | Ohne Belang: Duplikat |
| 596 | Issue | closed | New master product: Stock units vs. shopping units | Ohne Belang: Fehler der alten Codebasis |
| 597 | Issue | closed | Respect systemwide "disable animations" setting | Erledigt (C5, geprüft) |
| 598 | Issue | closed | Cannot add new product from scanner page | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 599 | Issue | closed | My Idea | Ohne Belang: Duplikat |
| 600 | Issue | closed | Stock entry note limited | Schon erledigt |
| 601 | Issue | open | Show userfields | Schon erledigt |
| 602 | Issue | closed | ML Kit Scanner shows only black screen | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 603 | Issue | closed | Crash when editing a recipe | Ohne Belang: Fehler der alten Codebasis |
| 604 | Issue | closed | Feature request: Use standard consumption amount | Schon erledigt |
| 605 | Issue | closed | Feature Request: Transaction to scan and set barcode to product | Schon erledigt |
| 606 | Issue | closed | Feature request: disable parent with disabled stock in purchase dialog | Ohne Belang: Duplikat |
| 607 | Issue | closed | Crash: Searching recipe | Ohne Belang: Fehler der alten Codebasis |
| 608 | Issue | open | Purchase from shopping list via scan barcode | Schon erledigt |
| 609 | Issue | closed | Feature request: barcode info to stock entry info | Schon erledigt |
| 610 | Issue | closed | Feature request: ignore comma in search | Schon erledigt |
| 611 | Issue | closed | Bug: wrong conversation in barcode settings | Ohne Belang: Fehler der alten Codebasis |
| 612 | Issue | closed | Bug: edit recipe wrong amount on overview page | Schon erledigt |
| 613 | Issue | open | Allow setting opened pieces on inventory screen | Schon erledigt |
| 614 | Issue | closed | Feature Request: Allow setting "move on open" | Schon erledigt |
| 615 | Issue | closed | Recipes: Add price factor field | Schon erledigt |
| 616 | Issue | closed | ML Kit Barcode scanner not functional on Pixel 6 Pro | Ohne Belang: Fehler der alten Codebasis |
| 617 | Issue | closed | Shopping List indicator not visible for products with too long names | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 618 | PR | closed | EXPERIMENTAL: Add Support for Android 4.4 (API 19) | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 619 | Issue | closed | Feature request: Add barcode info when assigning barcode to product | Schon erledigt |
| 620 | Issue | closed | Bug:recipes sort button wrong name | Ohne Belang: Fehler der alten Codebasis |
| 621 | Issue | closed | Cannot change server | Ohne Belang: Frage/Support |
| 622 | Issue | closed | Unit and amount incorrect in the app | Ohne Belang: Duplikat |
| 623 | Issue | closed | Please provide the nightly build with a different App ID | Schon erledigt |
| 624 | Issue | closed | Crash: Add product to recipe | Ohne Belang: Fehler der alten Codebasis |
| 625 | Issue | closed | Crash when adding a new ingredient in an existing recipe. | Ohne Belang: Fehler der alten Codebasis |
| 626 | Issue | closed | Mismatch in ingredient overview and recipe overview. | Ohne Belang: Duplikat |
| 627 | Issue | closed | [Home assistant] No delay between two QR code scans | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 628 | Issue | closed | Connexion | Ohne Belang: Frage/Support |
| 629 | Issue | closed | Can't add product to database (mobile) | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 630 | Issue | open | Norwegian language mixup and rarities in Transifex | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 631 | Issue | closed | Bug: Dark icon in dark mode | Ohne Belang: Fehler der alten Codebasis |
| 632 | Issue | closed | Add to shopping list does nothing (from recipe view) | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 633 | Issue | open | Display button below product name field on transaction pages to provide alternat | Schon erledigt |
| 634 | Issue | open | Auto open camera | Schon erledigt |
| 635 | Issue | closed | Allow changing inventory unit of existing product (as long as it's possible serv | Schon erledigt |
| 636 | Issue | closed | New product should inherit some data from parent product on creation | Schon erledigt |
| 637 | Issue | open | Allow setting default due days for frozen and unfrozen in the settings | Schon erledigt |
| 638 | Issue | closed | Please implement 'Should not be frozen' | Schon erledigt |
| 639 | Issue | closed | Crash after transaction when using ML Kit | Ohne Belang: Fehler der alten Codebasis |
| 640 | Issue | closed | Language bug | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 641 | Issue | closed | UI: Clear Shopping List "Proceed" Button Barely Pressable | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 642 | Issue | closed | Unable to add new product (server preview release) | Ohne Belang: Fehler der alten Codebasis |
| 643 | Issue | closed | Force close at start | Ohne Belang: Fehler der alten Codebasis |
| 644 | Issue | open | Server v4.0.0 changes | Erledigt (B7) |
| 645 | Issue | closed | Total price of the shopping list | Schon erledigt |
| 646 | PR | merged | Fix recipe methods | Schon erledigt |
| 647 | Issue | closed | Support disabled grocy features | Schon erledigt |
| 648 | Issue | closed | Feature request: disable quickmode | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 649 | Issue | closed | Stop scan when not in stock | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 650 | Issue | closed | Kotlin & Compose | Ohne Belang: Frage/Support |
| 651 | Issue | closed | Feature Request: Android Wear Support | Schon erledigt |
| 652 | Issue | closed | Crash when open the recipe screen. | Ohne Belang: Fehler der alten Codebasis |
| 653 | Issue | closed | Quickscan Confirmation/ Cancle below back button | Ohne Belang: Fehler der alten Codebasis |
| 654 | Issue | closed | Hide own amount of products without own stock | Erledigt (A5) |
| 655 | Issue | closed | Shortcuts checked but where to find? | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 656 | Issue | closed | Add product to shopping list by external scanner failed | Ohne Belang: Fehler der alten Codebasis |
| 657 | Issue | closed | Expand http proxy input field character max | Ohne Belang: Fehler der alten Codebasis |
| 658 | Issue | open | Add a shortcut to add product to the shopping list | Erledigt (B1) |
| 659 | Issue | closed | Request: Quick consume return to main screen after X seconds | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 660 | Issue | closed | Don't include products without own stock on "due" related filters | Erledigt (A5) |
| 661 | Issue | closed | "due-soon" notification should include overdue items | Schon erledigt |
| 662 | Issue | open | Unable to change URL to Home Assistant cloud (Nabu Casa) | Schon erledigt |
| 663 | Issue | closed | Extra Field options > Extend possibilities | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 664 | Issue | closed | Price details in offline mode | Ohne Belang: Frage/Support |
| 665 | PR | closed | Do not check whether the inventory already has the correct value. | Schon erledigt |
| 666 | PR | merged | Add a separate string for the due date of task | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 667 | Issue | open | Remove items in stock from shopping list automatically? | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 668 | Issue | closed | Reverse selfie scanner image? | Erledigt (B3) |
| 669 | Issue | closed | Recipe: substitute product by child | Schon erledigt |
| 670 | Issue | closed | [Home Assistant] Offline error | Ohne Belang: Fehler der alten Codebasis |
| 671 | Issue | closed | Option to hide product quantity in Shopping mode | Schon erledigt |
| 672 | Issue | closed | Due message appeared not in main screen | Ohne Belang: Fehler der alten Codebasis |
| 673 | Issue | closed | APP crashes randomly | Ohne Belang: Fehler der alten Codebasis |
| 674 | Issue | closed | App crashes when adding a new item in offline mode | Ohne Belang: Fehler der alten Codebasis |
| 675 | Issue | closed | Adding items to shopping list throws error (from recipe tab) | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 676 | Issue | closed | Request: adding deep-links | Schon erledigt |
| 677 | Issue | closed | Take Quick Consume Amount from Product instead from Barcode | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 678 | Issue | closed | Quantity unit can't be changed after first purchase on new products | Schon erledigt |
| 679 | Issue | closed | Support for custom product info api provider | Schon erledigt |
| 680 | Issue | closed | Bar code | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 681 | Issue | closed | Feature request / help : adding price and quantity after scanning | Ohne Belang: Frage/Support |
| 682 | Issue | closed | Creating or editing a unit conversion not possible | Schon erledigt |
| 683 | PR | closed | Fix typo in czech strings translate | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 684 | Issue | closed | Feature request: display product pictures in Product list and Inventory list | Schon erledigt |
| 685 | Issue | open | Bug: 1 year + Infinity / 2 = 489 years | Erledigt (A9, geprüft) |
| 686 | Issue | closed | Unable to do multiple chores | Ohne Belang: Fehler der alten Codebasis |
| 687 | Issue | closed | Translation for brazillian portuguese | Ohne Belang: Frage/Support |
| 688 | Issue | open | Crash when consuming products | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 689 | Issue | closed | The selfie camera can't be (un)mirrored | Erledigt (B3) |
| 690 | Issue | open | Crash when buying products | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 691 | Issue | closed | Crash when changing stock amount manually | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 692 | Issue | closed | App remains unpopulated upon open sometimes | Ohne Belang: Fehler der alten Codebasis |
| 693 | Issue | closed | Translation Catalan and Estonian not working | Ohne Belang: Fehler der alten Codebasis |
| 694 | Issue | closed | Remove R.string.url_grocy_demo from strings and replace with domain from locales | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 695 | Issue | closed | Overview startpage with empty text after theme change | Ohne Belang: Fehler der alten Codebasis |
| 696 | Issue | closed | Glitch with large top margin on recipe grid layout | Ohne Belang: Fehler der alten Codebasis |
| 697 | Issue | closed | Random Fatal Exception | Ohne Belang: Fehler der alten Codebasis |
| 698 | Issue | closed | SQLite errors not catched | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 699 | Issue | closed | App crashig after latest release (Product stock overview popup) | Ohne Belang: Fehler der alten Codebasis |
| 700 | Issue | closed | Product image not showing | Schon erledigt |
| 701 | Issue | closed | App crash when viewing a product | Ohne Belang: Duplikat |
| 702 | Issue | closed | Crash after quickly doing two chores from chorewindow | Ohne Belang: Duplikat |
| 703 | Issue | closed | Buttons are asymmetrical | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 704 | Issue | closed | Not all date entry dialogs respect the enter dates with keyboard. | Schon erledigt |
| 705 | Issue | closed | Crash when scanning barcode to start consuming from startsreen. | Ohne Belang: Fehler der alten Codebasis |
| 706 | Issue | closed | Missing  dot marker | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 707 | Issue | closed | Failed to add conversion which exists already in other product | Schon erledigt |
| 708 | Issue | closed | Crash opening qu conversion page | Ohne Belang: Fehler der alten Codebasis |
| 709 | Issue | closed | ML kit doesn't scan specific barcode that ZX does | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 710 | Issue | closed | Shopping Mode:  Product Images | Schon erledigt |
| 711 | Issue | closed | Update broke whole page | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 712 | PR | merged | Add diagram links to README.md | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 713 | Issue | closed | Turn off features like recipes with Home Assistant | Schon erledigt |
| 714 | Issue | closed | Add purchases without counting total | Schon erledigt |
| 715 | Issue | closed | Request: auto grouping | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 716 | Issue | closed | Shopping list with pictures | Schon erledigt |
| 717 | Issue | closed | Initial HTML CardView height not working sometimes | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 718 | Issue | closed | Improve message shown when product not on server | Schon erledigt |
| 719 | Issue | closed | Snackbars flickering when BottomAppBar is hidden after scroll | Ohne Belang: Fehler der alten Codebasis |
| 720 | Issue | closed | Cant setup Grocy app with Home Assistant Grocy Addon | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 721 | Issue | closed | App uses wrong unit type and/or amount when scanning a product | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 722 | Issue | closed | Offline app when opend | Ohne Belang: Fehler der alten Codebasis |
| 723 | Issue | closed | recipes need to be saved before you can add ingredients | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 724 | Issue | closed | Wrong error message when trying to add duplicate barcode | Schon erledigt |
| 725 | Issue | closed | Shopping mode chips | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 726 | Issue | closed | Reset Database last updated infos after version change | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 727 | Issue | closed | Unify amount and quantity unit picker | Schon erledigt |
| 728 | Issue | closed | Fix shopping mode sync | Ohne Belang: Fehler der alten Codebasis |
| 729 | Issue | closed | Test and fix things in offline navigation | Ohne Belang: Fehler der alten Codebasis |
| 730 | Issue | closed | Crashing after every product during inventory | Ohne Belang: Duplikat |
| 731 | Issue | closed | Adding new item to shopping list reverts to previous shopping list | Ohne Belang: Fehler der alten Codebasis |
| 732 | Issue | closed | Bug in confirmation box | Ohne Belang: Fehler der alten Codebasis |
| 733 | PR | merged | Fix behavior quick mode setting | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 734 | Issue | closed | App crashing on opening after sudden suspension | Ohne Belang: Fehler der alten Codebasis |
| 736 | Issue | closed | Add support to Grocy 4.0.0 | Erledigt (B7) |
| 737 | PR | merged | Changed debug build variant config to allow installation of debug version alongs | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 738 | Issue | closed | Debug build variant: Add badge on overview page and improve launcher icon for de | Schon erledigt |
| 739 | Issue | open | Improve shopping list item creation workflow with auto focus on fields (bad beha | Schon erledigt |
| 740 | Issue | closed | Wrong App started with new debug build variant | Ohne Belang: Fehler der alten Codebasis |
| 741 | Issue | closed | Recipe picture upload | Schon erledigt |
| 742 | Issue | closed | Incorrect Prices in Shopping List if other QU than Stock is used. | Schon erledigt |
| 743 | Issue | closed | New Feature: Shopping List - show unit price with PriceQU | Schon erledigt |
| 744 | Issue | closed | Shopping list amount wrong if product specific QU conversions are present | Schon erledigt |
| 745 | Issue | closed | Wrong amount consumed with some products and their QUs | Schon erledigt |
| 746 | Issue | closed | Can no longer mark chores as done from Android App | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 747 | PR | merged | Fix QU Conversion on Purchase | Schon erledigt |
| 748 | Issue | closed | Chores completing/rescheduling broken | Ohne Belang: Fehler der alten Codebasis |
| 749 | Issue | closed | Regression : cannot see chores details | Ohne Belang: Duplikat |
| 750 | Issue | closed | Crash - Editing master data of product | Ohne Belang: Fehler der alten Codebasis |
| 751 | Issue | closed | Network Error on Transfering product | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 752 | Issue | open | Allow comma as decimal separator | Schon erledigt |
| 753 | Issue | closed | Sort tasks by category | Schon erledigt |
| 754 | Issue | closed | Grouping in Shopping mode is not saved | Schon erledigt |
| 755 | Issue | open | Formatting sometimes acts up | Ohne Belang: Fehler der alten Codebasis |
| 756 | Issue | closed | Bug: Shopping List Total Price incorrect | Ohne Belang: Duplikat |
| 757 | Issue | closed | Bug: Stock overview last and avg. prices not calculated properly. | Schon erledigt |
| 758 | Issue | closed | Incorrect implicit unit conversion when adding stocks | Schon erledigt |
| 759 | Issue | closed | Update error when stable release and nightly installed | Ohne Belang: Fehler der alten Codebasis |
| 760 | Issue | closed | Bug, due chores filter doesn't filter. | Ohne Belang: Fehler der alten Codebasis |
| 761 | Issue | open | Consume on individual Grocy barcode also decreases other stock entries | Schon erledigt |
| 762 | Issue | open | Chore tracking ignores time zone offset. | Erledigt (A8, geprüft) |
| 763 | Issue | open | [usability] [UI] price setting with automated decimal point | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 764 | Issue | closed | No delete confirmation when in recipe edit mode | Ohne Belang: Fehler der alten Codebasis |
| 765 | Issue | closed | Product information is not saved when going back | Ohne Belang: Fehler der alten Codebasis |
| 766 | Issue | closed | [minor,UI] add "frozen amount" to amount badge in Bestand | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 767 | Issue | open | Product overview does not display best-before-date correctly | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 768 | Issue | closed | [3.3.1] [minor, UI] More uniform UI language in "consumption-view" | Schon erledigt |
| 769 | Issue | closed | [minor,UI] allow sorting "inventory" and "grocy products" by "added date" | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 770 | Issue | open | Only "chore" notification trigger "due-soon" instead | Schon erledigt |
| 771 | PR | closed | Add support for client certificates | Schon erledigt |
| 772 | Issue | closed | Add support for Grocy 4.0.3 | Erledigt (B7) |
| 773 | Issue | closed | Currency in app is different from the server | Ohne Belang: Frage/Support |
| 774 | Issue | closed | Networkerrors since Grocy 4.0.3 | Ohne Belang: Duplikat |
| 775 | PR | merged | gradle 8.3 is live | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 776 | Issue | closed | Network errore on any action request | Ohne Belang: Duplikat |
| 777 | Issue | open | Trim barcodes (grocycodes) before processing | Schon erledigt |
| 778 | Issue | closed | Decimal places for display used for quantity unit conversion instead of input. | Schon erledigt |
| 779 | Issue | closed | Lets encrypt cerificates are not trusted | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 780 | Issue | closed | Updates missing on Google Play | Ohne Belang: Frage/Support |
| 781 | Issue | closed | Offline mode not working properly on shopping mode page | Schon erledigt |
| 782 | Issue | closed | Failed to connect to server | Ohne Belang: Fehler der alten Codebasis |
| 783 | Issue | open | Make inital page configurable | Bewusst nicht (F3) |
| 784 | Issue | closed | Base servings not working properly | Schon erledigt |
| 785 | Issue | open | Purchase unit to stock unit conversions don't work with 4.0 server | Schon erledigt |
| 786 | Issue | closed | Error while adding new product | Ohne Belang: Duplikat |
| 787 | PR | closed | Avoiding ambiguity in the Chinese region | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 788 | Issue | open | Fold/Unfold product categories on shopping list | Erledigt (D3) |
| 789 | Issue | closed | Crash when opening App | Ohne Belang: Fehler der alten Codebasis |
| 790 | Issue | open | Subpage occasionally stays empty | Ohne Belang: Fehler der alten Codebasis |
| 791 | Issue | closed | Quickscan for shopping does not respect standard purchase unit | Schon erledigt |
| 792 | Issue | open | Reproducible app crash with some EAN on quick scan | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 793 | Issue | open | Scanning a unique barcode on "Product" (Consume, Inventory etc. ) still gives se | Schon erledigt |
| 794 | Issue | closed | Add more Stores to an item | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 795 | Issue | closed | How to change the display language? | Ohne Belang: Frage/Support |
| 796 | Issue | open | Grocy Android gives blank page when trying to connect to own server and hangs | Ohne Belang: unklar/ungültig, Ursache in alter App |
| 797 | Issue | closed | Do not consume multiple items. | Ohne Belang: Frage/Support |
| 798 | Issue | open | Items out of stock not showing | Schon erledigt |
| 799 | Issue | open | Strange quantity when scanning items to fill stock | Schon erledigt |
| 800 | Issue | closed | OpenFoodFacts Request Issue | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 801 | Issue | closed | UI enhancement to create Product with openFoodFacs | Ohne Belang: Frage/Support |
| 802 | Issue | closed | issue in the creation of similar products | Ohne Belang: Frage/Support |
| 803 | Issue | closed | create product via openFoodFacts with its Meta-Data | Ohne Belang: Duplikat |
| 804 | Issue | closed | extend product-meta-data with openFoodFacts data | Ohne Belang: Duplikat |
| 805 | Issue | closed | App crashes when opening settings | Ohne Belang: Fehler der alten Codebasis |
| 806 | Issue | closed | Crash when trying to setup / Invalid Product / Crash when opening settings | Ohne Belang: Fehler der alten Codebasis |
| 807 | Issue | open | Unit conversion on last price and consume wrong | Schon erledigt |
| 808 | Issue | closed | Recipe list shows only dates instead of names | Ohne Belang: Fehler der alten Codebasis |
| 809 | PR | merged | Fix price factors | Schon erledigt |
| 810 | Issue | closed | How to swap between long and short press behavior | Ohne Belang: Frage/Support |
| 811 | Issue | closed | Crash when opening stock overview or recipes page | Ohne Belang: Fehler der alten Codebasis |
| 812 | Issue | closed | Shopping list reordering | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 813 | Issue | closed | Newest release 3.4.2 not available for download | Ohne Belang: Frage/Support |
| 814 | Issue | closed | Disabling animations makes it impossible to log in | Erledigt (C5, geprüft) |
| 815 | Issue | open | Additional quantity multiplier field on Purchase | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 816 | Issue | closed | Feature Request: Manual Offline mode for shopping list | Schon erledigt |
| 817 | Issue | closed | Feature Request: Deep linking | Schon erledigt |
| 818 | Issue | closed | Stuck with front camera only/mirror problem | Erledigt (B3) |
| 819 | Issue | open | New Product Creation Defaults to 1 Unit despite Default Amount for Purchase Sett | Schon erledigt |
| 820 | Issue | closed | Crash on all scanning attempts | Ohne Belang: Fehler der alten Codebasis |
| 821 | Issue | closed | App Crashes When Adding a New Product Without Scanning Barcode - IllegalArgument | Schon erledigt |
| 822 | Issue | closed | [Bug] Keyboard hides Notes in Purchase mode. | Ohne Belang: Fehler der alten Codebasis |
| 823 | Issue | closed | [enhancement] Shopping list should not jump to the beginning | Schon erledigt |
| 824 | Issue | open | Specify date format | Erledigt (D4) |
| 825 | Issue | open | Master product pages: work on save buttons (no close or with close) | Ohne Belang: Fehler der alten Codebasis |
| 826 | Issue | open | Purchase from shopping list: no reload of data after undo action | Ohne Belang: Fehler der alten Codebasis |
| 827 | Issue | closed | Recipe total count is incorrect | Schon erledigt |
| 828 | Issue | closed | Crash when scanning barcode for purchase, if barcode not in database | Ohne Belang: Duplikat |
| 829 | Issue | open | If AuthFailureError, open browser to allow authentication | Erledigt (F1) |
| 830 | Issue | open | Show current amount after consumed/purchased | Erledigt (C3) |
| 831 | Issue | closed | App crashes when editing Master Data | Ohne Belang: Fehler der alten Codebasis |
| 832 | Issue | open | Meal plan content disappears when phone sleeps | Ohne Belang: Fehler der alten Codebasis |
| 833 | Issue | open | NullPointerException with missing quantity unit (v3.5.0) | Erledigt (A4) |
| 834 | Issue | open | Consuming items throws Network error | Ohne Belang: Fehler der alten Codebasis |
| 835 | Issue | closed | App crash on purchase or add items to shopping list | Ohne Belang: Fehler der alten Codebasis |
| 836 | Issue | closed | change default currency | Ohne Belang: Frage/Support |
| 837 | Issue | closed | Add support for server 4.1.0 | Erledigt (B7) |
| 838 | Issue | closed | Donation button | Ohne Belang: Frage/Support |
| 839 | Issue | open | Crash on login with Home Assistant | Ohne Belang: Fehler der alten Codebasis |
| 840 | Issue | closed | Crash when adding item while keyboard open | Ohne Belang: Duplikat |
| 841 | Issue | closed | Add new product | Ohne Belang: Frage/Support |
| 842 | Issue | closed | Add best before with camera | Schon erledigt |
| 843 | Issue | open | Multiple locations when Consuming product | Schon erledigt |
| 844 | Issue | open | Use Grocy external barcode API lookup | Schon erledigt |
| 845 | Issue | open | Add "Never Overdue" Checkbox in simple day input like in lonk-click date selecti | Schon erledigt |
| 846 | Issue | open | Scanning sound | Erledigt (B4) |
| 847 | Issue | open | Add info to login request error with HTTP code 301 | Erledigt (A2) |
| 848 | Issue | open | Inventory Link Barcode and fill quantity, unit, store and note | Schon erledigt |
| 849 | Issue | open | Apply quantity of stock entry when consuming a specific stock entry | Erledigt (A7) |
| 850 | Issue | open | Preset the standard place of consumption during stock transfer | Schon erledigt |
| 851 | Issue | open | Enter storage location via keyboard | Schon erledigt |
| 852 | Issue | open | Show location for next due date in product overview | Schon erledigt |
| 853 | Issue | open | Do not reset search automatically | Schon erledigt |
| 854 | Issue | closed | Can't connect to my server after updating a certificate | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 855 | Issue | closed | Add support for server 4.2.0 | Erledigt (B7) |
| 856 | Issue | open | Unit of measure field not editable | Schon erledigt |
| 857 | Issue | open | Automatically reactivate scanner after transaction | Schon erledigt |
| 858 | Issue | open | Blank pages on Android 9 | Ohne Belang: Fehler der alten Codebasis |
| 859 | Issue | closed | For un-implemented features, please link to server page | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 860 | PR | merged | Only disable move-on-open switch if no default consume location selected | Schon erledigt |
| 861 | Issue | closed | Support nested storage locations | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 862 | Issue | closed | Delete all purchased products from the shopping list | Schon erledigt |
| 863 | Issue | open | "Due Soon" should include items set to "Due date type" of "Expiration" | Schon erledigt |
| 864 | Issue | closed | Please include the latest Swedish translations in the next release | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 865 | Issue | open | Recipe preparation mode page | Schon erledigt |
| 866 | Issue | open | Show error message from backend (in case of consuming recipe if ingredients with | Schon erledigt |
| 867 | Issue | closed | Battery drains very quickly | Ohne Belang: Frage/Support |
| 868 | Issue | closed | Save data locally and then synchronize it? | Ohne Belang: Frage/Support |
| 869 | Issue | open | Grocycode and Barcode view & download from product details | Schon erledigt |
| 870 | Issue | open | NFC automation | Schon erledigt |
| 871 | Issue | open | When editing a recipe that produces a product, the "Produces product" field is a | Schon erledigt |
| 872 | Issue | open | Error on chore listing | Ohne Belang: Fehler der alten Codebasis |
| 873 | Issue | open | Scanning quick mode instructions unclear | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 874 | Issue | open | Support for adding entries to shopping list without network connectivity | Erledigt (E1) |
| 875 | Issue | open | Item image in shopping mode | Schon erledigt |
| 876 | Issue | open | Grocy android is not using the same DNS server as my home wifi | Ohne Belang: Frage/Support |
| 877 | Issue | closed | Images rotated | Erledigt (A3) |
| 878 | Issue | closed | Feature Request - Specify non-default shopping list for items below min | Schon erledigt |
| 879 | Issue | open | Mathematics in Quick Consume Input | Erledigt (E2) |
| 880 | Issue | open | Confusing FAB actions in product creation flow | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 881 | Issue | open | Long Product Names handled poorly | Ohne Belang: Fehler der alten Codebasis |
| 882 | Issue | closed | Feature request: Implementing battery tracker | Schon erledigt |
| 883 | Issue | open | Errors in barcodes and defaults | Ohne Belang: Fehler der alten Codebasis |
| 884 | Issue | closed | On consume page show only products on stock | Schon erledigt |
| 885 | Issue | open | Ability to configure a custom SOCKS proxy | Erledigt (B6) |
| 886 | Issue | closed | "Add" button misplaced after adding new Quantity unit | Ohne Belang: Fehler der alten Codebasis |
| 887 | Issue | open | Bug: Crash while typing text in the name field after scanning a barcode during t | Ohne Belang: Fehler der alten Codebasis |
| 888 | Issue | open | Preset amount of stockentry when using grocycode | Schon erledigt |
| 889 | Issue | open | HASS version not supported | Erledigt (B7) |
| 890 | Issue | open | [Feature suggestion] connect to barcode buddy | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 891 | Issue | closed | Consider KMP | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 892 | PR | merged | Fixes for feature/client certificates | Schon erledigt |
| 893 | Issue | closed | Cannot open recipes from meal plan screen | Schon erledigt |
| 894 | Issue | open | Network error when moving with grocy code | Schon erledigt |
| 895 | Issue | open | Server info for On and Off network | Bewusst nicht (D1) |
| 896 | Issue | closed | Modern&fast GUI | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 897 | Issue | open | Recipe quantities calculation incorrect | Schon erledigt |
| 898 | Issue | closed | [BUG] Incorrect Stock notification | Ohne Belang: Fehler der alten Codebasis |
| 899 | Issue | open | '+' button displayed in upper right corner and no longer working | Ohne Belang: Fehler der alten Codebasis |
| 900 | PR | merged | Feature/client certificates | Schon erledigt |
| 901 | Issue | open | Use more fields in stock overview | Schon erledigt |
| 902 | Issue | open | After creating new product when adding to recipe, app need clicking "enter" to r | Schon erledigt |
| 903 | Issue | open | App crash, when multiple photos in recipe | Ohne Belang: Fehler der alten Codebasis |
| 904 | PR | merged | Take into account exif rotation information when scaling images. | Erledigt (A3) |
| 905 | Issue | open | Add photo from gallery to recipe | Schon erledigt |
| 906 | Issue | open | When adding a note to product in a recipe keyboard hide what you typing | Schon erledigt |
| 907 | Issue | open | Issue when filtering by location | Schon erledigt |
| 908 | Issue | open | Unable to edit Grocy mobile app server url | Schon erledigt |
| 909 | Issue | open | Bug - Keyboard Date Entry Parses YY to 19XX | Schon erledigt |
| 910 | Issue | open | summarize items on shopping list | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 911 | Issue | closed | Any timeline for the new version supporting 4.4? Thanks | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 912 | Issue | open | Issue java.util.Iterator java.util.List.iterator() | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 913 | Issue | open | Shortcuts broke in 3.8.1 | Erledigt (B1) |
| 914 | Issue | open | No notifications for tasks on Android | Schon erledigt |
| 915 | PR | closed | Add Turkish Lang | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 916 | Issue | open | [Feature request] Add support for custom proxy headers | Erledigt (B5) |
| 917 | Issue | open | {Feature Request} Sort shopping list by both store and product group at the same | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 918 | Issue | open | Incorrect due date when storing frozen products | Schon erledigt |
| 919 | Issue | open | [BUG] App crashes and shows offline | Ohne Belang: Fehler der alten Codebasis |
| 920 | Issue | open | [BUG] Different amounts shown in  shopping list in grocy web and grocy-android | Schon erledigt |
| 921 | Issue | open | Shopping List Items' amount should not be a required field | Erledigt (A7) |
| 922 | Issue | open | Network Error | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 923 | Issue | open | error loading app keystore | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 924 | Issue | open | Feature request: Shared calendar | Schon erledigt |
| 925 | Issue | closed | Different app and server version | Erledigt (B7) |
| 926 | Issue | closed | Allow admin to track chores for somebody else | Schon erledigt |
| 927 | Issue | open | Add option to use system default font | Bewusst nicht (D2) |
| 928 | Issue | open | add button to transfer/consume all at once | Schon erledigt |
| 929 | Issue | closed | [Feature Request]: Add product lookup | Ohne Belang: Frage/Support |
| 930 | Issue | open | Support for 4.5.x | Erledigt (B7) |
| 931 | Issue | open | Wrong amount of spoiled goods | Erledigt (A5) |
| 932 | Issue | open | An issue run into when running grocy-android on Android 9 | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 933 | Issue | closed | Q: iOS-Version | Ohne Belang: Frage/Support |
| 934 | Issue | open | Show shopping list done items optionally at top | Schon erledigt |
| 935 | Issue | open | Feature Request: Client SSL certificate with Home Assistant | Erledigt (B5) |
| 936 | PR | closed | Due date use Postpone date | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 937 | PR | merged | Substantially improve product searches by showing top 30 items only | Erledigt (A10) |
| 938 | PR | merged | Make confirmation bottom sheets working when animations are disabled | Erledigt (C5, geprüft) |
| 939 | Issue | open | Buttons jump to the top right | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 940 | PR | merged | Add support for grocy server version 4.5.0 | Schon erledigt |
| 941 | Issue | closed | [Question] How should I change the currency unit for prices? | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 942 | Issue | open | access app data / sync the other way | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 943 | PR | closed | Update gradle | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 944 | Issue | closed | [BUG] server settings not changable | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 945 | Issue | closed | Time for a new release? | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 946 | Issue | open | Barcode not recognized in text field in Purchase/Consume modes | Schon erledigt |
| 947 | Issue | open | Feature Request: AI image recognition for product name, "best before date", weig | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 948 | Issue | open | Copying a product resets factors in QU conversions | Erledigt (A1) |
| 949 | Issue | open | TextBottomSheet performs heavy synchronous work on UI thread (causing potential  | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 950 | PR | merged | Use quantityUnitPrice for last & avg price | Schon erledigt |
| 951 | Issue | closed | Misleading "amount" for the barcode of new product | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 952 | PR | merged | Add a setting to enable or disable the use of the amount. | Schon erledigt |
| 953 | PR | closed | Fix dynamic shortcuts when app is already running | Erledigt (B1) |
| 954 | Issue | open | Notification filtering for expired, due, and overdue products | Schon erledigt |
| 955 | Issue | closed | Crash of 3.8.2 | Ohne Belang: Fehler der alten Codebasis |
| 956 | PR | closed | Plazly | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 957 | Issue | closed | App is sometimes "Offline" | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 958 | PR | merged | Remove support of TLS 1.1 | Schon erledigt |
| 959 | Issue | open | Crashes when consuming one product without default location | Erledigt (A4) |
| 960 | Issue | open | Integrate crash reporting library (e.g. get reports via mail) | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 961 | Issue | open | Suggestion: Add grid lines and more fields to the Shopping list view | Bewusst nicht (Grocy-Parität/Produktentscheidung) |
| 962 | Issue | closed | Feature Request: Add a "clear done items" option to the shopping list menu | Schon erledigt |
| 963 | Issue | open | Allow admins to act as another user for chores | Schon erledigt |
| 964 | Issue | open | Support adding chores from the app | Schon erledigt |
| 965 | Issue | open | Open shopping mode on lockscreen | Erledigt (C1) |
| 966 | Issue | open | UX: Allow adding/creating a new product everywhere | Schon erledigt |
| 967 | Issue | open | Add ability to customize OpenFoodFacts integration | Erledigt (C4) |
| 968 | Issue | open | [Bug] No Open Food Facts lookup when barcode is entered manually | Schon erledigt |
| 969 | Issue | closed | Barcode Ingestion Intent Processing for main view / scanner views | Erledigt (B2) |
| 970 | PR | merged | Honeywell CT50/CT60 Scanner support | Erledigt (B2) |
| 971 | PR | open | Honeywell Scanner: Overview Screen Action Selection | Erledigt (F2) |
| 972 | PR | merged | Fix shopping list FAB position after save | Ohne Belang: PR gegen alte Codebasis (Build, Doku, Fix eines Java-Teils) |
| 973 | Issue | open | Offline when on VPN | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 974 | Issue | open | suggestions | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 975 | Issue | open | Is it possible to use OpenFoodFactsBarcodeLookupPlugin ? | Schon erledigt |
| 976 | PR | merged | Add navigation between mealplan and recipe | Schon erledigt |
| 977 | Issue | open | Whenever a product with a missing required field is saved. it fails to save but  | Erledigt (A4) |
| 978 | Issue | open | Add QRCode scan in chores | Schon erledigt |
| 979 | Issue | open | [LeakScope] 46 Android lifecycle/memory violations detected | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 980 | Issue | open | Crash when adding item to shopping list from recipe | Schon erledigt |
| 981 | Issue | closed | [Feature Request] Disable automatic Barcode scanning | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 982 | Issue | open | Crash when searching on Stock Overview screen | Ohne Belang: Fehler der alten Codebasis |
| 983 | Issue | open | Error when looking at Master data and selecting "Products" | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 984 | Issue | open | Resource leak: BufferedReader not closed in LogFragment.loadAsyncTask.doInBackgr | Schon erledigt |
| 985 | Issue | open | [Feature Request] Retrieve and save product image from OpenFoodFacts when creati | Schon erledigt |
| 986 | Issue | open | Version 3.9.0 not yet released? | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 987 | Issue | open | Filtered input suggestion list is overwritten shortly after app startup | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 988 | Issue | open | Network error | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 989 | Issue | open | Help dialog scroll position resets after rotating the screen | Schon erledigt |
| 990 | Issue | closed | Help page scroll position resets after enabling dark mode | Schon erledigt |
| 991 | Issue | closed | Help page scroll position resets after changing system language | Schon erledigt |
| 992 | Issue | open | Help screen content remains in English after switching to Spanish | Schon erledigt |
| 993 | Issue | open | First barcode scan after app wake-up does not find product, second scan works | Schon erledigt |
| 994 | PR | open | Feature/equipment management | Schon erledigt |
| 995 | Issue | open | Feature request: Stock spending report | Schon erledigt |
| 996 | PR | open | Feature: Stock spending report | Schon erledigt |
| 997 | PR | open | Feature/reverse proxy web auth | Erledigt (F1) |
| 998 | PR | open | Call filter explicitly after updating product list | Schon erledigt |
| 999 | Issue | open | Assign chores to multiple users, recurring chores | Schon erledigt |
| 1000 | Issue | open | No access to Grocy invalid access or password | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 1001 | PR | open | Improve documentation and add Deeplinks/NFC tag FAQ | Schon erledigt |
| 1002 | Issue | closed | Version 3.8.3 offline because tls fail | Ohne Belang: alte App, Release-, Store- oder Übersetzungsprozess |
| 1003 | PR | open | Request ACCESS_LOCAL_NETWORK to reach self-hosted servers | Schon erledigt |
| 1004 | Issue | open | App removes photos referenced by other products | Erledigt (A1) |
| 1005 | PR | open | Add native chore creation from Master data | Schon erledigt |
| 1006 | PR | open | Fix chore reminder routing and boot recovery | Schon erledigt |
| 1007 | PR | open | Handle missing product data in stock flows | Erledigt (A4) |
| 1008 | PR | open | Preserve product conversions and shared photos when copying | Erledigt (A1) |
| 1009 | PR | open | Use consistent barcode handling in transaction forms | Schon erledigt |
| 1010 | Issue | open | Master data/Stammdaten show Product group: un-grouped | Bewusst nicht (Grocy-Parität, A7) |
| 1011 | Issue | open | [Enhancement] Chores Setting to Swap Buttons | Schon erledigt |
| 1012 | PR | open | Initialize the TLS SSLContext only once | Schon erledigt |
| 1013 | PR | open | Initialize missing keystores before storing key entries | Schon erledigt |
| 1014 | PR | open | Add Zebra DataWedge scanner support | Erledigt (B2) |
| 1015 | Issue | open | Shopping list quantity is lost when selecting a child product during purchase | Erledigt (A6) |
| 1016 | Issue | open | Feature Request: Respect the product's default purchase price type | Schon erledigt |

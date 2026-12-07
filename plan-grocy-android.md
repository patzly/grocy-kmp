# Plan: Lehren aus grocy-android

Stand 2026-12-06. Durchgesehen: alle 750 Issues und 265 PRs von patzly/grocy-android, auch die
geschlossenen. Die Tabelle mit dem Status jedes Eintrags steht in `plan-grocy-android-triage.md`.

Ergebnis:

| Gruppe | Anzahl |
|---|---|
| Schon vorher erledigt in grocy-kmp | 292 |
| In dieser Runde erledigt (A–F unten) | 71 |
| Ohne Belang: Fehler der alten Java-Codebasis, Fragen, Duplikate, Release- und Store-Themen | 421 |
| Transifex-Übersetzungs-PRs | 191 |
| Bewusst nicht umgesetzt (Grocy-Parität oder Produktentscheidung) | 40 |
| Noch offen | 0 |

Regeln für jeden Schritt: Tests zu jeder Änderung, keine Warnungen, CLAUDE.md und `docs/` aktuell
halten, nichts committen. Gradle läuft im Hintergrund. Während der Arbeit nur die betroffenen
Module testen, am Ende `allTests` und die geänderten Apps bauen.

# Nicht erledigt

## Offen

Nichts mehr offen.

## Bewusst nicht

- **D1. Zweite Serveradresse für das Heimnetz** (#53, #251, #477, #895): **Entschieden:
  nicht umsetzen.** Je nach WLAN die lokale oder die externe Adresse zu nehmen, wie die
  Home-Assistant-App, geht nicht ohne den Standort:
  - Den WLAN-Namen (SSID) liest Android nur mit der Berechtigung für den genauen Standort; im
    Hintergrund (Widgets, Benachrichtigungen, Offline-Abgleich) sogar mit „Immer zulassen“, das
    Google Play streng prüft. Eine Liste von Heimnetz-Namen in den Einstellungen braucht dieselbe
    Berechtigung, denn die App muss den aktuellen Namen trotzdem lesen, um ihn zu vergleichen.
  - Ohne Berechtigung ginge nur: im WLAN zuerst die lokale Adresse versuchen, sonst die externe.
    In einem fremden WLAN mit derselben lokalen Adresse ginge der API-Key dann an ein fremdes
    Gerät; sicher wäre das nur mit HTTPS und vertrautem Zertifikat auch lokal.
  - Im Web nicht möglich; dort entscheidet der Browser.
- **F3. Wählbare Startseite** (#176, #783): **Entschieden: nicht umsetzen.** Dafür sind die
  Launcher-Shortcuts (B1) da, die direkt die Einkaufsliste, Kaufen, Verbrauchen usw. öffnen.
- **D2. Systemschrift statt Google Sans Flex** (#194, #927): **Entschieden: nein.**
- **Grocy kann es nicht:** Artikel zusammenfassen (#910), nach zwei Spalten gruppieren (#917),
  Ersatzartikel im Einkaufsmodus (#531), automatisches Entfernen (#667), Filter „Ohne Gruppe“ in
  der Produktliste (#1010, Grocy hat ihn nicht).
- **Kein Grocy-Verhalten:** Mengen-Multiplikator (#815), Tabellenansicht (#961), Löschen per
  Wischen (#482).
- **Externe Dienste:** Google Assistant (#389), Barcode Buddy (#890), KI-Bilderkennung (#947),
  Absturzberichte (#960; Datenschutz, Logcat und Feedback gibt es).
- Die übrigen Einträge mit „Bewusst nicht“ stehen in der Triage-Tabelle.

# Erledigt

Alle Punkte unten sind umgesetzt bzw. geprüft und getestet und sollten damit erledigt sein.

## A. Fehler und Sicherheit

**A1. Ein neues Bild löscht das Bild kopierter Produkte mit** (#1004, #948, PR #1008). Grocys
Kopie übernimmt `picture_file_name`, die Kopie zeigt also auf dieselbe Datei.
**Erledigt:** `saveProduct` fragt den Server, ob ein anderes Produkt die Datei noch nutzt, und
löscht sie nur beim letzten Nutzer. Grocys Kopie übernimmt die Umrechnungen (#948); die App lädt
sie nach dem Kopieren jetzt mit und speichert alles in einer Transaktion. Tests im
`MasterDataRepositoryTest` und `MasterDataObjectsRepositoryTest`.

**A2. API-Key bei Weiterleitungen** (Anlass #847). Ktors `HttpRedirect` entfernt bei einem
anderen Host nur `Authorization`, nicht `GROCY-API-KEY`.
**Erledigt:** Ein `RedirectGuard` bricht jede Weiterleitung auf einen anderen Ursprung (Schema,
Host, Port) ab, bevor Key oder Header mitgehen; im Browser mit `redirect: "manual"`. Der Login
zeigt „Der Server leitet nach … weiter, bitte diese Adresse verwenden“. Offline-Aktionen bleiben
dabei in der Warteschlange. Tests: `RedirectGuardTest`, `LoginErrorTest`, `TasksRepositoryTest`.

**A3. Fotos vor dem Hochladen drehen und verkleinern** (#877, PR #904). Grocy dreht nur beim
Anzeigen, gespeichert wird das 5–15 MB große Original mit Aufnahmeort.
**Erledigt:** Android und Web drehen ein Foto nach EXIF, verkleinern es auf höchstens 2048 px und
speichern es als JPEG (PNG bei Transparenz) neu, ohne Metadaten. GIFs und unlesbare Bilder
bleiben unverändert. Tests: `PicturePreparationTest`.

**A4. Robust gegen kaputte Stammdaten** (#959, #833, #226, #977, PR #1007).
**Erledigt:** Der Code war schon null-sicher. Neue Tests mit Produkten, deren Standort oder
Einheit gelöscht wurde (`StockOverviewListTest`, `FormInputsTest`).

**A5. Elternprodukte ohne eigenen Bestand richtig zählen** (#654, #660, #931).
**Erledigt:** Die App verhielt sich schon wie Grocy (Fälligkeit nur bei Menge > 0). Test in
`StockSummaryTest` ergänzt.

**A6. Menge aus der Einkaufsliste bleibt bei Wahl eines Kindprodukts** (#1015).
**Erledigt:** `BookingViewModel` übernimmt die Menge des Einkaufslisten-Eintrags auch für ein
gewähltes Kindprodukt und sendet wie Grocy automatisch ab, wenn eingestellt. Test ergänzt.

**A7. Parität geprüft und angeglichen.**
**Erledigt:**
- #921: Die Menge im Einkaufslisten-Formular ist kein Pflichtfeld mehr, wie in Grocy.
- #849, #888: Grocy setzt beim Wählen eines Bestandseintrags keine Menge ein; die App auch nicht.
- #547: Die Suchen der Bestandsübersicht und der Produktliste finden Grocycodes (`grcy:p:<id>`).
- #1010: Grocy hat keinen Filter „Ohne Gruppe“, also keiner gebaut (siehe „Bewusst nicht“).
- #371: Umlaute werden wie Grocys `accentNeutralise` auf den Grundbuchstaben gefaltet. Test.

**A8. Zeitzone beim Erfassen von Hausarbeiten und Batterien** (#762).
**Erledigt (geprüft, keine Änderung):** Grocys Weboberfläche sendet ebenfalls die Gerätezeit
(`moment()`); die App verhält sich gleich.

**A9. Durchschnittliche Haltbarkeit mit „nie fällig“** (#685).
**Erledigt (geprüft, keine Änderung):** Die App zeigt dafür schon „Unbegrenzt“
(`ShelfLife.Unlimited`).

**A10. Viele Produkte** (#937).
**Erledigt:** `FuzzySearch.Index` normalisiert die Texte einmal, die Tippfehler-Distanz bricht
früh ab. Bei 5000 Produkten etwa 2,5 ms statt 25 ms pro Suche. Tests in `FuzzySearchTest`.

## B. Fehlende Funktionen

**B1. Launcher-Shortcuts (Android)** (#122, #390, #658, #913, PR #953).
**Erledigt:** Dynamische Shortcuts über `ShortcutManagerCompat`: Einkaufsliste, Kaufen,
Verbrauchen, Aufgabe erstellen, Hausarbeit erfassen. Nur wenn angemeldet und das Feature auf dem
Server an ist; aktualisiert bei Login und Konfigurationsänderung. Test: `LauncherShortcutsTest`.

**B2. Hardware-Scanner per Broadcast-Intent** (#969, PR #970, PR #1014, #528).
**Erledigt:** Einstellung „Eingebauter Scanner“ unter Scanner, mit frei einstellbarer Action und
Extra. Die App legt selbst ein DataWedge-Profil an (Zebra) bzw. reserviert den Honeywell-Scanner.
Der Code landet im zuletzt angezeigten Scannerfeld aller zehn Formulare, ohne offene Kamera.
#528 ist damit und mit den Fokusregeln (Scanner oder Feld je Formular) abgedeckt. Tests der
Verarbeitung und Weiterleitung. Der Rest von PR #971 steht unter F2.

**B3. Kamerawahl und Spiegelung** (#55, #668, #689, #818).
**Erledigt:** Einstellung „Frontkamera“ (Android und Web), ohne Frontkamera nimmt die App die
andere. Das Vorschaubild der Frontkamera wird immer gespiegelt, ausgewertet das ungespiegelte
Bild; eine eigene Spiegel-Einstellung braucht es daher nicht. Nachprüfung: Im Web entscheidet
jetzt die Kamera, die der Browser tatsächlich startet, über die Spiegelung, nicht die gewählte
(`isMirrored`, Tests im `ScannerBehaviorTest`).

**B4. Ton beim erfolgreichen Scan** (#846).
**Erledigt:** Einstellung „Ton beim Scannen“, standardmäßig aus. Android über den
Benachrichtigungston (stummes Handy bleibt still), Web über Web Audio.

**B5. Anmeldung hinter einem Auth-Proxy** (#916, #935, #273).
**Erledigt (Android und Uhr):** Eigene Header in der manuellen Anmeldung (z. B. Cloudflare
Access), verschlüsselt mit dem API-Key gespeichert, nicht im Log, mit auf die Uhr übertragen.
`https://user:pass@host` wird zu einem Basic-Auth-Header. Ungültige, reservierte und doppelte
Header werden abgelehnt; eine Weiterleitung auf einen anderen Server stoppt vorher (A2).
Client-Zertifikate (#935) gab es schon. Im Web fragt der Browser selbst. Der Browser-Login mit
Cookie steht unter F1.

**B6. Eigener SOCKS-Proxy** (#130, #885).
**Erledigt:** „Proxy aktivieren“ mit Wahl zwischen HTTP und SOCKS5. Bei SOCKS5 löst der Proxy
die Serveradresse auf.

**B7. Unterstützte Grocy-Versionen** (#196, #223, #399, #431, #511, #514, #644, #736, #772, #837,
#855, #889, #930, #925).
**Erledigt:** Mindestversion 4.0.0 (`GrocyVersions`). Der Login lehnt ältere Server mit klarer
Meldung ab. Die Server-Einstellungen zeigen einen Hinweis bei einer neueren Hauptversion.
„Kopieren“ erscheint erst ab Grocy 4.7.1. Dokumentiert in `network.md`. Tests.

**B8. Einstellungen sichern und wiederherstellen** (#437).
**Erledigt:** Eigene Seite mit „Einstellungen speichern“ und „wiederherstellen“, als JSON-Datei,
zwischen Android und Web austauschbar. Ohne Anmeldungen, Zertifikate, Benachrichtigungen und
Sprache. Unzulässige Werte fallen auf den Standard zurück. Dazu „Alles zurücksetzen“ auf den
Stand einer frischen Installation.

**B9. Lade-Timeout einstellbar** (#151).
**Erledigt:** „Lade-Timeout in Sekunden“ (5–600, Standard 30) unter Netzwerk → Verbindung, gilt
sofort, auch im Web.

## C. Kleinere Verbesserungen

**C1. Einkaufsmodus auf dem Sperrbildschirm** (#965).
**Erledigt:** Einstellung im Einkaufsmodus, `setShowWhenLocked` nur dort (Android 8.1+).

**C2. Foto direkt mit der Kamera aufnehmen** (#536).
**Erledigt:** „Foto aufnehmen“ im Bild-Dialog von Produkt und Rezept, mit Kamera-Berechtigung
erst beim Tippen und Hinweis bei dauerhafter Ablehnung. Im Web nur auf Touch-Geräten.

**C3. Aktueller Bestand in der Erfolgsmeldung nach einer Buchung** (#830).
**Erledigt:** Nach Kaufen und Verbrauchen nennt die Meldung den Bestand, den der Server danach
meldet; fehlt die Antwort, entfällt die Zeile. Tests in `BookingViewModelTest`.

**C4. Open Food Facts: Marke in den Namen übernehmen** (#967).
**Erledigt:** Option unter Verhalten, standardmäßig aus; die erste Marke kommt vor den Namen,
außer er enthält sie schon. Tests.

**C5. „Animationen aus“ beachten** (#597, #814, PR #938).
**Erledigt (geprüft, keine Änderung):** Compose folgt der Animationsskala des Systems.

## D. Entscheidungen des Nutzers

**D3. Gruppen auf der Einkaufsliste einklappen** (#788).
**Erledigt, nur im Einkaufsmodus:** Jede Gruppenüberschrift hat einen schmalen Button zum Ein-
und Ausklappen. Beim Aufklappen öffnet sich erst der Platz, dann erscheinen die Artikel, beim
Einklappen umgekehrt. Die normale Einkaufsliste bleibt unverändert. Tests im
`ShoppingModeViewModelTest`.

**D4. Datumsformat** (#824).
**Erledigt:** Daten folgen der Region und dem Wochenbeginn aus den regionalen Einstellungen von
Android, auch in den Widgets. Kein eigenes Format. Tests: `RegionalLocaleTest`.

## E. Zuerst bewusst nicht, dann doch umgesetzt

**E1. Offline auf die Einkaufsliste setzen** (#874, #384).
**Erledigt:** Neue Artikel und „Zur Einkaufsliste hinzufügen“ landen offline in einer
Warteschlange (Datenbank Version 16) und erscheinen sofort, wie eingegeben. Beim Abgleich gehen
sie zuerst an den Server, Grocy addiert die Menge dann wie gewohnt. Offline angelegte Artikel
lassen sich bis dahin bearbeiten, abhaken und löschen. Die Produktregel in CLAUDE.md ist
angepasst. 12 neue Tests im `ShoppingListRepositoryTest`. Nachprüfung: Scheitert nach Grocys
add-product nur die Abfrage der Artikel-ID, gilt das Hinzufügen trotzdem als erfolgt; vorher wäre
der Artikel in die Warteschlange gegangen und doppelt addiert worden. Test im `GrocyApiTest`.

**E2. Rechnen im Mengenfeld** (#879).
**Erledigt:** Mengenfelder rechnen bei Enter oder der IME-Aktion des Felds: plus, minus, mal,
geteilt und Klammern, Punkt vor Strich. Leerzeichen werden entfernt, „*“, „×“ und „·“ sowie „/“,
„÷“ und „:“ gelten gleich, Komma und Punkt als Dezimaltrennzeichen. Eine falsche Rechnung zeigt
einen Fehler am Feld. Tests: `CalculationTest`. Nachtrag: Die Felder rechnen auch beim
Verlassen, und Speichern liest eine noch stehende Rechnung als ihr Ergebnis (`parseNumberInput`
an allen Stellen, die Zahleneingaben lesen oder prüfen). Tests in `CalculationTest`,
`FormInputsTest`, `BookingViewModelTest`.

## F. Reste, nach Entscheidung des Nutzers umgesetzt

**F1. Browser-Login hinter einem Auth-Proxy** (#829, PR #997). Teil 3 von B5.
**Erledigt (Android, Uhr über das Handy):** „Im Browser anmelden“ in der Gruppe „Anmeldung am
Proxy“ der manuellen Anmeldung öffnet die Grocy-Adresse in einem Vollbild-WebView. Sobald eine
Seite von Grocy erscheint und deren Cookies am Proxy vorbeikommen (geprüft mit Grocys
Systeminfo), schließt es sich; die Cookies werden verschlüsselt mit der Anmeldung gespeichert, als
`Cookie`-Header gesendet und auf die Uhr übertragen. Der Browser nutzt denselben Proxy bzw. Tor
wie die App (ohne Unterstützung im WebView erklärt er das statt zu laden), dieselben vertrauten
Zertifikate und dasselbe Client-Zertifikat und behält danach keine Cookies. Läuft die Anmeldung
ab (Weiterleitung zur Anmeldeseite oder 401), fragt die App über jedem Bildschirm nach einer neuen
Anmeldung im Browser und erneuert sie ohne Datenverlust. Im Web übernimmt das der Browser selbst.
Tests: `ProxyLoginRequestsTest`, `ProxyLoginRenewalTest`, `BrowserLoginTest`, `GrocyApiTest`,
`AuthRepositoryTest`, `LoginManualViewModelTest`, `RequestHeadersTest`, Codec-Test.
Nachprüfung: Eine auf dem Handy erneuerte Anmeldung ersetzt auf der Uhr nur noch die Cookies;
vorher hat sie wie ein neuer Login die Daten der Uhr samt noch nicht gesendeter Abhaken gelöscht.
Tests im `WearConnectionSyncTest`. Außerdem fragt die App jetzt auch nach einer neuen Anmeldung,
wenn der Proxy seine Anmeldeseite unter der Grocy-Adresse statt Grocys Antwort zeigt (z. B.
oauth2-proxy, Authentik-Outpost); ein 403 zählt nicht, das ist auch Grocys Antwort auf fehlende
Rechte.

**F2. Hardware-Scan auf der Startseite** (PR #971).
**Erledigt (Android):** Ein Code des eingebauten Scanners, den kein Scannerfeld annimmt (Startseite,
Listen, Seiten ohne Scanner), öffnet den Dialog „Mit diesem Barcode öffnen“ mit den Buchungen des
Scan-Menüs der Bestandsübersicht (Transfer nur mit Standorten). Die gewählte Seite behandelt den
Code wie einen Scan auf ihr, auch einen unbekannten. Der Code wird nicht mit der Route gespeichert
und steht nicht in der Browser-Adresse, ein Wiederherstellen bucht also nie doppelt. Tests:
`ExternalScannerTest`, `StockRoutesTest`, `BookingViewModelTest`.

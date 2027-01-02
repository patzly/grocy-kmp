---
title: Datenschutzerklärung von Grocy KMP
summary: Wie die inoffiziellen Grocy-KMP-Apps für Android, Wear OS und das Web mit deinen Daten umgehen.
language: de
parent: /grocy-kmp/
---

::: switch
- [English](/grocy-kmp/privacy/)
- [Deutsch](/grocy-kmp/privacy/de/)
:::

Gültig ab 17. Dezember 2026

Grocy KMP sind inoffizielle Apps für Android, Wear OS und das Web, mit denen du einen Server von
[Grocy](https://grocy.info) bedienst, der selbst gehosteten Verwaltung von Lebensmitteln und
Haushalt. Auf deinem Gerät heißt die App „Grocy“. Alles, was du eingibst, geht an den Grocy-Server,
bei dem du dich anmeldest und den du selbst oder jemand deiner Wahl betreibt. Der Entwickler der
Apps betreibt keinen Server, der deine Lebensmittel, Listen oder Anmeldungen erhält. Die Apps
enthalten keine Werbung, keine Analyse und keine Absturzberichte, und sie verfolgen dich nicht.

Unten steht zuerst, was für jede App gilt, dann, was nur für eine von ihnen gilt. Für dich zählen
nur die Teile der App, die du nutzt.

## Nicht das Grocy-Projekt

Patrick Zedler entwickelt diese Apps unabhängig vom Grocy-Projekt und gehört nicht dazu. Diese
Erklärung gilt nur für die Apps. Sie gilt nicht für die Grocy-Software auf deinem Server, ihre
eigene Weboberfläche im Browser, die Website grocy.info oder die öffentlichen Demos.

## Verantwortlicher

Patrick Zedler\
Hauptstraße 60\
78259 Mühlhausen-Ehingen\
Deutschland\
E-Mail: [dev@patrickzedler.com](mailto:dev@patrickzedler.com)

Für die Daten auf deinem Grocy-Server ist verantwortlich, wer diesen Server betreibt, meist du
selbst oder der Hosting-Anbieter deiner Wahl.

## Jede App

### Dein Grocy-Server

Die Apps senden, was du eingibst oder ansiehst (Produkte, Bestand, Einkaufszettel, Rezepte,
Hausarbeiten, Aufgaben, Batterien, Geräte, Benutzer und ihre Dateien), an den Grocy-Server, dessen
Adresse du eingibst, direkt oder über Home Assistant oder einen Proxy, den du angibst. Für die
Anmeldung speichern sie die Adresse des Servers, seinen API-Schlüssel oder Home-Assistant-Token
sowie die Header und Cookies einer Proxy-Anmeldung, die du einrichtest. Die Apps halten eine Kopie
der Serverdaten auf deinem Gerät, damit sie sie auch offline zeigen können. Was auf dem Server mit
den Daten geschieht, entscheidet sein Betreiber. Eine Abmeldung löscht die Kopie; die Anmeldung
bleibt in der Liste der Sitzungen, bis du sie dort entfernst.

### Demo-Server

Wählst du die Demo, verbindet sich die App mit einer öffentlichen Demo des Grocy-Projekts
(`demo.grocy.info`). Alles, was du dort eingibst, sehen alle, bis die Demo einmal täglich
zurückgesetzt wird. Gib dort also keine persönlichen Daten ein.

### Produktdatenbanken (aus, bis du sie einschaltest)

In den Einstellungen unter Verhalten kannst du Open Food Facts, Open Beauty Facts, Open Pet Food
Facts und Open Products Facts einschalten. Nur dann sendet die App, wenn du ein Produkt für einen
unbekannten Barcode anlegst oder auf „Barcode nachschlagen“ tippst, diesen Barcode an die
eingeschalteten Datenbanken und lädt Name, Bild und Angaben des Produkts von dort. Diese Datenbanken
betreibt der Verein Open Food Facts in Frankreich; es gilt seine
[Datenschutzerklärung](https://world.openfoodfacts.org/privacy). Wie jeder Server sehen sie deine
IP-Adresse.

### Feedback und Links

Schickst du Feedback per E-Mail, erhält der Entwickler deine E-Mail-Adresse und was du schreibst.
Das Protokoll der App bleibt auf deinem Gerät; in der E-Mail steht es nur, wenn du es selbst
hineinkopierst. Links in der App (GitHub, Google Play, Transifex, die Website von Grocy) öffnen
diese Websites, für die ihre eigenen Datenschutzerklärungen gelten.

## Android-App (Smartphone, Tablet, Chromebook)

Das gilt für die App aus Google Play ebenso wie für die von F-Droid, IzzyOnDroid oder GitHub.

### Auf deinem Gerät

- Die Anmeldung (Adresse, API-Schlüssel, Token, Proxy-Header und -Cookies, gespeicherte Sitzungen)
  ist mit einem Schlüssel des Android Keystore verschlüsselt, der das Gerät nie verlässt.
  Einstellungen und die Kopie der Serverdaten liegen im privaten Speicher der App.
- Androids Sicherung in dein Google-Konto und die Übertragung auf ein neues Gerät nehmen die
  Einstellungen mit, nie die Serverdaten und nie die verschlüsselte Anmeldung (wie die App aus
  Google Play die Anmeldung wiederherstellt, steht unter „Zusätzlich in der App aus Google Play“).
- Der Barcode-Scanner, das Scannen aufgedruckter Ablaufdaten und NFC-Tags arbeiten auf dem Gerät.
  Kamerabilder werden weder gespeichert noch irgendwohin gesendet.
- Das Protokoll der App wird erst aus dem Systemprotokoll von Android gelesen, wenn du es öffnest,
  und von selbst nirgendwohin gesendet.

### Berechtigungen

- Internet: für die Verbindung zu deinem Grocy-Server.
- Kamera: erst, wenn du den Scanner öffnest.
- Benachrichtigungen, Wecker und Erinnerungen: erst, wenn du Benachrichtigungen einschaltest.
- Lokales Netzwerk oder Geräte in der Nähe: nur, wenn dein Server in deinem Heimnetz steht.
- NFC: um Seiten von Tags zu öffnen, die du mit der App beschrieben hast.

### Im Hintergrund

Die täglichen Benachrichtigungen, die Benachrichtigungen zum Einkaufszettel und die Widgets laden
den aktuellen Stand von deinem Grocy-Server. Was du offline erledigst (Einträge abhaken, Aufgaben
erledigen, Hausarbeiten und Batterien erfassen), wird an deinen Server gesendet, sobald das Gerät
wieder online ist.

### Rezepte importieren

Importierst du ein Rezept, lädt die App die Seite, deren Adresse du eingegeben oder geteilt hast,
direkt von dieser Website, die deine IP-Adresse und den Namen der App sieht.

### Nach Updates suchen (App nicht aus Google Play)

Tippst du auf „Nach Updates suchen“, fragt die App die öffentliche API von GitHub (`api.github.com`)
nach der neuesten Version. GitHub sieht deine IP-Adresse; es gilt seine
[Datenschutzerklärung](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement).
Die App aus Google Play nutzt dafür stattdessen Google Play.

### Proxy, Tor und Zertifikate

Richtest du unter Netzwerk einen HTTP- oder SOCKS5-Proxy oder Tor (Orbot) ein, laufen alle Anfragen
darüber. Client-Zertifikate bleiben in der Schlüsselverwaltung von Android; Zertifikate deines
Servers, denen du vertraust, speichert die App.

### Auf einem anderen Gerät weitermachen

Auf Android-Versionen, die das anbieten, kannst du die geöffnete Seite auf einem anderen Gerät
deines Google-Kontos fortsetzen. Android übergibt diesem Gerät dann nur den Link der Seite und einen
Fingerabdruck (Hash) der Adresse deines Servers, nie die Adresse, einen Schlüssel oder ein Cookie.

## Zusätzlich in der App aus Google Play

- **Google Play** liefert die App aus, aktualisiert sie und wickelt den Kauf der Unlock-App ab. Ob
  die Unlock-App installiert ist, prüft die App auf dem Gerät. Für Google Play und die Google
  Play-Dienste gilt die [Datenschutzerklärung](https://policies.google.com/privacy?hl=de) von
  Google.
- **Anmeldung auf einem neuen Gerät:** Die Anmeldung liegt zusätzlich verschlüsselt in der Sicherung
  der App. Ihren Schlüssel verwahren die Google Play-Dienste als Wiederherstellungsschlüssel und
  bringen ihn Ende-zu-Ende verschlüsselt auf dein neues Gerät, wo nur diese App ihn nutzen kann.
  Google kann die Anmeldung nicht lesen. Eine Abmeldung löscht diesen Schlüssel.
- **ML Kit:** Wählst du den Scanner von ML Kit und wenn du aufgedruckte Ablaufdaten scannst, erkennt
  ML Kit von Google Barcodes und Daten auf dem Gerät. ML Kit sendet Google technische Messwerte
  dazu, wie es arbeitet und genutzt wird, mit Angaben zu Gerät und App und einer Kennung dieser
  Installation, aber ohne Kamerabilder, Barcodes oder erkannten Text.
- **Deine Uhr:** Die App übergibt deine Anmeldung (Adresse, Schlüssel oder Token, Proxy-Header und
  -Cookies, vertraute Zertifikate, Verschlüsselungseinstellung) über die Verbindung der Google
  Play-Dienste zwischen Smartphone und Uhr an deine Wear-OS-Uhr.
- **Assistenten:** Ab Android 16 können Assistenten wie Gemini die App bitten, etwas auf den
  Einkaufszettel zu setzen, zu verbrauchen, einzukaufen, eine Hausarbeit zu erfassen, eine Aufgabe
  zu erledigen oder eine Batterie zu laden, und den Einkaufszettel oder den Bestand eines Produkts
  lesen. Der Assistent erhält dann die Namen und Mengen, nach denen er gefragt hat; es gilt die
  Datenschutzerklärung seines Anbieters.

## Wear-OS-App

- Die Uhr erhält die Anmeldung von der App auf deinem Smartphone (siehe „Zusätzlich in der App aus
  Google Play“), oder du gibst sie mit der Tastatur des Smartphones ein. Sie wird auf der Uhr
  verschlüsselt gespeichert.
- Die Uhr lädt, was sie zeigt, von deinem Grocy-Server und hält eine Kopie davon. Von der App auf
  der Uhr wird nichts gesichert.
- Fügst du per Sprache etwas zum Einkaufszettel hinzu, wandelt die Spracherkennung deiner Uhr sie in
  Text um; es gilt die Datenschutzerklärung ihres Anbieters.
- Kacheln und Komplikationen zeigen Daten aus dieser Kopie auf dem Zifferblatt.

## Web-App auf grocy.patrickzedler.com

Das ist die Web-Version von Grocy KMP, nicht die Weboberfläche, die jeder Grocy-Server mitbringt.
Dieser Abschnitt gilt für `grocy.patrickzedler.com` und die Nightly-Version auf
`grocy-nightly.patrickzedler.com`.

### Hosting

Die Dateien der App liefert Cloudflare Pages von Cloudflare, Inc. (USA) aus. Wenn dein Browser sie
lädt, verarbeitet Cloudflare deine IP-Adresse, die Uhrzeit, die angefragten Dateien und Angaben zu
deinem Browser, um die Seite auszuliefern und vor Angriffen zu schützen; es gilt die
[Datenschutzerklärung](https://www.cloudflare.com/de-de/privacypolicy/) von Cloudflare. Die Seite
setzt keine Cookies und nutzt keine Analyse. Ein Service Worker speichert die Dateien der App in
deinem Browser, damit sie auch offline startet, und fragt die Seite nach einer neuen Version.

### In deinem Browser

- Die App läuft vollständig in deinem Browser und verbindet sich von dort direkt mit deinem
  Grocy-Server; die Seite des Entwicklers sieht diese Verbindung nicht.
- Die Anmeldung (Adresse, API-Schlüssel, Proxy-Header, gespeicherte Sitzungen) und die Einstellungen
  liegen im lokalen Speicher des Browsers für diese Seite, den Browser nicht verschlüsseln: Wer dein
  Browserprofil benutzen kann, kann sie lesen. Nutze die Web-App nur in einem eigenen Browserprofil,
  und melde dich auf fremden Geräten ab und entferne dort die Sitzung.
- Die Kopie der Serverdaten liegt im privaten Dateispeicher des Browsers für diese Seite. Löschst du
  die Daten der Seite im Browser, ist alles entfernt.
- Der Scanner nutzt die Kamera erst, wenn du es erlaubst, und erkennt Barcodes im Browser.
  Kamerabilder werden weder gespeichert noch gesendet.
- Benachrichtigungen zeigt der Browser, solange die App geöffnet ist; ein Push-Dienst wird nicht
  genutzt.
- Die Produktdatenbanken, die du einschaltest, fragt dein Browser direkt (siehe „Jede App“).

## Web-App auf einem eigenen Server

Betreibst du oder jemand anderes die Web-App von Grocy KMP aus ihrem Docker-Image oder ihren
Dateien, ist für das Hosting verantwortlich, wer diesen Server betreibt. Die App selbst arbeitet
dort genau wie unter „In deinem Browser“ beschrieben und sendet nichts an den Entwickler.

## Rechtsgrundlagen und Speicherdauer

Wo der Entwickler personenbezogene Daten verarbeitet, geschieht das nach der
Datenschutz-Grundverordnung (DSGVO): Die sichere Auslieferung der Web-App ist ein berechtigtes
Interesse (Art. 6 Abs. 1 lit. f); die Antwort auf deine E-Mail dient deiner Anfrage (Art. 6 Abs. 1
lit. b und f). E-Mails werden gelöscht, sobald die Anfrage erledigt ist und keine gesetzliche
Pflicht ihre Aufbewahrung verlangt. Daten auf deinem Gerät bleiben dort, bis du dich abmeldest, die
Sitzung entfernst, die Daten der App oder der Seite löschst oder die App deinstallierst.
Übermittlungen an Anbieter in den USA (Cloudflare, GitHub, Google) stützen sich auf das EU-U.S. Data
Privacy Framework oder die Standardvertragsklauseln der EU.

## Deine Rechte

Du hast das Recht auf Auskunft, Berichtigung, Löschung, Einschränkung der Verarbeitung,
Datenübertragbarkeit und Widerspruch (Art. 15 bis 21 DSGVO) sowie das Recht, dich bei einer
Datenschutz-Aufsichtsbehörde zu beschweren. Schreib dafür an die Adresse oben. Daten auf deinem
Grocy-Server erreichen den Entwickler nie; wende dich dafür bitte an den Betreiber dieses Servers.

## Änderungen

Diese Erklärung wird zusammen mit den Apps aktualisiert. Jede Fassung steht im
[Quellcode-Repository](https://github.com/patzly/grocy-kmp/commits/main/privacy) der Apps.

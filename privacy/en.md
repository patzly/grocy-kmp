---
title: Privacy policy of Grocy KMP
summary: How the unofficial Grocy KMP apps for Android, Wear OS and the web handle your data.
parent: /grocy-kmp/
---

::: switch
- [English](/grocy-kmp/privacy/)
- [Deutsch](/grocy-kmp/privacy/de/)
:::

Valid from 17 December 2026

Grocy KMP is a set of unofficial apps for Android, Wear OS and the web for using a server of
[Grocy](https://grocy.info), the self-hosted groceries and household management. On your device the
app is called “Grocy”. Everything you enter goes to the Grocy server you log in to, which you or
someone you chose runs. The developer of the apps runs no server that receives your groceries, lists
or logins. The apps contain no advertising, no analytics and no crash reporting, and they do not
track you.

Below you find what applies to every app first, then what applies only to one of them. Only the
parts of the app you use are relevant to you.

## Not the Grocy project

Patrick Zedler develops these apps independently of the Grocy project and is not part of it. This
policy applies only to the apps. It does not apply to the Grocy software on your server, its own web
interface in the browser, the website grocy.info or the public demos.

## Who is responsible

Patrick Zedler\
Hauptstraße 60\
78259 Mühlhausen-Ehingen\
Germany\
Email: [dev@patrickzedler.com](mailto:dev@patrickzedler.com)

For the data on your Grocy server, whoever runs that server is responsible, usually you or the
hosting provider you chose.

## Every app

### Your Grocy server

The apps send what you enter or look at (products, stock, shopping lists, recipes, chores, tasks,
batteries, equipment, users and their files) to the Grocy server whose address you enter, directly
or through Home Assistant or a proxy you name. To log in, they store the server's address, its API
key or Home Assistant token, and the headers and cookies of a proxy login you set up. The apps keep
a copy of the server's data on your device so that they can show it offline. The server's operator
decides what happens to the data there. Logging out removes the copy; the login is kept in the list
of sessions until you remove it there.

### Demo server

If you choose the demo, the app connects to a public demo of the Grocy project (`demo.grocy.info`).
Everything entered there is visible to everyone until the demo is reset once a day, so do not enter
personal information there.

### Product databases (off unless you turn them on)

In the settings under Behavior you can turn on Open Food Facts, Open Beauty Facts, Open Pet Food
Facts and Open Products Facts. Only then, when you create a product for an unknown barcode or tap
“Look up barcode”, the app sends that barcode to the databases you turned on and loads the product's
name, picture and details from them. These databases are run by the Open Food Facts association in
France; their [privacy policy](https://world.openfoodfacts.org/privacy) applies. Like every server,
they see your IP address.

### Feedback and links

If you send feedback by email, the developer receives your email address and what you write. The
app's log stays on your device; it is only part of the email if you copy it in yourself. Links in
the app (GitHub, Google Play, Transifex, the Grocy website) open those websites, whose own privacy
policies apply.

## Android app (phone, tablet, Chromebook)

This applies to the app from Google Play as well as to the one from F-Droid, IzzyOnDroid or GitHub.

### On your device

- The login (address, API key, token, proxy headers and cookies, saved sessions) is encrypted with a
  key of the Android Keystore that never leaves the device. Settings and the copy of the server's
  data are stored in the app's private storage.
- Android's backup to your Google account and a transfer to a new device take the settings along,
  never the server's data and never the encrypted login (see “Additionally in the app from Google
  Play” for how that app restores the login).
- The barcode scanner, scanning printed due dates and NFC tags work on the device. Camera images are
  neither stored nor sent anywhere.
- The app's log is read from Android's system log only when you open it, and it is not sent anywhere
  by itself.

### Permissions

- Internet: to connect to your Grocy server.
- Camera: only when you open the scanner.
- Notifications, alarms and reminders: only when you turn on notifications.
- Local network or nearby devices: only when your server is in your home network.
- NFC: to open pages from tags you wrote with the app.

### In the background

Daily notifications, the notifications about the shopping list and the home screen widgets load the
current state from your Grocy server. Actions taken offline (checking off items, completing tasks,
tracking chores and batteries) are sent to your server once the device is online again.

### Importing recipes

When you import a recipe, the app loads the page whose address you entered or shared directly from
that website, which sees your IP address and the app's name.

### Checking for updates (app not from Google Play)

When you tap “Check for updates”, the app asks GitHub's public API (`api.github.com`) for the newest
release. GitHub sees your IP address; its [privacy
statement](https://docs.github.com/site-policy/privacy-policies/github-general-privacy-statement)
applies. The app from Google Play uses Google Play for this instead.

### Proxy, Tor and certificates

If you set up an HTTP or SOCKS5 proxy or Tor (Orbot) under Network, all requests go through it.
Client certificates stay in Android's key chain; certificates of your server you trust are stored in
the app.

### Continuing on another device

On Android versions that offer it, you can continue the page you are on with another device of your
Google account. Android then hands only the page's link and a fingerprint (hash) of your server's
address to that device, never the address, a key or a cookie.

## Additionally in the app from Google Play

- **Google Play** delivers and updates the app, and it handles the purchase of the unlock app. The
  app checks on the device whether the unlock app is installed. Google's [privacy
  policy](https://policies.google.com/privacy) applies to Google Play and Google Play services.
- **Login on a new device:** the login is also stored encrypted in the app's backup. Its key is kept
  by Google Play services as a restore key and carried end-to-end encrypted to your new device,
  where only this app can use it. Google cannot read the login. Logging out deletes this key.
- **ML Kit:** if you choose the ML Kit scanner and when you scan printed due dates, Google's ML Kit
  recognizes barcodes and dates on the device. ML Kit sends Google technical metrics about how it
  performs and is used, with details of the device and the app and an identifier of this
  installation, but without camera images, barcodes or recognized text.
- **Your watch:** the app hands your login (address, key or token, proxy headers and cookies,
  trusted certificates, encryption setting) to your Wear OS watch through Google Play services'
  connection between phone and watch.
- **Assistants:** on Android 16 and newer, assistants like Gemini can ask the app to put something
  on the shopping list, consume, purchase, track a chore, complete a task or charge a battery, and
  read the shopping list or a product's stock. The assistant then receives the names and amounts it
  asked for; the privacy policy of that assistant's provider applies.

## Wear OS app

- The watch receives the login from the app on your phone (see “Additionally in the app from Google
  Play”), or you enter it with the phone's keyboard. It is stored encrypted on the watch.
- The watch loads the data it shows from your Grocy server and keeps a copy of it. Nothing of the
  watch app is backed up.
- If you add something to the shopping list by voice, the speech recognition of your watch turns it
  into text; its provider's privacy policy applies.
- Tiles and complications show data from that copy on the watch face.

## Web app at grocy.patrickzedler.com

This is the web version of Grocy KMP, not the web interface every Grocy server brings along. This
section applies to `grocy.patrickzedler.com` and the nightly version at
`grocy-nightly.patrickzedler.com`.

### Hosting

The app's files are delivered by Cloudflare Pages of Cloudflare, Inc. (USA). When your browser loads
them, Cloudflare processes your IP address, the time, the requested files and your browser's details
to deliver the site and protect it from attacks; Cloudflare's [privacy
policy](https://www.cloudflare.com/privacypolicy/) applies. The site sets no cookies and uses no
analytics. A service worker stores the app's files in your browser so that it starts offline, and
checks the site for a new version.

### In your browser

- The app runs entirely in your browser and connects from there directly to your Grocy server; the
  developer's site does not see this traffic.
- The login (address, API key, proxy headers, saved sessions) and the settings are stored in the
  browser's local storage for this site, which browsers do not encrypt: anyone who can use your
  browser profile can read them. Use the web app only in a browser profile of your own, and log out
  and remove the session on devices of others.
- The copy of the server's data is stored in the browser's private file storage for this site.
  Clearing the site's data in the browser removes all of it.
- The scanner uses the camera only after you allow it, and recognizes barcodes in the browser.
  Camera images are neither stored nor sent.
- Notifications are shown by the browser while the app is open; no push service is used.
- The product databases you turn on are asked directly by your browser (see “Every app”).

## Web app on a server of your own

If you or someone else runs the web app of Grocy KMP from its Docker image or its files, whoever
runs that server is responsible for the hosting. The app itself works there exactly as described
under “In your browser” and sends nothing to the developer.

## Legal bases and storage periods

Where the developer processes personal data, this is based on the General Data Protection Regulation
(GDPR): delivering the web app securely is a legitimate interest (Art. 6(1)(f)); answering your
email serves your request (Art. 6(1)(b) and (f)). Emails are deleted once the request is settled and
no legal obligation requires keeping them. Data on your device stays there until you log out, remove
the session, clear the app's or the site's data, or uninstall the app. Transfers to providers in the
USA (Cloudflare, GitHub, Google) are based on the EU-U.S. Data Privacy Framework or the EU's
standard contractual clauses.

## Your rights

You have the right to access, rectification, erasure, restriction of processing, data portability
and to object (Art. 15 to 21 GDPR), and the right to lodge a complaint with a data protection
supervisory authority. Write to the address above. Data on your Grocy server never reaches the
developer; please turn to that server's operator for it.

## Changes

This policy is updated together with the apps. Every version is in the apps' [source code
repository](https://github.com/patzly/grocy-kmp/commits/main/privacy).

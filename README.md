<img src="assets/header.png" />

# Grocy KMP

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)  [![Release](https://img.shields.io/github/v/release/patzly/grocy-kmp?label=Release)](https://github.com/patzly/grocy-kmp/releases)  [![APK Downloads](https://img.shields.io/github/downloads/patzly/grocy-kmp/total.svg?label=APK%20Downloads)](https://github.com/patzly/grocy-kmp/releases)

> This project is developed with the help of AI. Grocy KMP is a very large undertaking: a complete client for every part of Grocy on phones, tablets, watches and the web. I wouldn't have the time to build it alone, and without AI it would have cost at least several years of my spare time. Every change is still planned, reviewed and tested by me.

Grocy KMP is an unofficial open-source client for [Grocy](https://grocy.info/) ([source code](https://github.com/grocy/grocy)), a self-hosted grocery and household management solution for your home. It is developed independently and is not affiliated with the Grocy project.

It is the successor of [Grocy Android](https://github.com/patzly/grocy-android), rebuilt from the ground up with Kotlin Multiplatform and Compose Multiplatform. It brings all the features Grocy Android was missing, uses the most modern technologies and follows current best practices: Material 3 Expressive, layouts for every screen size, offline-first data and thorough tests. The same code powers the Android app, the Wear OS app and the web app.

Grocy KMP uses Grocy's official API. Its pages, forms and lists match Grocy's web frontend, so you find your way immediately, with a native interface, powerful barcode scanning and as few taps as possible.

**This app requires a running self-hosted instance of the [Grocy server application](https://grocy.info/).**  
It is a **companion** app, therefore it **cannot run standalone** or manage products itself.  
You can try it using the demo option available on the login screen.

<p align="center">
  <img alt="Your household at a glance" width="32%" src="assets/screenshots/generated-rounded/phone_1.png" />
  <img alt="Know what’s in stock" width="32%" src="assets/screenshots/generated-rounded/phone_2.png" />
  <img alt="Shop together, even offline" width="32%" src="assets/screenshots/generated-rounded/phone_3.png" />
  <img alt="Scan instead of typing" width="32%" src="assets/screenshots/generated-rounded/phone_4.png" />
  <img alt="Cook with what you have" width="32%" src="assets/screenshots/generated-rounded/phone_5.png" />
  <img alt="Plan your week" width="32%" src="assets/screenshots/generated-rounded/phone_6.png" />
</p>

## Downloads

<a href='https://play.google.com/store/apps/details?id=com.patrickzedler.grocy'><img alt='Get it on Google Play' height="80" src='assets/badge_playstore.png'/></a><a href='https://github.com/patzly/grocy-kmp/releases'><img alt='Get it on GitHub' height="80" src='assets/badge_github.png'/></a>

If you want to try new features right after development, you can download a [nightly build APK](https://github.com/patzly/grocy-kmp/releases/tag/nightly) for that.

Grocy KMP is a new app with its own package name, so it does not update Grocy Android. Install it next to it, log in once and uninstall Grocy Android when everything works.

The Wear OS app is installed from Google Play on your watch; it takes the login from the Google Play version of the phone app by itself.

### Web app

The web app runs in every current browser, without installing anything: open **[grocy.patrickzedler.com](https://grocy.patrickzedler.com/)** and log in. The newest development state runs at [grocy-nightly.patrickzedler.com](https://grocy-nightly.patrickzedler.com/), with its own logins and data.

To use it like an app, install it from the browser: in Chrome or Edge with "Install" in the address bar or the menu, on Android with "Add to home screen", in Safari on iPhone or iPad with "Share" › "Add to Home Screen". It then opens in its own window, starts without loading the app again and updates itself after asking you.

Your Grocy server must be reachable with `https`, because browsers block plain `http` requests from a secure page. Logging in through Home Assistant ingress is not possible in browsers; assign a port to the Grocy add-on instead.

The web app only delivers its files: your browser talks to your Grocy server directly, your data never passes through the server of the web app.

#### Hosting the web app yourself

If you run Grocy on your own server, you can serve the web app from it too. Every release comes as a Docker image for `amd64` and `arm64`, an nginx without root rights on port 8080:

```yaml
services:
  grocy-kmp-web:
    image: ghcr.io/patzly/grocy-kmp-web:latest
    restart: unless-stopped
    ports:
      - "8080:8080"
```

Without Docker, unpack `Grocy-web-<version>.zip` of a [release](https://github.com/patzly/grocy-kmp/releases) into any static web server. It needs no configuration; only very old servers lack the type `application/wasm` for `.wasm` files.

Put it behind your reverse proxy with `https`, like Grocy itself: browsers allow the camera, installing and offline use only on secure pages. A path below Grocy's own address, e.g. `https://grocy.example.com/app/`, works too and keeps everything on one address. Updates come with a new image or ZIP; installed web apps notice them by themselves.

## Why Grocy KMP?

Grocy's web frontend works in any browser and covers everything. Grocy KMP shows the same pages, forms and lists, made for your phone, tablet and watch:

* **Barcode scanning** with a native camera scanner right in every form, much faster and more reliable than in the browser, or with the built-in scanner of devices like Zebra and Honeywell; with the unlock app also the due dates printed on packages
* **Works offline**: everything you looked at stays readable without a connection. Put items on the shopping list, check them off and edit their notes, complete tasks, track and skip chores, charge batteries and mark meal plan entries done in the cellar or the store; it is all sent when you are back online, without overwriting what others changed in the meantime, and a page shows what is still waiting
* **Wear OS app** for what is quick to do on the wrist: check off and add to the shopping list by voice, track chores and batteries, complete tasks, consume or open products that are due, follow a recipe step by step from the meal plan. With widgets for every area, complications for your watch face and the login taken from your phone, without typing
* **Everything at a glance** on the start screen: what is due, what is missing, what is planned for today
* **Notifications** every day about due products, chores, tasks and batteries
* **Home screen widgets** for the shopping list, tasks and the calendar
* **NFC tags and QR codes** with `grocy://` links, e.g. one at the pantry that opens Consume for a product, or one at the washing machine that tracks a chore
* **Recipe import** from Chefkoch, Allrecipes, BBC Good Food and most other recipe sites, by link or the share menu of your browser, with ingredients matched to your products, nutrition facts and times included
* **Several accounts and servers**, switched with one swipe
* **Material 3 Expressive** design with dynamic colors, dark mode and layouts for every screen size, from phones to desktops
* **Accessibility** in every screen: labels for screen readers, headings, announced errors, large touch targets and a sensible focus order

## Features

* Start screen with an overview of everything, in the order you choose
* Stock overview with reports, stock entries and stock journal
* Purchase, consume, transfer and inventory
* Shopping lists with in-store shopping mode
* Recipes with their cards and the meal plan, imported from Chefkoch, Allrecipes and most other recipe sites (Android)
* Chores, tasks, batteries, equipment and calendar; tasks, chores and batteries can be copied, which Grocy's web frontend cannot
* Editing of all master data, including userfields and userentities, and of the users and their permissions
* Fast barcode scanning, also of Grocycodes and with the built-in scanners of Zebra, Honeywell and other devices
* Amount fields that calculate, e.g. `6*250`
* Open Food Facts and its sister databases fill in new products
* Printing of shopping lists, recipes, the meal plan and manuals, with Grocy's print options
* Daily notifications about what is due
* Home screen widgets for the shopping list, tasks and calendar
* Launcher shortcuts to the pages you choose, e.g. the shopping list, purchase, consume or the meal plan (Android)
* Offline check offs and executions of shopping list items, tasks, chores, batteries and meal plan entries and offline additions to the shopping list, sent automatically when back online
* Wear OS app with the shopping list, chores, tasks, due products, meal plan with recipes and batteries, with widgets and watch face complications
* Web app that works like the Android app
* Several accounts and servers, quick switching between them
* Still logged in after moving to a new phone with Android's backup (Google Play version)
* Backup of the settings as a file, also between Android and the web app
* Layouts for phones, foldables, tablets and desktops, with several windows, keyboard shortcuts and drag and drop
* Dark mode and dynamic color support
* Accessible with screen readers, keyboard and mouse
* No ads or analytics

## Unlock app

The [unlock app](https://play.google.com/store/apps/details?id=xyz.zedler.patrick.grocy.unlock) is a small purchase on Google Play that supports the development. It is the same one as for Grocy Android, so if you already bought it, it works here too. Once installed, the Google Play version of Grocy KMP can use the ML Kit barcode scanner and scan the due dates printed on packages.

## Compatibility

Grocy KMP requires Grocy 4.4.2 or newer on the server, and at least Android 7.0 Nougat on phones and tablets and Wear OS 3 on watches. The GitHub version works properly on devices without any Google service installed.

It is also possible to use the Grocy add-on of a [Home Assistant](https://www.home-assistant.io/getting-started/) server; the login supports its ingress directly.

This app supports `https` encryption
- if your server uses a certificate which is signed by a public and trusted [certificate authority (CA)](https://en.wikipedia.org/wiki/Certificate_authority). To meet this requirement, you can use a free certificate from [letsencrypt.org](https://letsencrypt.org/) for your server.
- if your server uses a self-signed certificate. In this case the certificate must be stored in the Android user certificate store.
- if your server requires a client certificate, which you can add in the server settings of the app.

Connections can also go through an HTTP or SOCKS5 proxy or Tor.

A server behind an authentication proxy works too: the login takes extra headers, e.g. for Cloudflare Access or basic auth, and on Android a login in the browser for proxies like Authelia or Authentik, which the app asks to renew when it expires. The Wear OS app takes both from the phone.

## Contribution

If you run into a bug or miss a feature, please [open an issue](https://github.com/patzly/grocy-kmp/issues) in this repository.

Like the grocy project, Grocy KMP can be translated, too. The source language is English, every other language is translated on [Transifex](https://app.transifex.com/patzly/grocy-kmp). The first version of each translation was made with AI; since the project is on Transifex, new translations and improvements come only from the volunteer translators there. I maintain the German translation myself because it's my mother tongue.
Languages that are translated to more than 80 % are pushed into this repository automatically. You can help translate this project at [Transifex](https://app.transifex.com/patzly/grocy-kmp) if your language is incomplete, contains typos or is not available yet.

If you want to work on the code, read [CONTRIBUTING.md](CONTRIBUTING.md) first.

Thanks for your contributions!

## About

Grocy KMP is developed by me, [Patrick Zedler](https://github.com/patzly). It continues Grocy Android, which my brother [Dominic Zedler](https://github.com/dominiczedler) and I started in 2020.

I'd like to thank the developer of Grocy, [Bernd Bestel](https://berrnd.de/), without whose great work this app would never have been possible.

## License

Copyright &copy; 2026 Patrick Zedler. All rights reserved.

[GNU General Public License version 3](https://www.gnu.org/licenses/gpl.txt)

> Grocy KMP is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
>
> Grocy KMP is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for more details.

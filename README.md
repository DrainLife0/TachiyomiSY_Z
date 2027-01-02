<!-- Modified by DrainLife for Ikkiyomi, see CHANGES.md -->
**English** · [Français](README.fr.md)

<img src=".github/readme-images/app-icon.png" alt="" width="96">

# Ikkiyomi

A personal, unofficial version of [TachiyomiSY](https://github.com/jobobby04/TachiyomiSY), a free and open source manga reader for Android that is itself based on [Mihon](https://github.com/mihonapp/mihon).

I'm just an amateur: I add the few features I wanted for myself, with no pretension and no warranty. All the credit goes to the original authors, and I thank them for their work.

The code of this version is written with the help of [Claude](https://claude.com), the AI made by Anthropic.

> [!IMPORTANT]
> This version is neither made nor supported by the TachiyomiSY and Mihon teams. Please don't report its problems to them.

> **🟢 Please note: less access to your phone, for better security**
>
> From version 1.13.2.2, Ikkiyomi no longer asks for access to:
> * **the camera**. It was only used to scan the key of a sync server, which you now type or paste.
> * **external storage**. The app only uses the folder you choose. Android 10 or higher is required.
>
> **Google Drive** sync is also removed. The aim is to do without the services of Google, and of Big Tech in general, to sync your library. Backups and sync through a personal server are still available.

## What's new

The main changes compared with TachiyomiSY:

* **Search:** language and 18+ filters, and ten sources at a time. A source that takes more than 10 seconds is given up on, with a button to try it again
* **"Test sources":** a button in the Sources tab to see which sources answer
* **Migration:** prefers a source that has reached your current chapter, never picks one without chapters, and keeps in the list what couldn't be migrated
* **Library and feed:** the app opens faster, a search hides the categories without results, and the feed loads five sources at a time
* **Outdated extensions:** a message instead of an app that closes
* **Look, optional:** a total black dark theme and a more visible cover behind the title

**[See all the features and fixes, by date](WHATS_NEW.md)**

Everything else comes from TachiyomiSY: see [its list of features](https://github.com/jobobby04/TachiyomiSY#features).

## Download

**[Download the latest version](https://github.com/DrainLife0/Ikkiyomi/releases/latest)**, for Android 10 or higher. On Android 8 and 9, stay on [1.13.2.1](https://github.com/DrainLife0/Ikkiyomi/releases/tag/1.13.2.1): the app will offer the next versions, but they won't install.

* Most recent phones: `Ikkiyomi-arm64-v8a.apk`
* If you're not sure: `Ikkiyomi.apk`, bigger but made for every device

It installs next to the original app, then offers its own updates. To bring your library over, create a backup in the app you use now and restore it in this one.

To get the original app, go to the [TachiyomiSY page](https://github.com/jobobby04/TachiyomiSY#download).

## Issues, Feature Requests and Contributing

To report a problem or suggest an idea for Ikkiyomi, [open an issue here](https://github.com/DrainLife0/Ikkiyomi/issues), in English or French. It's a personal project: I can't promise an answer or a fix. Extensions are not made here, so their problems can't be fixed here.

See also the [contributing guide](CONTRIBUTING.md) and the [code of conduct](CODE_OF_CONDUCT.md).

## Thanks

* [TachiyomiSY](https://github.com/jobobby04/TachiyomiSY), by jobobby04 and [its contributors](https://github.com/jobobby04/TachiyomiSY/graphs/contributors)
* [Mihon](https://github.com/mihonapp/mihon) and [its contributors](https://github.com/mihonapp/mihon/graphs/contributors)
* The projects TachiyomiSY says it builds on or takes features from: TachiyomiAZ, J2K and Neko
* The people TachiyomiSY thanks: Az, She11Shocked, Carlos and Goldbattle for manga recommendations, and She11Shocked for the tracking filter and the search by tracking status
* AntsyLich and cuong-tran, for fixes taken from Mihon's code in development: [sources of the same name](https://github.com/mihonapp/mihon/commit/2d8f0075d1ccca6eac8e8bf2b186990182085d8b), [titles in migration](https://github.com/mihonapp/mihon/commit/762f71d4db313f3cf461ce14d59b2bf4d3f93252), [keyboard](https://github.com/mihonapp/mihon/commit/31290404705828be6de0a91dfcf8ceccf5d002eb), [reader arrow](https://github.com/mihonapp/mihon/commit/42edc14e37a1b87794ffe1d893d9b1106dd58901) and [theme](https://github.com/mihonapp/mihon/commit/dc9428d8d4dacb6b0a4f166dee849d0a6ab3dfef)
* YozenPixel, for the [categories hidden while searching](https://github.com/jobobby04/TachiyomiSY/pull/1700), proposed to TachiyomiSY
* Smol Ame, for the ideas of the [total black theme](https://github.com/Smol-Ame/Chai/commit/6925e623078b0bfef3d442beb65166008853fba5) and the [more visible cover](https://github.com/Smol-Ame/Chai/commit/87608ff9e4e4bb0657fb566630df8a04381bcf1c), from Chai
* [Komikku](https://github.com/komikku-app/komikku), for the idea of grouping the chapters of a manga in the Updates tab, itself inspired by J2K
* Google, for the [Material Symbols](https://github.com/google/material-design-icons) icon used by the "Test sources" button

## License

Ikkiyomi is under the [Apache License 2.0](LICENSE), like the projects it comes from. [CHANGES.md](CHANGES.md) lists the files changed from TachiyomiSY.

Mihon's copyright notice:

> Copyright © 2015 Javier Tomás<br>
> Copyright © 2024 Mihon Open Source Project

The developers of this application have no affiliation with the content providers available, and this application hosts no content.

<!-- Modified by DrainLife for TachiyomiSY_Z, see CHANGES.md -->
**English** · [Français](README.fr.md)

# TachiyomiSY_Z

A personal, unofficial version of [TachiyomiSY](https://github.com/jobobby04/TachiyomiSY), a free and open source manga reader for Android that is itself based on [Mihon](https://github.com/mihonapp/mihon).

I'm just an amateur: I add the few features I wanted for myself, with no pretension and no warranty. All the credit goes to the original authors, and I thank them for their work.

The code of this version is written with the help of [Claude](https://claude.com), the AI made by Anthropic.

> [!IMPORTANT]
> This version is neither made nor supported by the TachiyomiSY and Mihon teams. Please don't report its problems to them.

## What's new

What this version adds (🆕) or fixes (🔧) compared with TachiyomiSY.

<!-- One short line per feature (🆕) or fix (🔧), under its date, newest date first. Keep README.fr.md in step. -->

> **2 January 2027**
>
> * 🆕 "Test sources" has its own icon in the Sources tab, no menu to open first
> * 🔧 The app no longer asks for the camera: the key of a personal sync server is typed or pasted, without the scan button
> * 🔧 The app no longer asks for the storage permission, and needs Android 10 or higher
> * 🔧 An entry that couldn't be migrated stays in the migration list, with a message, instead of disappearing as if it had worked
> * 🔧 A deep search in a migration keeps the match found when the source is too slow to answer all of its queries
> * 🔧 An outdated extension can no longer close the app while you browse it
> * 🔧 A source that drops its own request shows an error instead of loading forever, and no longer stops a whole migration
> * 🔧 An outdated extension can no longer close the app while its chapters load, in a migration for example
> * 🔧 "Has results" keeps showing the sources that took too long, so you can try them again
> * 🔧 Turning down a source picked by hand in a migration keeps the one already found
> * 🔧 A migration no longer gets stuck on a source that drops its own request
> * 🔧 Filters changed while searching a single extension no longer replace your saved ones
> * 🔧 Cancelling "Test sources" no longer blames your connection
>
> **1 January 2027**
>
> * 🆕 Language and 18+ filters in global search
> * 🆕 An empty global search says why, with a button to search all your sources
> * 🆕 Search, feed and migration give up on a source after 10 seconds; search and feed let you try it again
> * 🆕 "Test sources" screen, to see which sources answer
> * 🆕 The feed loads five sources at a time instead of one
> * 🆕 Bulk migration prefers a source that has reached your current chapter, and shows which sources failed
> * 🆕 The app is named TachiyomiSY_Z, to tell it apart from the original
> * 🆕 A green plus on the app icon, and an ID of its own to install it next to the original
> * 🆕 The app looks for updates of this version, never of the original
> * 🆕 Searching the library hides the categories without results, and closing the search stays on the one you were looking at
> * 🆕 The app opens faster, above all with a large library
> * 🆕 Global search asks ten sources at a time instead of five
> * 🆕 Optional: a total black dark theme, navigation bar, panels and dialogs included
> * 🆕 Optional: a more visible cover behind the title of a manga, from 25 to 75%
> * 🔧 Migration no longer picks a source without chapters
> * 🔧 Sources that don't answer no longer hold up the others
> * 🔧 The feed shows the real error instead of "No results found"
> * 🔧 An outdated extension shows a message instead of risking a crash
> * 🔧 Changing a filter right after starting a search no longer mixes up the results
> * 🔧 Two sources with the same name and language no longer hide each other in global search
> * 🔧 Migration ignores capital letters when comparing titles
> * 🔧 The keyboard no longer comes back after a search
> * 🔧 The reader's back arrow leads to the manga when a notification opened the chapter while the app was closed
> * 🔧 The theme of a restored backup applies at once

Everything else comes from TachiyomiSY: see [its list of features](https://github.com/jobobby04/TachiyomiSY#features).

## Download

**[Download the latest version](https://github.com/DrainLife0/TachiyomiSY_Z/releases/latest)**, for Android 10 or higher. On Android 8 and 9, stay on [1.13.2.1](https://github.com/DrainLife0/TachiyomiSY_Z/releases/tag/1.13.2.1): the app will offer the next versions, but they won't install.

* Most recent phones: `TachiyomiSY_Z-arm64-v8a.apk`
* If you're not sure: `TachiyomiSY_Z.apk`, bigger but made for every device

It installs next to the original app, then offers its own updates. To bring your library over, create a backup in the app you use now and restore it in this one.

To get the original app, go to the [TachiyomiSY page](https://github.com/jobobby04/TachiyomiSY#download).

## Issues, Feature Requests and Contributing

To report a problem or suggest an idea for TachiyomiSY_Z, [open an issue here](https://github.com/DrainLife0/TachiyomiSY_Z/issues), in English or French. It's a personal project: I can't promise an answer or a fix. Extensions are not made here, so their problems can't be fixed here.

See also the [contributing guide](CONTRIBUTING.md) and the [code of conduct](CODE_OF_CONDUCT.md).

## Thanks

* [TachiyomiSY](https://github.com/jobobby04/TachiyomiSY), by jobobby04 and [its contributors](https://github.com/jobobby04/TachiyomiSY/graphs/contributors)
* [Mihon](https://github.com/mihonapp/mihon) and [its contributors](https://github.com/mihonapp/mihon/graphs/contributors)
* The projects TachiyomiSY says it builds on or takes features from: TachiyomiAZ, J2K and Neko
* The people TachiyomiSY thanks: Az, She11Shocked, Carlos and Goldbattle for manga recommendations, and She11Shocked for the tracking filter and the search by tracking status
* AntsyLich and cuong-tran, for fixes taken from Mihon's code in development: [sources of the same name](https://github.com/mihonapp/mihon/commit/2d8f0075d1ccca6eac8e8bf2b186990182085d8b), [titles in migration](https://github.com/mihonapp/mihon/commit/762f71d4db313f3cf461ce14d59b2bf4d3f93252), [keyboard](https://github.com/mihonapp/mihon/commit/31290404705828be6de0a91dfcf8ceccf5d002eb), [reader arrow](https://github.com/mihonapp/mihon/commit/42edc14e37a1b87794ffe1d893d9b1106dd58901) and [theme](https://github.com/mihonapp/mihon/commit/dc9428d8d4dacb6b0a4f166dee849d0a6ab3dfef)
* YozenPixel, for the [categories hidden while searching](https://github.com/jobobby04/TachiyomiSY/pull/1700), proposed to TachiyomiSY
* Smol Ame, for the ideas of the [total black theme](https://github.com/Smol-Ame/Chai/commit/6925e623078b0bfef3d442beb65166008853fba5) and the [more visible cover](https://github.com/Smol-Ame/Chai/commit/87608ff9e4e4bb0657fb566630df8a04381bcf1c), from Chai
* Google, for the [Material Symbols](https://github.com/google/material-design-icons) icon used by the "Test sources" button

## License

TachiyomiSY_Z is under the [Apache License 2.0](LICENSE), like the projects it comes from. [CHANGES.md](CHANGES.md) lists the files changed from TachiyomiSY.

Mihon's copyright notice:

> Copyright © 2015 Javier Tomás<br>
> Copyright © 2024 Mihon Open Source Project

The developers of this application have no affiliation with the content providers available, and this application hosts no content.

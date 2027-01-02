<!-- SY-specific file -->
**English** · [Français](WHATS_NEW.fr.md) · [Home page](README.md)

# What's new in Ikkiyomi

What this version adds (🆕) or fixes (🔧) compared with [TachiyomiSY](https://github.com/jobobby04/TachiyomiSY), day by day. To see what each published version contains, go to the [releases](https://github.com/DrainLife0/Ikkiyomi/releases).

<!-- One short line per feature (🆕) or fix (🔧), under its date, newest date first. Keep WHATS_NEW.fr.md in step. -->

## 2 January 2027

* 🆕 The app has a new name, Ikkiyomi, and a new logo
* 🆕 The app has a new ID and a new signing key. Version 1.13.2.3 installs next to 1.13.2.1 and 1.13.2.2 instead of updating them: move your library with a backup, then uninstall the old app
* 🆕 "Test sources" has its own icon in the Sources tab, no menu to open first
* 🆕 The Updates tab groups the chapters a manga got on the same day, tap the line to see them. A switch in the tab's filters brings the full list back
* 🆕 Choose the category the library opens on, in the library settings
* 🆕 "Test sources" is also in the Migration tab. The sources that don't answer move to the top, with the reason in red
* 🆕 A notification tells you when an automatic backup fails
* 🔧 A secure connection error now advises you to try another DNS
* 🔧 The crash screen sends you to this project's page instead of the original's Discord
* 🔧 Google's measurement tools are removed, with their two switches
* 🔧 Better protection of the keys and logins kept by the app
* 🆕 The texts added by Ikkiyomi are translated into French
* 🔧 "Test sources" is faster: it tests 10 sources at a time instead of 5
* 🔧 "Test sources" and the global search ask an extension for 2 languages at a time at most, so that its site is less likely to block you
* 🔧 The app no longer asks for the camera: the key of a personal sync server is typed or pasted, without the scan button
* 🔧 The app no longer asks for the storage permission, and needs Android 10 or higher
* 🔧 An entry that couldn't be migrated stays in the migration list, with a message, instead of disappearing as if it had worked
* 🔧 A deep search in a migration keeps the match found when the source is too slow to answer all of its queries
* 🔧 An outdated extension can no longer close the app while you browse it
* 🔧 Google Drive sync is removed, to do without Google's services. It didn't work in this version, and signing in closed the app
* 🔧 A source that drops its own request shows an error instead of loading forever, and no longer stops a whole migration
* 🔧 An outdated extension can no longer close the app while its chapters load, in a migration for example
* 🔧 "Has results" keeps showing the sources that took too long, so you can try them again
* 🔧 Turning down a source picked by hand in a migration keeps the one already found
* 🔧 A migration no longer gets stuck on a source that drops its own request
* 🔧 Filters changed while searching a single extension no longer replace your saved ones
* 🔧 Cancelling "Test sources" no longer blames your connection

## 1 January 2027

* 🆕 Language and 18+ filters in global search
* 🆕 An empty global search says why, with a button to search all your sources
* 🆕 Search, feed and migration give up on a source after 10 seconds. Search and feed let you try it again
* 🆕 "Test sources" screen, to see which sources answer
* 🆕 The feed loads five sources at a time instead of one
* 🆕 Bulk migration prefers a source that has reached your current chapter, and shows which sources failed
* 🆕 An ID of its own, to install the app next to the original
* 🆕 The app looks for updates of this version, never of the original
* 🆕 Searching the library hides the categories without results, and closing the search stays on the one you were looking at
* 🆕 The app opens faster, above all with a large library
* 🆕 Global search asks ten sources at a time instead of five
* 🆕 Optional: a total black dark theme, navigation bar, panels and dialogs included
* 🆕 Optional: a more visible cover behind the title of a manga, from 25 to 75%
* 🔧 Migration no longer picks a source without chapters
* 🔧 Sources that don't answer no longer hold up the others
* 🔧 The feed shows the real error instead of "No results found"
* 🔧 An outdated extension shows a message instead of risking a crash
* 🔧 Changing a filter right after starting a search no longer mixes up the results
* 🔧 Two sources with the same name and language no longer hide each other in global search
* 🔧 Migration ignores capital letters when comparing titles
* 🔧 The keyboard no longer comes back after a search
* 🔧 The reader's back arrow leads to the manga when a notification opened the chapter while the app was closed
* 🔧 The theme of a restored backup applies at once

The files behind these changes are listed in [CHANGES.md](CHANGES.md).

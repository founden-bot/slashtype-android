# Slashtype for Android

Type a keyword such as `/addr` in any app and it becomes the text you saved, with the keyboard you already use.
Kotlin and Jetpack Compose, Android 8 and later. The website is https://slashtype.co/android.

- **Live on Google Workspace Marketplace (Gmail Add-on):** [Slashtype for Gmail](https://workspace.google.com/marketplace/app/slashtype_text_expander_and_canned_respo/531809974917) — 1-click canned responses in Gmail web & mobile, **compose-only permission (cannot read your mail)**, 20 free snippets with your Google account, synced to Mac, Windows & phones ([slashtype.co/gmail](https://slashtype.co/gmail?utm_source=github-mobile-readme)).

**Get it:** [Google Play](https://play.google.com/store/apps/details?id=co.slashtype.android), free for 10 snippets. It also uses the library of Slashtype for [Mac](https://slashtype.co), [Windows](https://slashtype.co/windows) and [iPhone](https://slashtype.co/iphone), all of its snippets, at no extra cost: [one text expander for Mac, Windows, iPhone and Android](https://slashtype.co/text-expander-mac-windows-iphone?utm_source=github-slashtype-android).

- **Rules** (`KeywordRule.kt`, `Placeholders.kt`): the same as Slashtype on the Mac, Windows and the iPhone.
- **Typing** (`TypeService.kt`): an accessibility service that compares the end of the field being typed in with the
  person's keywords. From Android 13 it writes the way a keyboard does; before that it sets the field's text. It keeps,
  logs and sends nothing of what is typed, skips password fields, and does nothing before the person agreed (`Setup` in `Screens.kt`).
- **Without it**: "Slashtype" in the menu of a selected word, and a Quick Settings tile (`PickActivity.kt`).
- **Words**: 29 languages. `python3 tools/strings.py` writes them from its table (seven) and `tools/words/<language>.json` (the others);
  `python3 store/listing.py` does the same for the Google Play listing, with `store/words/<Play's code>.json`. A correction to a language is welcome.
- **Build and test**: the `build` workflow runs the rules, builds the app and types with it on emulators of three Android
  versions (`TypingTest.kt`, with a keyboard that composes words the way Gboard does). Nothing is signed there.
- **Release**: raise `VERSION`, run `build`, sign the build's `app-release.aab` with the upload key (it exists only where
  releases are made) and hand it to Google Play.

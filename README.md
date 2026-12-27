# Slashtype for Android

Type a keyword such as `/addr` in any app and it becomes the text you saved, with the keyboard you already use.
Or type with a keyboard whose keys are your texts (`SnippetKeyboard.kt`, from 1.2.0): it needs no Accessibility permission.
Kotlin and Jetpack Compose, Android 8 and later. The website is https://slashtype.co/android.

- **Rules** (`KeywordRule.kt`, `Placeholders.kt`): the same as Slashtype on the Mac, Windows and the iPhone.
- **Typing** (`TypeService.kt`): an accessibility service that compares the end of the field being typed in with the
  person's keywords. From Android 13 it writes the way a keyboard does; before that it sets the field's text. It keeps,
  logs and sends nothing of what is typed, skips password fields, and does nothing before the person agreed (`Setup` in `Screens.kt`).
- **Without it**: "Slashtype" in the menu of a selected word, and a Quick Settings tile (`PickActivity.kt`).
- **Words**: 29 languages. `python3 tools/strings.py` writes them from its table (seven) and `tools/words/<language>.json` (the others);
  `python3 store/listing.py` does the same for the Google Play listing, with `store/words/<Play's code>.json`. A correction to a language is welcome.
- **Two editions**: `src/play` (Google Play, bought in the app) and `src/web` (every other store: nothing of Google's in it; its
  Unlock connects the phone to a library on slashtype.co, and a full library bought there takes the limit away). The `build`
  workflow's `edition` chooses.
- **Build and test**: the `build` workflow runs the rules, builds the app and types with it on emulators of three Android
  versions (`TypingTest.kt`, with a keyboard that composes words the way Gboard does). Nothing is signed there.
- **Release**: raise `VERSION`, run `build`, sign the build's `app-release.aab` with the upload key (it exists only where
  releases are made) and hand it to Google Play.

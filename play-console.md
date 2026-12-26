# Slashtype on Google Play: every answer the Console asks for

- **Package** `co.slashtype.android`. App, free, with one in-app product. Default language en-US.
- **Category** Productivity. **Email** hello@slashtype.co. **Website** https://slashtype.co/android. No phone number.
- **Privacy policy** https://slashtype.co/legal/privacy. **Account deletion** https://slashtype.co/legal/delete-account.
- **Countries** all. **Ads** none. **App access** everything works without an account or a sign-in (connecting a library made on a computer is optional).
- **Target age** 18 and over. Not aimed at children.
- **Content rating** category Utility, Productivity, Communication or Other. No to every question (no user interaction, no sharing of location, no purchases of physical goods; digital purchase: yes, through Google Play).
- **News app** no. **Government app** no. **Financial features** none. **Health** none. **Advertising ID** not used.

## In-app product (one-time, not a subscription)

`unlimited_snippets`, bought once, never consumed. Price US$9.99. Other countries:
`prices.json`, in US dollars by each country's price level: convert with Play's own rate and round to what looks natural there. Title and
description per language: `product` in `listing.json`. The app reads this id; it must be active before the first release is reviewed.

## Data safety

- Collects data: yes, one kind. **App activity, Other user-generated content**: a snippet the person adds, only if they
  chose to connect their Slashtype library. Purpose: app functionality. Optional. Not shared. Not processed ephemerally.
- Nothing else is collected and nothing is shared. What the Accessibility service sees never leaves the phone and is not stored.
- Encrypted in transit: yes. Deletion can be asked for: yes, https://slashtype.co/legal/delete-account.
- Accounts: the app makes none; a library's account is made on slashtype.co.

## Accessibility (AccessibilityService API)

- Is it an accessibility tool (`isAccessibilityTool`)? **No.** It does not claim to be one.
- Purpose: **App functionality**.
- What it is used for: "Slashtype is a text expander. The person saves snippets with keywords of their own. While they type
  in another app, the service compares the end of the text in that field with those keywords, on the phone. When it ends in
  one, the service replaces the keyword with the person's own saved text; when they type a slash, it shows the fitting
  snippets in a small bar above the keyboard, and a tap inserts one. Android offers no other API to replace text in
  another app's field with whatever keyboard the person uses. It is a fixed rule the person sets; nothing is decided by AI."
- Data: the text of the focused field is read in memory for that comparison only. Never stored, logged, sent or shared. Password fields are skipped.
- Disclosure: a screen of its own inside the app, before Android's settings are opened, says what is read, what it does and
  what happens to it, with "Agree and turn on" and "Not now". Until the person agrees the service does nothing, and
  "Typing in every app" in Settings takes the agreement back.
- **Video** https://founden-bot.github.io/slashtype-android/store/accessibility.mp4 (the app opens, the disclosure, Not now and what
  happens then, asked again, Agree, Android's own switch, a keyword becoming its text, the bar).

## The snippet keyboard (from 1.2.0)

A second way in, for people who rather tap than type: a keyboard (`InputMethodService`) whose keys are the person's own
snippets. It asks for no permission, has no letters, reads nothing of the field and sends nothing, so data safety and the
Accessibility answers stay as above: a keyword still has to work with whatever keyboard the person uses.

## Note for the reviewer

Open Slashtype, tap "Turn on typing", "Agree and turn on", and switch Slashtype on in Android's Accessibility settings.
Back in the app, type `/late` in the field: it becomes "Running about 10 minutes late, sorry! See you soon." The same
works in any other app. Without the permission: select a word in any app and choose Slashtype in the menu, or add the
Slashtype tile to Quick Settings. No account is needed for any of it.

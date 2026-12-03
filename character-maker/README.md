# Character Maker

A simple offline Android app that makes Janitor AI characters. One screen: type a short prompt, tap **Make**, and get the six boxes of Janitor AI's Create a Character page (Name, Personality, Scenario, First Message, Example Dialogs, Tags), each with a **Copy** button, plus **Save as file** (Character Card V3 `.json`, the SillyTavern card format). Paste a character you already have and tap **Fix my character** to check it and fix the easy mistakes.

No AI, no agents, no cloud, no servers, no APIs: the app has no INTERNET permission. Characters come from fixed templates and Janitor AI's rules (Limited/Limitless tag, up to 10 tags, personality under 2,500 tokens, `{{char}}`/`{{user}}` placeholders, `<START>` example blocks, never acting for `{{user}}`).

## Get it

Download `CharacterMaker.apk` from the **character-maker-latest** release on this repository's Releases page, on your phone, and open it.

## Code

Kotlin + Jetpack Compose + Material 3, MVVM, laid out after Now in Android:

- `CharacterRules.kt`: the templates, checks, fixes, card reading (V2, V3, old Janitor exports, labelled text) and V3 writing. Pure Kotlin, unit tested.
- `MainViewModel.kt`: one `StateFlow<UiState>`; Make, Another version, Fix my character, Start over.
- `ui/MainScreen.kt`, `ui/Theme.kt`: the one screen.

Tests: `gradle testDebugUnitTest` (rules), and Maestro flows in `.maestro/` that CI runs on an Android emulator (Make, every Copy button with a paste-back check, Save as file through the system Save screen, Fix my character). See `.github/workflows/character-maker.yml`.

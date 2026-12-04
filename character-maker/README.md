# Character Maker

A simple offline Android app that makes Janitor AI characters. One screen: type a short prompt, tap **Make**, and get the six boxes of Janitor AI's Create a Character page (Name, Personality, Scenario, First Message, Example Dialogs, Tags), each with a **Copy** button, plus **Save as file** (Character Card V3 `.json`, the SillyTavern card format). Paste a character you already have and tap **Fix my character** to check it and fix the easy mistakes.

No AI, no agents, no cloud, no servers, no APIs inside the app.

**Repos as knowledge.** Under Make there is a "Paste GitHub repo link" box with **Add**. The app clones exactly that public repo onto the phone with JGit (no login, no token), shows "Cloning..." then "Added", and lists it with its text-file count and a **Remove** button. From then on every Make and Fix reads the added repos first (first added wins): lorebook templates become world facts in Scenario when the prompt mentions them, writing repos add style rules, names, tags and phrases to avoid, and a Janitor scripts repo suggests the script template that fits. Only .md, .txt, .json, .js, .yaml and .yml files are read; .git, node_modules, binaries and files over 1 MB are skipped; nothing from a repo is ever run. The INTERNET permission is used only for these clones. Characters come from fixed templates and Janitor AI's rules (Limited/Limitless tag, up to 10 tags, personality under 2,500 tokens, `{{char}}`/`{{user}}` placeholders, `<START>` example blocks, never acting for `{{user}}`).

## Get it

Download `CharacterMaker.apk` from the **character-maker-latest** release on this repository's Releases page, on your phone, and open it.

## Code

Kotlin + Jetpack Compose + Material 3, MVVM, laid out after Now in Android:

- `CharacterRules.kt`: the templates, checks, fixes, card reading (V2, V3, old Janitor exports, labelled text) and V3 writing. Pure Kotlin, unit tested.
- `Knowledge.kt`: reads an added repo's text files and learns lore, names, rules, phrases to avoid and script templates. Pure Kotlin, unit tested.
- `RepoStore.kt`: clones with JGit into app storage, keeps the add order, removes.
- `MainViewModel.kt`: one `StateFlow<UiState>`; Make, Another version, Fix my character, Add / Remove repo, Start over.
- `ui/MainScreen.kt`, `ui/Theme.kt`: the one screen.

Tests: `gradle testDebugUnitTest` (rules), and Maestro flows in `.maestro/` that CI runs on an Android emulator (Make, every Copy button with a paste-back check, Save as file through the system Save screen, Fix my character). See `.github/workflows/character-maker.yml`.

## Where the rules come from

Ideas, not code, from: Janitor AI's help centre and the JanitorAI script community (Tydorius's templates, the FCGod centralized guide) for the field rules; SillyTavern and the SillyTavern card editor for the Character Card V3 format; hardikpandya/stop-slop and petergyang/no-ai-slop (MIT) for the worn-out phrase check; danjdewhurst/story-skills (MIT) for wants vs needs and "says / never says" voice lines; danlinyu/great-author-lens (MIT, Sanderson lens) for giving every character a limit and an arc; Now in Android, dpconde/claude-android-skill and shekhar23's Android skills for the MVVM + StateFlow + Compose layout; ovkainara/maestro-claude-qa-kit for the settle-then-test Maestro flow style.

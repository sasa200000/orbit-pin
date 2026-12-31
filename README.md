# Orbit Pin

Fast, minimalist **aa-inspired** arcade reflex game in white, orange, pink and
black. Tap to launch pins onto the spinning orbit — don't let them touch.

Built with Kotlin + Jetpack Compose. Exported from Google AI Studio
(https://ai.studio/apps/627b305e-9ccb-47a0-8517-2b2e15bb69f5).

## Build locally

Prerequisites: Android Studio (or JDK 17 + Android SDK 36).

1. Open the project in Android Studio, or from a terminal:

   ```bash
   ./gradlew :app:assembleDebug
   ```

2. A local upload keystore (`my-upload-key.jks`) is expected at the project
   root for the release build. Generate one if you don't have one:

   ```bash
   keytool -genkeypair -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
   ```

3. Set `STORE_PASSWORD` / `KEY_PASSWORD` in your environment (or a local
   `.env` for the Gemini key used by AI Studio features).

## CI

Pushes to `main` build debug + release APKs and publish a **draft** prerelease
(`v1.0.0-<run>`). Set the `KEYSTORE_B64`, `STORE_PASSWORD` and `KEY_PASSWORD`
repo secrets to sign with your own upload key; otherwise CI generates a
throwaway key.

## Game

- Phases: HOME → PLAYING → STAGE_CLEAR / GAME_OVER
- Patterns: STEADY, PULSE, REVERSE, STUTTER
- Skins: INK (classic), BLAZE (stage 3), PULSE (stage 5)

## Screenshots

| Home (White) | Gameplay |
|:---:|:---:|
| <img src="screenshots/01-home-white.png" width="250"> | <img src="screenshots/02-gameplay.png" width="250"> |

| Stage cleared | Game over (Black theme) |
|:---:|:---:|
| <img src="screenshots/03-stage-clear.png" width="250"> | <img src="screenshots/04-game-over.png" width="250"> |

### Six themes

<img src="screenshots/05-six-themes.png" width="720">

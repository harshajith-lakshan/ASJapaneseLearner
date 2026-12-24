# Kana section redesign (Sinhala)

The Hiragana/Katakana screen has been redesigned as a beginner-friendly mini game while keeping the rest of the app untouched.

## What's changed
- Sinhala-first labels and short, child-friendly instructions.
- Separate Hiragana and Katakana tabs.
- Separate **Learn** and **Play** modes.
- Large selected character with romaji and an approximate Sinhala sound guide.
- Tap-to-hear Japanese pronunciation and writing-trace activity.
- Character tiles show learned status and a simple completion bar.
- Multiple-choice mini game with feedback, points, and next-character action.
- Correct game answers use the existing learned-progress mechanism; already learned characters are not awarded repeatedly.

## Scope
Only `Screens2.kt`'s `KanaScreen` and the Sinhala pronunciation helper in `Kana.kt` were changed. Other learning sections, account features, Firebase configuration, and stored progress logic were left intact.

## Build status
The source ZIP was updated, but a Gradle build could not be run in this environment because the project has no Gradle wrapper and no system Gradle installation is available. Please run the Android build workflow or open the project in Android Studio to verify the APK build.

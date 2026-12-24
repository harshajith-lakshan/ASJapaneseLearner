# Firebase setup (project: as-japanese-learner)
1. Console > Build > Authentication > Sign-in method: enable **Email/Password** (and **Google**).
2. Console > Build > Firestore Database > Create database (production mode). Then Rules tab: paste `firestore.rules`, Publish.
3. Google Sign-In: Project settings > your Android app > add SHA-1 fingerprint, then download `google-services.json` again
   and replace `app/google-services.json`. (The current file has no OAuth client, so Google button shows a setup message.)
   Local debug SHA-1: `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android`
4. GitHub Actions: never commit google-services.json. Add repository secrets:
   - `GOOGLE_SERVICES_JSON` = output of `base64 -w0 app/google-services.json`
   - Optional, for signed release APK/AAB and a stable SHA-1 for Google Sign-In:
     `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`
     Create keystore: `keytool -genkeypair -v -keystore app.jks -alias asjl -keyalg RSA -keysize 2048 -validity 10000`
     then `base64 -w0 app.jks`. Add that keystore's SHA-1 in Firebase (step 3). Keep the .jks file safe and private.
5. Use a PRIVATE repository, and restrict the Android API key to package `com.asjapaneselearner` in Google Cloud Console.

## Leaderboard (Stage 6)
The leaderboard uses a `leaderboard/{uid}` collection (masked nickname + XP only). Re-publish `firestore.rules` after updating.

## GitHub secret for the Firebase file (most common build problem)
Settings > Secrets and variables > Actions > New repository secret.
Name: `GOOGLE_SERVICES_JSON` (exactly). Value: paste the full contents of your `google-services.json`
(the whole text starting with `{`). Base64 text also works.
If the secret is missing the workflow now builds with a placeholder file so you still get an APK, but login and cloud
sync will not work in it (a yellow warning shows in the log).
Failure "Malformed root json ... google-services.json" in the log means the secret was empty or not set.

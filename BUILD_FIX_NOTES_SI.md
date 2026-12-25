# Build fix notes (සිංහල)

## හඳුනාගත් build error එක
GitHub Actions log එකේ build එක `build.gradle.kts` පළමු පේළියේදී නතර වී තිබුණා:

`Plugin [id: 'com.google.devtools.ksp', version: '1.9.24-1.0.20'] was not found`

මෙය Kotlin/KSP plugin marker එක resolve නොවීම නිසා ඇති වූ Gradle plugin resolution ගැටලුවකි. App source code එක compile කිරීමට පෙරම build එක නතර වී තිබෙන නිසා මෙම log එකෙන් app එකේ සියලුම features නිවැරදි බව තහවුරු කළ නොහැක.

## කළ වෙනස්කම්
- `settings.gradle.kts` තුළ KSP plugin එක එහි implementation artifact එකට සෘජුව map කළා.
- Plugin repositories ලෙස Google, Maven Central සහ Gradle Plugin Portal තබා ඇත.
- GitHub Actions build එක තාවකාලික repository/network ගැටලුවකදී උපරිම වාර 3ක් retry වන ලෙස සකස් කළා.

## APK build කිරීම
Android Studio තුළ project එක open කර **Build > Build Bundle(s) / APK(s) > Build APK(s)** තෝරන්න.
නැතහොත් terminal එකෙන් `gradle assembleDebug` ධාවනය කරන්න.

Debug APK path:
`app/build/outputs/apk/debug/app-debug.apk`

## සටහන
මෙම පරිසරයේ Android SDK/Gradle dependencies සහ online repository access නොමැති නිසා APK එක මෙහි compile කර තහවුරු කළ නොහැක. GitHub Actions නැවත run කර build එක verify කරන්න.

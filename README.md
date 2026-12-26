# ZeroPay 1.3 • Kitten edition

Open ZeroPay-Cat-Preview.html in a browser for a standalone design demo with fictional spending. The sample Scan action selects a fictional recipient. Only the Android project uses the camera. The separate React dashboard is in website/react-app/ZeroPay-Dashboard.html.

## Android Studio on Windows

Open ZeroPayApp (the folder containing settings.gradle.kts). Use JDK 21 for Gradle and have JDK 17 and Android SDK 35 installed. Sync, select your test phone and click Run. To build in PowerShell use

    .\gradlew.bat :app:assembleDebug

Find the debug APK under app/build/outputs/apk/debug/. This archive is source only. Build, device installation and Play Protect acceptance have not been verified. Keep Play Protect enabled. In Google Play Store open your profile → Play Protect → Settings → Scan apps with Play Protect. If blocked, stop and review the warning. Do not disable scanning. https://support.google.com/googleplay/answer/2812853

## Walkthrough

1. Swipe the kitten cards or tap Next tip. Tap Go to app.
2. Home shows today's recorded spending, not your bank balance. Select Send or Scan.
3. Review details. Manual is the only payment mode. The dialer opens with *99#. This depends on bank and carrier support. The user presses Call, enters the details and authorizes privately in the bank interface. ZeroPay cannot read or confirm bank results.
4. In History, leave an unclear result pending. Check the bank before retrying. The rocket kitten appears only when a confirmation you entered is saved. This is not a bank receipt.
5. Use Expenses for charts and JSON export. Keep exports private. Import them manually on the React dashboard.

Original application ID, database format and prototype database key retained for compatibility. An update requires the same signing key. Preserve any needed records before changing installations. The fixed key is unsuitable for sensitive data. Use fictional data only. No banking automation, accessibility service, overlay, phone-state permission or direct calling. Older records retain their original method for compatibility.

Original artwork under artwork/. The Android app uses packaged PNGs. Source checks run with python scripts/check-permissions.py and node --test website/react-app/src/ledger.test.mjs. See LICENSE for attribution.

<div align="center">

<img src="app/src/main/res/drawable-nodpi/kitten.png" width="168" alt="The ZeroPay kitten holding a red payment card">

# ZeroPay

**Start a UPI payment without mobile data. Keep track of what you spend.**

![Stage](https://img.shields.io/badge/Stage-Hackathon%20prototype-B81634?style=flat-square)
![Android](https://img.shields.io/badge/Android-8.0%2B-202127?style=flat-square&logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose-202127?style=flat-square&logo=kotlin)
![React](https://img.shields.io/badge/React-Dashboard-202127?style=flat-square&logo=react)
[![License](https://img.shields.io/badge/License-MIT-B81634?style=flat-square)](LICENSE)

[**Try the demo**](#try-the-demo)　·　[**Payment flow**](#payment-flow)　·　[**Run locally**](#run-locally)　·　[**Roadmap**](#roadmap)

</div>

---

You buy a ₹75 lunch at the campus café. Your phone has a signal, but your payment app keeps loading. Then the banking menu closes with **“MMI complete.”** Did the payment go through?

ZeroPay gives you a place to keep that question open. On Android, it opens the phone dialer with `*99#` ready to call. If the bank result is unclear, the attempt stays pending and the ₹75 stays out of your spending total until you review it.

> [!IMPORTANT]
> **Offline means mobile data can be off.** The banking menu still needs cellular coverage, a bank-linked SIM and support from your bank and carrier. ZeroPay cannot verify settlement. The browser demo uses fictional transactions and moves no money.

## Try the demo

**No Android Studio or bank account required.** Download and extract the repository, then open either HTML file in your browser.

| Experience | Open locally | What to try |
| :--- | :--- | :--- |
| **Mobile preview** | [ZeroPay-Cat-Preview.html](ZeroPay-Cat-Preview.html) | Swipe through the kitten cards and simulate a café payment. |
| **React dashboard** | [ZeroPay-Dashboard.html](website/react-app/ZeroPay-Dashboard.html) | Select **Load demo**, compare spending periods and filter History. |

### A 30-second walkthrough

<img align="right" width="135" alt="ZeroPay kitten riding a rocket" src="app/src/main/res/drawable-nodpi/rocket.png">

1. Open the mobile preview and select **Go to app**.
2. Note the starting total of **₹425**. Tap **Send**.
3. Keep **Campus café** and **₹75**, then select **Review demo payment**.
4. Choose **Simulate a confirmed expense** and return home.
5. The total is now **₹500**. Open **History** to see the new entry.

The browser preview resets on refresh. The React dashboard has its own sample data. To view Android records there, export a JSON snapshot from **Expenses** and select **Import activity** on the dashboard.

<br clear="right">

## Payment flow

```mermaid
flowchart TD
    A["Enter a UPI ID or scan a QR"] --> B["Review recipient and amount"]
    B --> C["Open the dialer with *99#"]
    C --> D["User completes the bank menu"]
    D --> E{"What does the bank show?"}
    E -->|Unclear| F["Keep pending · check before retrying"]
    F --> E
    E -->|Failed| G["Record failure · exclude from spending"]
    E -->|Successful| H["User confirms in History"]
    H --> I["Update expense charts"]
    I --> J["Export JSON to the React dashboard"]
    classDef primary fill:#981832,color:#fff,stroke:#981832
    classDef caution fill:#fff0d7,color:#613600,stroke:#e99c42
    class A,H,I primary
    class F caution
```

| Android feature | How it works |
| :--- | :--- |
| **Manual UPI** | Type a UPI ID or scan a QR. Press Call yourself and enter the details in the native bank menu. |
| **History** | Review pending, uncertain, failed and user-confirmed payments. A saved confirmation is a personal record, not a bank receipt. |
| **Expenses** | Record income and expenses, group spending by category and compare daily, weekly and monthly charts. |
| **Privacy** | The app requests camera access for QR scanning. It does not automate calls, read banking dialogs or collect your UPI PIN. |

## Run locally

<details open>
<summary><strong>Android · Kotlin and Jetpack Compose</strong></summary>

Open the folder containing [settings.gradle.kts](settings.gradle.kts) in Android Studio. Use JDK 21 for Gradle, make the JDK 17 toolchain available and install Android SDK 35. Sync the project, select a device and press **Run**.

To build a debug APK from Windows PowerShell, run this from the project root.

```powershell
.\gradlew.bat :app:assembleDebug
```

On macOS or Linux, run `bash gradlew :app:assembleDebug`.

The build generates `app/build/outputs/apk/debug/app-debug.apk`. The generated build folder is excluded from Git. Use an emulator to explore the interface and a compatible physical phone to test the dialer. Keep Google Play Protect enabled.

</details>

<details>
<summary><strong>React · Vite dashboard</strong></summary>

Install Node.js and npm. From the repository root, run the following commands and open the local address Vite prints.

```sh
cd website/react-app
npm ci
npm run dev
```

To regenerate the standalone dashboard after editing the source, run these commands from the same folder.

```sh
npm run build
node scripts/make-standalone.mjs
```

</details>

<details>
<summary><strong>Checks and project structure</strong></summary>

Run the source permission check and dashboard ledger tests from the project root.

```sh
python scripts/check-permissions.py
node --test website/react-app/src/ledger.test.mjs
```

| Path | Contents |
| :--- | :--- |
| [app/](app/) | Android UI, QR scanner, Room database and SQLCipher storage |
| [artwork/](artwork/) | Original kitten and rocket illustrations |
| [website/react-app/](website/react-app/) | React source, dashboard and ledger tests |
| [scripts/check-permissions.py](scripts/check-permissions.py) | Source permission checks |
| [gradle/](gradle/) | Gradle wrapper configuration |

</details>

## Prototype limits

- **Banking** — Our Jio test ended with “MMI complete” before a banking menu appeared. A successful live transfer remains unverified. Check your bank records before retrying any payment.
- **Data** — Use fictional records for demos. The prototype includes a fixed database key and exports plain-text JSON. Keep personal records, credentials and signing keys out of the repository.
- **Testing** — The ledger tests and source permission check cover local logic. Android installation, device compatibility and bank responses require separate testing.

## Roadmap

- [ ] Test manual USSD across multiple banks, devices and mobile networks.
- [ ] Evaluate UPI 123PAY voice banking where the text menu is unavailable.
- [ ] Replace the prototype database key with per-device key management.
- [ ] Add Hindi and Gujarati onboarding.

---

**Credits** · ZeroPay adapts [OffPayApp](https://github.com/laksh-ya/offpayapp) by Lakshya and Harsh under the [MIT License](LICENSE). This is an independent student prototype.

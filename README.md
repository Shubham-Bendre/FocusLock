# FocusLock

**FocusLock** is an Android app focused on reducing digital distractions. This repository contains the project up to **Phase 5**, including the current UI/authentication and pairing work, parental-control functionality, usage analytics, remote uninstall requests, and Study Mode.

> **Project status:** Student-project prototype / work in progress. Build and test on a physical Android device before relying on any blocking or parental-control feature.

## Features implemented up to Phase 5

- Android app built with Java and Gradle.
- Firebase Authentication and Cloud Firestore integration.
- Parent/child-oriented dashboard and policy flow.
- App blocking using an Android `AccessibilityService`.
- Website/domain filtering using Android `VpnService` (DNS-level prototype).
- Scheduling and locally stored study-mode sessions.
- Weekly usage analytics using Android `UsageStatsManager`.
- Parent-side app-uninstall requests, with confirmation on the child's device.
- Study Mode sessions (preset durations and custom duration).
- Updated UI styling and authentication/pairing screens.

See the phase-specific notes in this repository:
- `PHASE_2_SETUP.md`
- `PHASE_3_SETUP.md`
- `PHASE_4_SETUP.md`
- `PHASE_4_ANALYTICS_UPDATE.md`
- `PHASE_5_SETUP.md`
- `DESIGN_SYSTEM.md`

## Tech stack

- **Language:** Java
- **Platform:** Android
- **Build system:** Gradle
- **Backend services:** Firebase Authentication, Cloud Firestore
- **Android APIs:** Accessibility Service, VPN Service, Usage Stats, Broadcast Receiver

## Requirements

Install the following before opening the project:

1. Android Studio (a recent stable version).
2. Android SDK Platform 35 and the Android SDK Build-Tools offered by Android Studio.
3. JDK compatible with the Android Gradle Plugin configured in this repository. Check the Gradle sync output if Android Studio asks to select or install a JDK.
4. A physical Android phone is recommended for testing Accessibility, VPN, Usage Access, and app-uninstall flows.
5. A Firebase project with **Authentication** and **Cloud Firestore** enabled.

The Gradle plugin and wrapper versions are defined in:
- `build.gradle`
- `gradle/wrapper/gradle-wrapper.properties`

Use those files as the source of truth if version requirements change.

## Setup and run

### 1. Clone the repository

```bash
git clone https://github.com/YOUR-USERNAME/FocusLock.git
cd FocusLock
```

Or download the repository as a ZIP and extract it.

### 2. Configure Firebase

This project applies the Google Services Gradle plugin and uses Firebase Authentication, Firestore, and Messaging.

1. Open the [Firebase Console](https://console.firebase.google.com/).
2. Create or select a Firebase project.
3. Add an Android app using this exact application ID:

   `com.focuslock.app`

4. Download the generated `google-services.json`.
5. Put the file here:

   `app/google-services.json`

6. In Firebase Authentication, enable the sign-in provider(s) used by your app.
7. Create/enable Cloud Firestore.
8. Open the Firestore Rules page, copy the contents of this repository's `firestore.rules`, and publish the rules.

**Important:** `google-services.json` is intentionally not included in this repository. Do not commit Firebase configuration or private credentials. Each developer should obtain the configuration for their own Firebase project. Review Firebase security rules before using real user data.

### 3. Open in Android Studio

1. Launch Android Studio.
2. Select **Open**.
3. Choose the `FocusLock` repository folder (the folder containing `settings.gradle`).
4. Allow Android Studio to sync Gradle and install any missing SDK components.
5. If prompted, select an appropriate JDK for the configured Android Gradle Plugin.
6. Connect an Android phone with USB debugging enabled, or start an emulator.
7. Select the `app` run configuration and click **Run**.

If Gradle sync fails, check the Gradle and Android Gradle Plugin versions in the two files listed under Requirements. Do not randomly change one version without checking compatibility.

## Device permissions and first-time setup

Some features require the user to grant special Android permissions manually:

1. **Accessibility:** In Android Settings, open Accessibility / Installed apps (the exact menu name varies by device), select FocusLock, and enable its accessibility service.
2. **VPN:** In FocusLock, enable website blocking and approve Android's VPN connection prompt.
3. **Usage Access:** In Android Settings, open Special app access → Usage access (menu names vary), select FocusLock, and grant access.
4. **Notifications / background operation:** Allow notifications if prompted. Battery optimization and background restrictions vary by manufacturer and may affect testing.

Grant only the permissions needed for the features you are testing.

## Testing Phase 5

Refer to `PHASE_5_SETUP.md` for the detailed test scenarios. At a high level:

- Install the same app build on parent and child test devices where the flow requires both.
- Complete the parent/child account and pairing flow.
- Open the child app while online so its app catalogue can be made available.
- From the parent side, submit an uninstall request for a non-system test app.
- On the child device, open/resume FocusLock and review Android's uninstall confirmation.
- Test Study Mode with a short custom session and verify that completion is reflected in the parent's usage analytics.

Use test accounts and non-essential test apps. Android requires confirmation for ordinary app uninstall operations; this app does not silently remove other apps.

## Repository structure

```text
FocusLock/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── res/
│       └── java/com/focuslock/app/
│           ├── auth/
│           ├── accessibility/
│           ├── block/
│           ├── core/
│           ├── parental/
│           ├── receiver/
│           └── vpn/
├── gradle/wrapper/
├── firestore.rules
├── build.gradle
├── settings.gradle
├── gradle.properties
└── phase and design documentation
```

## Important limitations

- Accessibility-based app blocking is best-effort. A device user can disable the service, and behaviour can differ across Android versions and manufacturers.
- The website filter is a DNS-level prototype. DNS-over-HTTPS, proxies, cached DNS, hard-coded IP addresses, alternate VPNs, and unsupported DNS traffic may bypass it.
- The current VPN implementation does not inspect HTTPS content and does not provide comprehensive IPv6/TCP DNS handling.
- Usage statistics depend on Android's Usage Access permission and may be delayed or differ from other usage measurements.
- Remote uninstall is a **request** workflow. The child device must come online and open/resume FocusLock; Android displays its own uninstall confirmation. It is not silent remote removal.
- Study Mode uses a curated package list and is not an automatic classifier of every installed app.
- Force-stopping the app or OS background restrictions may delay session completion reporting.
- This project is not tamper-proof device management and should not be marketed as such.

## Security and privacy before publishing

- Keep `google-services.json`, signing keys, passwords, tokens, and private service-account files out of Git.
- Never commit `local.properties`, keystores, generated build outputs, or personal test data.
- Review `firestore.rules` for your intended authentication and parent/child authorization model before deploying.
- Use test accounts and avoid uploading real personal information or production database data.

## Contributing

This is currently an academic/student project. For changes, create a branch, make a focused commit, and open a pull request with a short explanation and testing notes.

## License

No license has been added yet. Unless a license is added, the repository is not automatically open for reuse. Add a license file if you want to grant others explicit permissions.

# FocusLock – Phase 4 Analytics & Dynamic App Catalogue Update

## What's added
- Child device discovers installed **launchable apps** through Android's launcher intent query.
- Child dashboard shows weekly total screen time, per-app weekly foreground time, and a seven-day usage chart.
- Child device uploads the discovered app catalogue to `childApps/{childUid}` and usage report to `childUsage/{childUid}`.
- Parent can open **View child usage analytics** to see the latest uploaded report.
- Parent's weekly policy editor now builds its list from the child's discovered app catalogue instead of seven hardcoded apps.
- Existing parental policy cache and AccessibilityService enforcement remain in place.

## Install
1. Extract this ZIP into a new folder; keep your previous Phase 4 folder as backup.
2. Open `FocusLock_Hybrid` in Android Studio.
3. Put your existing `google-services.json` into `app/`.
4. Replace Firestore Rules with the complete `firestore.rules` included here and Publish.
5. Sync Gradle, build and install the same updated version on Parent and Child devices.
6. On the Child device, enable Usage Access and FocusLock Accessibility Service.
7. Open Child FocusLock and refresh/resume it once. This uploads the installed-app catalogue and latest usage report.
8. On Parent device, open Manage weekly app limits. It should now show the child's discovered apps. Save a policy and then sync it on Child device.

## Firestore collections
- `childApps/{childUid}`: child-owned app catalogue, readable by linked parent.
- `childUsage/{childUid}`: child-owned usage report, readable by linked parent.
- `childPolicies/{childUid}`: parent-owned restrictions for that child.

## Android limitations
- Discovery is for apps that expose a launcher activity and are visible through the declared `<queries>` launcher intent. It is not a complete inventory of every installed package, hidden package, or system component.
- `QUERY_ALL_PACKAGES` is deliberately not requested. Google Play restricts broad package visibility; this build uses launcher-app discovery instead.
- UsageStatsManager needs the user to grant Usage Access. Its values are Android foreground-usage estimates, not guaranteed to match Digital Wellbeing exactly.
- The child device uploads its report when the dashboard refreshes/opens; this is not continuous live streaming.
- Weekly usage currently follows the device locale's first day of week. Parent and child should use compatible week-start settings.
- Accessibility-based blocking is best-effort. It is not tamper-proof and can be disabled in Android settings.
- System/essential apps may appear in the catalogue; use caution before blocking them. Do not block Settings, the launcher, phone/emergency, or core system packages.

## Verification status
This archive has not been built with Android Studio or tested on physical devices in this environment. Please run Gradle Sync/Build and test with two linked devices before relying on policy enforcement.

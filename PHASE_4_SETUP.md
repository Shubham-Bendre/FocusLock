# FocusLock Phase 4 – Weekly usage and parental app limits

## Included
- Parent dashboard: configure weekly hour allowances or completely block seven supported apps.
- Firestore policy document: `childPolicies/{childUid}`.
- Child dashboard: fetches and caches the latest policy and shows weekly foreground usage using Android UsageStatsManager.
- Accessibility service: applies cached complete-block and exhausted-weekly-limit restrictions when an app launch is observed.
- Personal V1 schedule restriction remains in place.

## Install
1. Open this project as a separate Android Studio project; keep Phase 3 unchanged.
2. Put your Firebase project's `google-services.json` in `app/`.
3. In Firebase Console → Firestore → Rules, replace the entire ruleset with this project's `firestore.rules`, then Publish.
4. Sync Gradle and run.
5. Log in on the parent account, ensure a child is linked, open **Manage weekly app limits**, set hours (0 means no time limit) and/or select complete block, then save.
6. On the child's device, open FocusLock while online so it downloads the policy. Enable Usage Access from the button on the Child dashboard and enable FocusLock's Accessibility service in Android Settings → Accessibility → Installed apps/services.
7. Reopen FocusLock on the child device. Test with a low limit (e.g. 1 minute) or a fully blocked app.

## Supported package IDs
YouTube `com.google.android.youtube`; Instagram `com.instagram.android`; Facebook `com.facebook.katana`; Snapchat `com.snapchat.android`; TikTok `com.zhiliaoapp.musically`; X `com.twitter.android`; Reddit `com.reddit.frontpage`.

## Important limitations
- UsageStatsManager reports Android-recorded foreground time and may be delayed/approximate; it is not guaranteed to exactly match Digital Wellbeing.
- The weekly calculation uses the device's locale first day of week and local calendar. Devices with different locale/time-zone settings can disagree around week boundaries.
- Policy sync happens when the Child dashboard is opened while online; last cached policy is used offline. It is not a continuously running background sync.
- Accessibility enforcement is best-effort. It may be stopped/disabled, can miss transitions, and is not tamper-proof. Android does not let an ordinary app silently grant Usage Access or Accessibility permission.
- A zero weekly allowance means no time-based limit; use the separate Block checkbox to block the app entirely.
- This MVP does not support arbitrary newly installed apps, remote app installation control, or server-side authoritative usage accounting.

## Phase 4 UI and enforcement update
- Parent weekly controls now use a dark, high-contrast app-by-app editor with separate hours/minutes fields, complete-block switches, and saved-policy prefill.
- Child dashboard now has direct actions for Usage Access, Accessibility settings, and manual policy sync, plus a higher-contrast weekly usage panel.
- The blocked screen now checks the actual parental policy for the blocked package. Previously it only checked the Personal focus schedule, which could cause a parental block screen to close immediately when no Personal schedule was active.

## Blocking test checklist
1. On the Child device, open Android Settings → Apps → Special app access → Usage access (wording varies by Android version) and allow FocusLock.
2. Open Settings → Accessibility → Installed apps/services → FocusLock and enable the service.
3. Reopen FocusLock while online and tap **Sync parent policy now**.
4. On the Parent device, enable **Block this app completely** for one installed supported app and save.
5. On the Child device, sync again, then open that app. FocusLock should show the restriction screen.
6. Test a time limit separately by setting a very low weekly allowance. Usage Access must be enabled for time-based limits to work.
7. To release a block, update the policy on the Parent device, save, and sync on the Child device.

Note: Android Accessibility-based blocking is best-effort, not tamper-proof. The child can disable the service, and Android/OEM behaviour can affect detection. Usage time can be delayed or approximate.

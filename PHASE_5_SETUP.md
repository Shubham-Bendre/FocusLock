# FocusLock Phase 5 — Remote Uninstall Requests + Study Mode

This update is based on the Phase 4 Analytics & Dynamic Apps project.

## Features

### Parent: request app uninstall
1. Parent opens **Request app uninstall**.
2. FocusLock loads the child's last uploaded launchable-app catalogue.
3. Parent selects an app and sends a request.
4. The child's FocusLock app checks the request when it is opened/resumed.
5. Android's system uninstall confirmation is shown on the child's device.
6. When the child returns to FocusLock, the app checks whether the package is still installed and reports `completed` or `not_uninstalled` in Firestore.

**Important:** This is a request-based flow, not silent remote removal. The child device must be online and FocusLock must be opened/resumed to receive the request. Android requires the device user to confirm uninstall on ordinary personal devices. Some protected/system packages cannot be removed. A normal app cannot silently uninstall another app.

### Child: Study Mode
- Child can start 25-minute, 50-minute, 1-hour, 2-hour or custom (1–240 minute) sessions.
- During the session, FocusLock's AccessibilityService blocks the curated social/distraction package list.
- The end time is stored locally using wall-clock time, so the timer survives normal process restarts.
- When the session completes, its duration is added to the current week's Firestore `studyReports/{childUid}` report.
- Child can end a session early; only completed sessions are counted in the weekly report.

Current curated Study Mode package list: Instagram, Facebook, Messenger, Snapchat, TikTok, X, Reddit, YouTube, Pinterest, LinkedIn, Discord and WhatsApp. This is intentionally conservative; it does not automatically classify every newly installed app as social media.

## Install
1. Keep your previous Phase 4 project as a backup.
2. Extract this ZIP and open `FocusLock_Hybrid` in Android Studio.
3. Put your existing `google-services.json` in the `app/` folder.
4. In Firebase Console → Firestore Database → Rules, replace the complete rules with this project's `firestore.rules`, then Publish.
5. Sync Gradle and build. Install the same updated app on Parent and Child phones.
6. On the Child phone, enable Usage Access and FocusLock under Accessibility settings.

## Firestore collections added
- `childAppUninstallRequests/{childUid}` — one current request/status per linked child.
- `studyReports/{childUid}` — current ISO week key and completed study duration in milliseconds.

## Test remote uninstall
1. Open FocusLock on Child phone so its app catalogue is uploaded.
2. On Parent phone choose **Request app uninstall**, select a non-system test app.
3. Open/resume FocusLock on Child phone while online.
4. Review Android's system uninstall confirmation and confirm it.
5. Return to FocusLock. The request should be marked `completed`; if the app remains installed it is marked `not_uninstalled`.

## Test Study Mode
1. On Child phone enable Accessibility for FocusLock.
2. Start a 1-minute custom Study Mode session.
3. Try opening Instagram/YouTube (or another app in the curated list). FocusLock should show its blocked screen.
4. Wait for the timer to expire. The restriction should stop on the next app-window event, and the completed duration should sync to `studyReports`.
5. On Parent phone open **View child usage analytics** and check the Study Mode section.

## Limitations
- This is best-effort accessibility-based blocking, not tamper-proof device management. The user can disable Accessibility or uninstall FocusLock.
- Accessibility events are not a guaranteed real-time enforcement mechanism on every Android/OEM version.
- Uninstall requests are not delivered as push notifications in this MVP. The child app checks Firestore on open/resume; add FCM later for prompt delivery.
- Study Mode uses a curated package list, not automatic semantic app categorization.
- Study report writes when the child app's timer loop observes completion; force-stopping FocusLock at the exact expiry can delay the report until the app is opened again.
- Build and physical-device verification are still required. This package has not been built on a real Android SDK/device in this environment.

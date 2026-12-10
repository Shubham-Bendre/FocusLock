# FocusLock Phase 3 — Parent–Child Pairing

## Included
- Parent generates an 8-character one-time pairing code.
- Code expires after 15 minutes.
- Child enters the code to link their account.
- Parent dashboard loads the linked child's profile.
- Child dashboard loads the linked parent's profile.
- Parent can unlink the child.
- Firestore rules restrict code creation/claiming and link access.

## Setup
1. Open this project in Android Studio.
2. Keep your existing `app/google-services.json` from the same Firebase project.
3. In Firebase Console → Firestore Database → Rules, replace the current rules with the complete contents of `firestore.rules` in this folder and click Publish. These rules replace the Phase 2 rules; do not append them.
4. Sync Gradle and run the app on two devices (or two app installations).

## Test
1. Sign in as Parent on device A. Tap Generate pairing code.
2. Sign in as Child on device B. Enter the code and tap Link to parent.
3. Refresh the Parent dashboard; the child's profile should appear.
4. Refresh the Child dashboard; the parent's profile should appear.
5. Try using the same code again; it should be rejected.
6. Try an expired code; it should be rejected.
7. Tap Unlink child on the Parent dashboard.

## Important limitations
- This is an MVP pairing flow. Codes are single-use and expire after 15 minutes, but the app is not a managed-device/anti-tamper solution.
- Parent-child pairing is not equivalent to device ownership or verified parental consent.
- This phase only links accounts; it does not yet remotely enforce app limits, block installations, or control Android permissions.
- Test the Firestore rules in the Firebase Emulator or with test accounts before production deployment.

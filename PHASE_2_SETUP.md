# FocusLock — Phase 2 Authentication

## What this phase adds
- Firebase Email/Password registration and login.
- Three account roles: `PERSONAL`, `PARENT`, and `CHILD`.
- User profile documents in Cloud Firestore at `users/{uid}`.
- Automatic session persistence through Firebase Authentication.
- Role-based routing to the existing Personal dashboard or the Parent/Child starter dashboards.
- Logout buttons on all three dashboards.

## Important: keep your Firebase configuration
Copy your existing `google-services.json` into:

`app/google-services.json`

Do not replace it with another project's configuration.

## Firebase Console checklist
1. Open Firebase Console → Authentication → Sign-in method.
2. Confirm Email/Password is enabled.
3. Open Firestore Database → Rules.
4. Copy the contents of `firestore.rules` in this project and publish the rules.

The rules in this phase allow each signed-in user to create and read their own profile. They deliberately do not yet permit parent-to-child profile access; that will be added with secure pairing in the next phase.

## Android Studio steps
1. Open the `FocusLock_Hybrid` folder in Android Studio.
2. Confirm `app/google-services.json` exists.
3. Set Gradle JDK to JDK 17 in Android Studio settings.
4. Sync Gradle.
5. Run the app. The launcher screen should now be the FocusLock sign-in screen.

## Test checklist
1. Create a Personal account. It should open the existing V1 focus dashboard.
2. Use Log out. It should return to the sign-in screen.
3. Create a Parent account using a different email. It should open Parent Dashboard.
4. Log out and create a Child account using another email. It should open Child Dashboard.
5. Close and reopen the app while signed in. Firebase should retain the session and route to the correct dashboard.
6. In Firebase Console → Firestore → `users`, verify a document exists for each account UID with `displayName`, `email`, `role`, `createdAt`, and `schemaVersion`.

## Current scope / limitations
Parent and Child dashboards are starter screens only. Device pairing, child usage sync, weekly app allowances, app blocking policies, install approval requests, and parent-to-child Firestore permissions are not implemented in this phase. Do not treat the current Parent/Child screens as active parental controls.

The app uses Firebase Authentication's normal persisted session. Signing out clears the local Firebase session.

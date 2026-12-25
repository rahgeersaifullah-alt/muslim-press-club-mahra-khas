# Firebase sign-in handover

The Android project now has a separate `FirebaseAuthRepository` module for Google/Firebase Authentication and Firestore member profiles. It does not use phone OTP or SMS.

## What is prepared
- Google credential sign-in entry point (`signInWithGoogleCredential`).
- Firebase auth-state listener and sign-out.
- First-time account profile creation in Firestore collection `clubAccounts`.
- New accounts receive the least-privilege role `MEMBER` and an empty permissions list.
- Existing account roles are read without being overwritten.

## What the club owner must configure before enabling sign-in
1. In Firebase Console, enable **Authentication → Sign-in method → Google**.
2. Confirm the Android app package is `pk.maahra.muslimpressclub`.
3. Add the release/debug SHA fingerprints required by the final signing setup and download the updated `google-services.json`.
4. Add the Google Credential Manager sign-in UI and supply its resulting Firebase `AuthCredential` to `signInWithGoogleCredential`.
5. Deploy Firestore Security Rules before using real member data.

## Security boundary
The Android app must never promote a user to SUPER_ADMIN or ADMIN by writing its own role. Role/permission changes must be performed by trusted server/Admin SDK code and enforced by Firestore Security Rules. The current local admin-permission register is not a substitute for server-side authorization.

The existing local records/screens are intentionally unchanged. This commit adds the authentication repository only; it does not yet display a login screen or claim that Google sign-in is active.

# Muslim Press Club Maahra Khas

Official digital management application for Muslim Press Club Maahra Khas.

## Project direction
An Android-first, modular application for the club's administration, journalism, membership, notices, meetings, finance, receipts, advertising, activities, and reports.

## Principles
- Urdu-first interface with clear navigation.
- Separate feature modules/packages so changes remain isolated.
- No misleading or decorative-only actions: every visible action must navigate, validate, save, or clearly state that a feature is not yet available.
- Financial records and official documents must be auditable; permissions and backups will be added before production use.
- Do not publish real member or financial data in the public repository.

## Current milestone
Milestone 1: Android project foundation and interactive dashboard/navigation shell.

## Build
Open the project in Android Studio, or run:
`./gradlew assembleDebug`

The GitHub Actions workflow builds the debug APK on pushes and pull requests.

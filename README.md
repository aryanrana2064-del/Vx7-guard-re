# VX7 CALL GUARD PRO

Android (Kotlin, Jetpack Compose, Room, Hilt) default-dialer app that records call states exposed by
Android Telecom and classifies conference evidence. Offline: no INTERNET permission.

**Build status:** the pure Kotlin logic (classifier, session tracker, backup encryption, utilities)
has been unit tested. The full Android build has **not** been run yet and no device testing has been done.

## Get the APK
1. Create an empty GitHub repository and push this folder to it.
2. Open **Actions → Android build**. Download the `VX7-CALL-GUARD-DEBUG` artifact.
3. If a step fails, the log and the `reports` artifact show why.

Local build (Android SDK 35, JDK 17): `./gradlew testDebugUnitTest assembleDebug`

## Release signing (optional)
Add repository secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
`ANDROID_KEY_PASSWORD`. Create a key with:

    keytool -genkeypair -v -keystore vx7.keystore -alias vx7 -keyalg RSA -keysize 4096 -validity 10000
    base64 -w0 vx7.keystore

Keep the keystore safe and never commit it.

## Classification
| Result | Evidence required |
|---|---|
| CONFIRMED | `PROPERTY_CONFERENCE`, or a call with two or more children |
| POSSIBLE | `PROPERTY_GENERIC_CONFERENCE`, or a single child without the conference property |
| NORMAL | A connected call with no conference evidence (several separate calls stay NORMAL) |
| UNKNOWN | No connected call to evaluate |

## Not provided, by design
- Detection of remote-side conferences when Android or the carrier exposes nothing.
- Participant operator, number series, telecom circle: no reliable authorised offline source is included.
  Only the country calling code of `+` numbers is shown.
- Location: always `LOCATION UNAVAILABLE`.
- Call recording, microphone, hidden APIs, Accessibility Service.

## Layout
`app/src/main/java/com/vx7/callguard/`: `core/` (common, database, telecom, notifications, security,
permissions), `data/` (local, repository), `domain/` (model, repository, usecase), `feature/`, `navigation/`, `di/`.

Room schema is version 1, so there is no migration yet. Add migrations to `CallGuardDatabase.MIGRATIONS`
from version 2 and commit the exported JSON in `app/schemas/`.

Dialer limitations in 1.0: no video calls, no quick-reply SMS on decline, no call-log screen of its own
(the history shows monitored sessions), no dedicated voicemail button.

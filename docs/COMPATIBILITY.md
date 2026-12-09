# Compatibility report

Minimum Android 10 (API 29), target API 35.

| Capability | API level | Verified on a real device |
|---|---|---|
| Call states via InCallService (needs dialer role) | 29+ | Not yet |
| Conference property / child calls | 29+, carrier dependent | Not yet |
| Number verification status | 30+ | Not yet |
| SIM slot per call | 30+ (label only on 29) | Not yet |
| Remote-side conference | Usually not exposed | Not detectable in general |

## Real-device test sheet
Record phone model, Android version and carrier for every run.

| Test | Result | Notes |
|---|---|---|
| Single SIM | | |
| Dual SIM, including SIM chooser | | |
| Incoming call, locked and unlocked | | |
| Outgoing call | | |
| Call waiting | | |
| Hold and resume | | |
| Merge, split (expect CONFIRMED on merge) | | |
| Remote party adds someone | | |
| Carrier without conference support | | |
| Permissions denied | | |
| Dialer role removed | | |
| Notifications: sound, vibration, silent | | |
| Bluetooth and speaker audio | | |
| Biometric lock, backup, restore | | |
| After device restart | | |
| With battery optimisation on | | |
| Database upgrade (from version 2 onward) | Not applicable yet | |

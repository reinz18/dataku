# DATAKU 1.0.4 — Release Readiness

- Prevent empty VPN allowlists from capturing all applications.
- Pin CI checkout to the triggering commit; require successful release APK and AAB builds.
- Publish unit test reports.
- Document local data processing and signing limitations.
- Retain database schema v3 and existing UI.

# DATAKU 1.0.3 — Background & Battery

- Coalesce manual sampling and serialize quota evaluation.
- Refresh persistent meter every 60 seconds; retain five-minute sampling.
- Surface sampling failures and retry background work.
- Clarify THROTTLE as warning, not bandwidth shaping.
- Preserve existing thresholds when saving plans.

# DATAKU 1.0.2 — VPN Stability Update

- Preserve manual blocks and reconcile automatic blocks in Protect mode.
- Atomically claim threshold notifications.
- Persist VPN revocation state before stopping service.
- Avoid boot startup solely because installed apps exist.
- Run VPN as foreground service.
- Add VPN policy regression tests.

# DATAKU 1.0.1 — Quota Accuracy Update

- P01: Persist monthly reset day; calculate boundaries using calendar months, including short months and leap years. Existing plans infer the day from their stored next boundary; previously lost anchors cannot be recovered automatically. Re-save the intended day in Settings if needed.
- P02: Daily chart groups bucket starts by device-local calendar date and refreshes its date window every 30 seconds while subscribed.
- P03: New manual adjustments sample first and store the period usage baseline, so later increases in the same bucket count toward consumption. Legacy adjustments retain their original calculation. Android statistics may arrive late or be revised, so this is not a real-time carrier reconciliation.
- P04: Compare complete normalized usage rows (including RX/TX, UID and network), ignoring generated IDs and sampling timestamps. Re-read a 48-hour overlap to capture recent revisions.
- P05: Initial lookback increased from 30 to 35 days; retention remains 60 days. OS availability and bucket granularity still limit accuracy.
- Room schema 3: additive nullable columns resetDay and usedBaseline; migrations 1→2→3 registered, no destructive migration added.
- Version name 1.0.1, version code 2. Existing UI layouts, assets, VPN and service implementations retained; settings reset-day display now reads the saved anchor.

## Verification
Five pure Kotlin test methods passed using kotlinc and a local runner with lightweight Room/JUnit stubs. Full Android compilation, Room migration validation, Gradle JUnit execution and device tests were not performed (SDK/Gradle unavailable). Tests included in app/src/test.

## Build
Open in Android Studio with JDK 17, SDK 35 and Gradle compatible with AGP 8.6.1 (Gradle 8.7). Original archive lacks Gradle Wrapper. Run `gradle :app:testDebugUnitTest :app:assembleDebug` or use Android Studio. Back up existing app data before testing migration. VPN/background and release signing audit items remain for later releases.

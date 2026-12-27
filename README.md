# GigPay: Driver Profit & Miles (`com.frostcoregames.gigpay`)

Offline-first Android profit cockpit for gig & delivery drivers worldwide (Uber, Uber Eats, Bolt, Glovo, DoorDash, Wolt, Just Eat, Deliveroo, Lyft, Amazon Flex, iFood, 99, Rappi).

## Highlights
- **Worth It? Instant Offer Judge** (ACCEPT / BORDERLINE / DECLINE)
- **True Net Profit Engine** (fuel, wear, daily fixed overhead, platform fees)
- **Multi-App Net €/hr Leaderboard** & **7×6 Best Hours Heatmap**
- **Zero-GPS Odometer Mileage** (0% background GPS battery drain)
- **Global Tax Reserve** (EU, UK, US, Brazil, Mexico, Canada, Australia, etc.)
- **All 6 AdMob Formats + UMP GDPR Consent** (real GigPay AdMob IDs in release builds, Google test IDs in debug; centralized in `AdConfig.kt` and `app/build.gradle.kts`)
- **8 Languages** including full Arabic RTL

## Build & Test
```bash
export JAVA_HOME=/home/box/jdk17 ANDROID_HOME=/home/box/android-sdk
./gradlew testDebugUnitTest assembleRelease bundleRelease
```

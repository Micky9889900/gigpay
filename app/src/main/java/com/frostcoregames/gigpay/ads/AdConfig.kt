package com.frostcoregames.gigpay.ads

/**
 * Single centralized configuration point for all 6 AdMob ad formats:
 * Banner, Interstitial, Rewarded, Rewarded Interstitial, Native, and App Open.
 *
 * Release builds use GigPay's real AdMob unit IDs (pub-4164264064124693);
 * debug builds use Google's official TEST Ad Unit IDs.
 */
object AdConfig {
    // Test ads only in debug builds; release uses the real GigPay units.
    val USE_TEST_ADS: Boolean = com.frostcoregames.gigpay.BuildConfig.DEBUG

    // Official Google AdMob TEST Ad Unit IDs (all 6 formats)
    private const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/9214589741"
    private const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    private const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
    private const val TEST_REWARDED_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/5354046379"
    private const val TEST_APP_OPEN_ID = "ca-app-pub-3940256099942544/9257395921"
    private const val TEST_NATIVE_ID = "ca-app-pub-3940256099942544/2247696110"

    // Real GigPay AdMob unit IDs
    private const val PROD_BANNER_ID = "ca-app-pub-4164264064124693/8851919935"
    private const val PROD_INTERSTITIAL_ID = "ca-app-pub-4164264064124693/5842613214"
    private const val PROD_REWARDED_ID = "ca-app-pub-4164264064124693/1718012861"
    private const val PROD_REWARDED_INTERSTITIAL_ID = "ca-app-pub-4164264064124693/9979646260"
    private const val PROD_APP_OPEN_ID = "ca-app-pub-4164264064124693/6204052783"
    private const val PROD_NATIVE_ID = "ca-app-pub-4164264064124693/7708706145"

    val bannerId: String get() = if (USE_TEST_ADS) TEST_BANNER_ID else PROD_BANNER_ID
    val interstitialId: String get() = if (USE_TEST_ADS) TEST_INTERSTITIAL_ID else PROD_INTERSTITIAL_ID
    val rewardedId: String get() = if (USE_TEST_ADS) TEST_REWARDED_ID else PROD_REWARDED_ID
    val rewardedInterstitialId: String get() = if (USE_TEST_ADS) TEST_REWARDED_INTERSTITIAL_ID else PROD_REWARDED_INTERSTITIAL_ID
    val appOpenId: String get() = if (USE_TEST_ADS) TEST_APP_OPEN_ID else PROD_APP_OPEN_ID
    val nativeId: String get() = if (USE_TEST_ADS) TEST_NATIVE_ID else PROD_NATIVE_ID

    // Policy-friendly frequency caps
    const val INTERSTITIAL_COOLDOWN_MS: Long = 75 * 1000L                 // 75 seconds
    const val REWARDED_INTERSTITIAL_COOLDOWN_MS: Long = 5 * 60 * 1000L    // 5 minutes
    const val APP_OPEN_COOLDOWN_MS: Long = 2 * 60 * 1000L                 // 2 minutes
    const val FULLSCREEN_GAP_MS: Long = 30 * 1000L
    const val PDF_REWARD_UNLOCK_MS: Long = 24 * 60 * 60 * 1000L           // 24 hours
}

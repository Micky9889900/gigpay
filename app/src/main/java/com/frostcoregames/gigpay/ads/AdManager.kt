package com.frostcoregames.gigpay.ads

import android.app.Activity
import android.content.Context
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.frostcoregames.gigpay.ui.theme.LocalGigColors
import com.google.android.gms.ads.*
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object AdManager {
    private const val PREFS = "gigpay_ad_prefs"
    private const val KEY_HAS_LAUNCHED = "has_launched_before"

    private val _adsInitialized = MutableStateFlow(false)
    val adsInitialized: StateFlow<Boolean> = _adsInitialized

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var appOpenAd: AppOpenAd? = null

    private var isLoadingInterstitial = false
    private var isLoadingRewarded = false
    private var isLoadingRewardedInterstitial = false
    private var isLoadingAppOpen = false

    private var isFirstLaunchSession = true
    private var lastInterstitialShownMs = 0L
    private var lastRewardedInterstitialShownMs = 0L
    private var lastAppOpenShownMs = 0L
    private var isShowingFullScreenAd = false

    fun initialize(context: Context) {
        if (_adsInitialized.value) return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        isFirstLaunchSession = !prefs.getBoolean(KEY_HAS_LAUNCHED, false)
        prefs.edit().putBoolean(KEY_HAS_LAUNCHED, true).apply()

        MobileAds.initialize(context) {
            _adsInitialized.value = true
            val appCtx = context.applicationContext
            preloadInterstitial(appCtx)
            preloadRewarded(appCtx)
            preloadRewardedInterstitial(appCtx)
            preloadAppOpen(appCtx)
        }
    }

    fun preloadInterstitial(context: Context) {
        if (!_adsInitialized.value || isLoadingInterstitial || interstitialAd != null) return
        isLoadingInterstitial = true
        InterstitialAd.load(
            context,
            AdConfig.interstitialId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    isLoadingInterstitial = false
                    interstitialAd = ad
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoadingInterstitial = false
                    interstitialAd = null
                }
            }
        )
    }

    fun showInterstitialIfReady(activity: Activity, onDone: () -> Unit = {}) {
        val now = System.currentTimeMillis()
        val ad = interstitialAd
        if (ad == null || isShowingFullScreenAd || now - lastInterstitialShownMs < AdConfig.INTERSTITIAL_COOLDOWN_MS) {
            preloadInterstitial(activity.applicationContext)
            onDone()
            return
        }
        isShowingFullScreenAd = true
        interstitialAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                lastInterstitialShownMs = System.currentTimeMillis()
                preloadInterstitial(activity.applicationContext)
                onDone()
            }
            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                preloadInterstitial(activity.applicationContext)
                onDone()
            }
        }
        ad.show(activity)
    }

    fun preloadRewarded(context: Context) {
        if (!_adsInitialized.value || isLoadingRewarded || rewardedAd != null) return
        isLoadingRewarded = true
        RewardedAd.load(
            context,
            AdConfig.rewardedId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    isLoadingRewarded = false
                    rewardedAd = ad
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoadingRewarded = false
                    rewardedAd = null
                }
            }
        )
    }

    fun showRewarded(activity: Activity, onRewarded: () -> Unit, onUnavailable: () -> Unit = {}) {
        val ad = rewardedAd
        if (ad == null || isShowingFullScreenAd) {
            preloadRewarded(activity.applicationContext)
            onUnavailable()
            return
        }
        isShowingFullScreenAd = true
        rewardedAd = null
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                preloadRewarded(activity.applicationContext)
                if (earned) onRewarded()
            }
            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                preloadRewarded(activity.applicationContext)
                onUnavailable()
            }
        }
        ad.show(activity) { earned = true }
    }

    fun preloadRewardedInterstitial(context: Context) {
        if (!_adsInitialized.value || isLoadingRewardedInterstitial || rewardedInterstitialAd != null) return
        isLoadingRewardedInterstitial = true
        RewardedInterstitialAd.load(
            context,
            AdConfig.rewardedInterstitialId,
            AdRequest.Builder().build(),
            object : RewardedInterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedInterstitialAd) {
                    isLoadingRewardedInterstitial = false
                    rewardedInterstitialAd = ad
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoadingRewardedInterstitial = false
                    rewardedInterstitialAd = null
                }
            }
        )
    }

    fun showRewardedInterstitialIfReady(activity: Activity, onRewarded: () -> Unit = {}) {
        val now = System.currentTimeMillis()
        val ad = rewardedInterstitialAd
        if (ad == null || isShowingFullScreenAd || now - lastRewardedInterstitialShownMs < AdConfig.REWARDED_INTERSTITIAL_COOLDOWN_MS) {
            preloadRewardedInterstitial(activity.applicationContext)
            return
        }
        isShowingFullScreenAd = true
        rewardedInterstitialAd = null
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                lastRewardedInterstitialShownMs = System.currentTimeMillis()
                preloadRewardedInterstitial(activity.applicationContext)
                if (earned) onRewarded()
            }
            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                preloadRewardedInterstitial(activity.applicationContext)
            }
        }
        ad.show(activity) { earned = true }
    }

    fun preloadAppOpen(context: Context) {
        if (!_adsInitialized.value || isLoadingAppOpen || appOpenAd != null) return
        isLoadingAppOpen = true
        AppOpenAd.load(
            context,
            AdConfig.appOpenId,
            AdRequest.Builder().build(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    isLoadingAppOpen = false
                    appOpenAd = ad
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoadingAppOpen = false
                    appOpenAd = null
                }
            }
        )
    }

    fun showAppOpenIfReady(activity: Activity) {
        if (isFirstLaunchSession) return
        val now = System.currentTimeMillis()
        val ad = appOpenAd
        if (ad == null || isShowingFullScreenAd || now - lastAppOpenShownMs < AdConfig.APP_OPEN_COOLDOWN_MS) {
            preloadAppOpen(activity.applicationContext)
            return
        }
        isShowingFullScreenAd = true
        appOpenAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingFullScreenAd = false
                lastAppOpenShownMs = System.currentTimeMillis()
                preloadAppOpen(activity.applicationContext)
            }
            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingFullScreenAd = false
                preloadAppOpen(activity.applicationContext)
            }
        }
        ad.show(activity)
    }
}

@Composable
fun GigBannerAd(modifier: Modifier = Modifier) {
    val initialized by AdManager.adsInitialized.collectAsState()
    if (!initialized) return
    val context = LocalContext.current
    AndroidView(
        modifier = modifier.fillMaxWidth().height(56.dp),
        factory = {
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = AdConfig.bannerId
                loadAd(AdRequest.Builder().build())
            }
        }
    )
}

@Composable
fun GigNativeAdCard(modifier: Modifier = Modifier) {
    val initialized by AdManager.adsInitialized.collectAsState()
    if (!initialized) return
    val context = LocalContext.current
    val colors = LocalGigColors.current
    var loadedAd by remember { mutableStateOf<NativeAd?>(null) }

    DisposableEffect(Unit) {
        val loader = AdLoader.Builder(context, AdConfig.nativeId)
            .forNativeAd { ad ->
                loadedAd?.destroy()
                loadedAd = ad
            }
            .withNativeAdOptions(NativeAdOptions.Builder().build())
            .build()
        loader.loadAd(AdRequest.Builder().build())
        onDispose {
            loadedAd?.destroy()
            loadedAd = null
        }
    }

    val ad = loadedAd ?: return
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                NativeAdView(ctx).apply {
                    val container = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                    }
                    val badge = TextView(ctx).apply {
                        text = "AD"
                        textSize = 10f
                        setTextColor(0xFF00E5FF.toInt())
                    }
                    val headline = TextView(ctx).apply {
                        textSize = 14f
                        setTextColor(0xFFF1F5F9.toInt())
                    }
                    val body = TextView(ctx).apply {
                        textSize = 12f
                        setTextColor(0xFF94A3B8.toInt())
                    }
                    container.addView(badge)
                    container.addView(headline)
                    container.addView(body)
                    addView(container)
                    headlineView = headline
                    bodyView = body
                }
            },
            update = { view ->
                (view.headlineView as? TextView)?.text = ad.headline
                (view.bodyView as? TextView)?.text = ad.body ?: ""
                view.setNativeAd(ad)
            }
        )
    }
}

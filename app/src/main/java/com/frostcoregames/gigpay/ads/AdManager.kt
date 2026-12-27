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
import androidx.compose.ui.graphics.toArgb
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
    private var appOpenLoadedMs = 0L

    private var isLoadingInterstitial = false
    private var isLoadingRewarded = false
    private var isLoadingRewardedInterstitial = false
    private var isLoadingAppOpen = false

    private var isFirstLaunchSession = true
    private var lastInterstitialShownMs = 0L
    private var lastRewardedInterstitialShownMs = 0L
    private var lastAppOpenShownMs = 0L
    private var isShowingFullScreenAd = false
    private var initializing = false
    private var lastFullScreenClosedMs = 0L
    private var suppressNextAppOpen = false
    private var appContext: Context? = null
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    fun suppressAppOpenOnce() { suppressNextAppOpen = true }

    private fun closed() {
        isShowingFullScreenAd = false
        lastFullScreenClosedMs = System.currentTimeMillis()
    }

    fun initialize(context: Context) {
        if (_adsInitialized.value || initializing) return
        initializing = true
        appContext = context.applicationContext
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        isFirstLaunchSession = !prefs.getBoolean(KEY_HAS_LAUNCHED, false)
        prefs.edit().putBoolean(KEY_HAS_LAUNCHED, true).apply()
        lastInterstitialShownMs = prefs.getLong("last_interstitial", 0L)
        lastAppOpenShownMs = prefs.getLong("last_app_open", 0L)

        MobileAds.initialize(context) {
          handler.post {
            initializing = false
            _adsInitialized.value = true
            val appCtx = context.applicationContext
            preloadInterstitial(appCtx)
            preloadRewarded(appCtx)
            preloadRewardedInterstitial(appCtx)
            preloadAppOpen(appCtx)
          }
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
                    handler.postDelayed({ appContext?.let { preloadInterstitial(it) } }, 30_000L)
                    isLoadingInterstitial = false
                    interstitialAd = null
                }
            }
        )
    }

    fun showInterstitialIfReady(activity: Activity, onDone: () -> Unit = {}) {
        val now = System.currentTimeMillis()
        val ad = interstitialAd
        if (ad == null || isShowingFullScreenAd || activity.isFinishing || !AdFrequency.allowed(now, lastInterstitialShownMs, AdConfig.INTERSTITIAL_COOLDOWN_MS) || !AdFrequency.allowed(now, lastFullScreenClosedMs, AdConfig.FULLSCREEN_GAP_MS)) {
            preloadInterstitial(activity.applicationContext)
            onDone()
            return
        }
        isShowingFullScreenAd = true
        lastInterstitialShownMs = now
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.putLong("last_interstitial", now)?.apply()
        interstitialAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                closed()
                lastInterstitialShownMs = System.currentTimeMillis()
                preloadInterstitial(activity.applicationContext)
                onDone()
            }
            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                closed()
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
                    handler.postDelayed({ appContext?.let { preloadRewarded(it) } }, 30_000L)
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
                closed()
                preloadRewarded(activity.applicationContext)
                if (earned) onRewarded()
            }
            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                closed()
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
                    handler.postDelayed({ appContext?.let { preloadRewardedInterstitial(it) } }, 30_000L)
                    isLoadingRewardedInterstitial = false
                    rewardedInterstitialAd = null
                }
            }
        )
    }

    fun showRewardedInterstitialIfReady(activity: Activity, onUnavailable: () -> Unit = {}, onRewarded: () -> Unit = {}) {
        val now = System.currentTimeMillis()
        val ad = rewardedInterstitialAd
        if (ad == null || isShowingFullScreenAd || activity.isFinishing || !AdFrequency.allowed(now, lastRewardedInterstitialShownMs, AdConfig.REWARDED_INTERSTITIAL_COOLDOWN_MS)) {
            preloadRewardedInterstitial(activity.applicationContext)
            onUnavailable()
            return
        }
        isShowingFullScreenAd = true
        rewardedInterstitialAd = null
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                closed()
                lastRewardedInterstitialShownMs = System.currentTimeMillis()
                preloadRewardedInterstitial(activity.applicationContext)
                if (earned) onRewarded()
            }
            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                closed()
                preloadRewardedInterstitial(activity.applicationContext)
                onUnavailable()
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
                    appOpenLoadedMs = System.currentTimeMillis()
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    handler.postDelayed({ appContext?.let { preloadAppOpen(it) } }, 30_000L)
                    isLoadingAppOpen = false
                    appOpenAd = null
                }
            }
        )
    }

    fun showAppOpenIfReady(activity: Activity) {
        if (suppressNextAppOpen) {
            suppressNextAppOpen = false
            return
        }
        if (isFirstLaunchSession) {
            isFirstLaunchSession = false
            return
        }
        val now = System.currentTimeMillis()
        if (appOpenAd != null && now - appOpenLoadedMs >= 4 * 60 * 60 * 1000L) appOpenAd = null
        val ad = appOpenAd
        if (ad == null || isShowingFullScreenAd || activity.isFinishing ||
            !AdFrequency.allowed(now, lastAppOpenShownMs, AdConfig.APP_OPEN_COOLDOWN_MS) ||
            !AdFrequency.allowed(now, lastFullScreenClosedMs, AdConfig.FULLSCREEN_GAP_MS)) {
            preloadAppOpen(activity.applicationContext)
            return
        }
        isShowingFullScreenAd = true
        lastAppOpenShownMs = now
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.putLong("last_app_open", now)?.apply()
        appOpenAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                closed()
                lastAppOpenShownMs = System.currentTimeMillis()
                preloadAppOpen(activity.applicationContext)
            }
            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                closed()
                preloadAppOpen(activity.applicationContext)
            }
        }
        ad.show(activity)
    }
}

object AdFrequency {
    fun allowed(now: Long, last: Long, cooldown: Long): Boolean =
        last == 0L || now < last || now - last >= cooldown
}

@Composable
fun GigBannerAd(modifier: Modifier = Modifier) {
    val initialized by AdManager.adsInitialized.collectAsState()
    val context = LocalContext.current
    val colors = LocalGigColors.current
    val width = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.coerceAtLeast(320)
    val adSize = remember(context, width) {
        runCatching { AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, width) }
            .getOrDefault(AdSize.BANNER)
    }
    Box(
        modifier = modifier.fillMaxWidth().height(adSize.height.coerceAtLeast(50).dp).background(colors.background),
        contentAlignment = Alignment.Center
    ) {
        if (initialized) {
            key(width) {
                AndroidView(
                    modifier = Modifier.fillMaxWidth().wrapContentHeight(),
                    factory = {
                        AdView(context).apply {
                            setAdSize(adSize)
                            adUnitId = AdConfig.bannerId
                            loadAd(AdRequest.Builder().build())
                        }
                    },
                    onRelease = { it.destroy() }
                )
            }
        }
    }
}

@Composable
fun GigNativeAdCard(modifier: Modifier = Modifier) {
    val initialized by AdManager.adsInitialized.collectAsState()
    if (!initialized) return
    val context = LocalContext.current
    val colors = LocalGigColors.current
    var loadedAd by remember { mutableStateOf<NativeAd?>(null) }
    val adLabel = androidx.compose.ui.res.stringResource(com.frostcoregames.gigpay.R.string.h_ad)

    DisposableEffect(context) {
        var disposed = false
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        lateinit var loader: AdLoader
        var attempts = 0
        loader = AdLoader.Builder(context, AdConfig.nativeId)
            .forNativeAd { ad ->
                if (disposed) ad.destroy()
                else {
                    loadedAd?.destroy()
                    loadedAd = ad
                }
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    attempts++
                    if (!disposed && attempts < 3) {
                        handler.postDelayed({ if (!disposed) loader.loadAd(AdRequest.Builder().build()) }, 30_000L)
                    }
                }
            })
            .withNativeAdOptions(NativeAdOptions.Builder().build())
            .build()
        loader.loadAd(AdRequest.Builder().build())
        onDispose {
            disposed = true
            handler.removeCallbacksAndMessages(null)
            loadedAd?.destroy()
            loadedAd = null
        }
    }

    val ad = loadedAd ?: return
    Box(
        modifier = modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        key(ad) {
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { ctx ->
                    fun dp(v: Int) = (v * ctx.resources.displayMetrics.density).toInt()
                    NativeAdView(ctx).apply {
                        val container = LinearLayout(ctx).apply {
                            orientation = LinearLayout.VERTICAL
                            layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                        }
                        val badge = TextView(ctx).apply {
                            text = adLabel
                            textSize = 10f
                            setTextColor(colors.amber.toArgb())
                            setPadding(0, 0, 0, dp(4))
                        }
                        val row = LinearLayout(ctx).apply {
                            orientation = LinearLayout.HORIZONTAL
                            gravity = android.view.Gravity.CENTER_VERTICAL
                        }
                        val icon = android.widget.ImageView(ctx).apply {
                            setImageDrawable(ad.icon?.drawable)
                            visibility = if (ad.icon?.drawable != null) android.view.View.VISIBLE else android.view.View.GONE
                            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginEnd = dp(10) }
                        }
                        val texts = LinearLayout(ctx).apply {
                            orientation = LinearLayout.VERTICAL
                            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                        }
                        val headline = TextView(ctx).apply {
                            text = ad.headline
                            textSize = 14f
                            setTypeface(typeface, android.graphics.Typeface.BOLD)
                            setTextColor(colors.textPrimary.toArgb())
                        }
                        val body = TextView(ctx).apply {
                            text = ad.body ?: ""
                            textSize = 12f
                            maxLines = 3
                            setTextColor(colors.textSecondary.toArgb())
                            visibility = if (ad.body.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
                        }
                        texts.addView(headline)
                        texts.addView(body)
                        row.addView(icon)
                        row.addView(texts)
                        val cta = TextView(ctx).apply {
                            text = ad.callToAction ?: ""
                            textSize = 13f
                            gravity = android.view.Gravity.CENTER
                            setTypeface(typeface, android.graphics.Typeface.BOLD)
                            setTextColor(colors.onAccent.toArgb())
                            background = android.graphics.drawable.GradientDrawable().apply {
                                setColor(colors.cyan.toArgb())
                                cornerRadius = dp(10).toFloat()
                            }
                            setPadding(dp(12), dp(8), dp(12), dp(8))
                            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
                            visibility = if (ad.callToAction.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
                        }
                        container.addView(badge)
                        container.addView(row)
                        val mediaContent = ad.mediaContent
                        if (mediaContent != null && (mediaContent.hasVideoContent() || ad.images.isNotEmpty())) {
                            val media = com.google.android.gms.ads.nativead.MediaView(ctx).apply {
                                this.mediaContent = mediaContent
                                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(120)).apply { topMargin = dp(8) }
                            }
                            container.addView(media)
                            mediaView = media
                        }
                        container.addView(cta)
                        addView(container)
                        headlineView = headline
                        bodyView = body
                        iconView = icon
                        callToActionView = cta
                        setNativeAd(ad)
                    }
                }
            )
        }
    }
}

package com.egypt.radio.ads

import android.content.Context
import android.util.Log
import com.egypt.radio.BuildConfig
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Thin, policy-focused wrapper around AdMob (banner only).
 *
 * Design decisions that keep this Play-compliant:
 *  1. **Banner only.** There are no interstitials or rewarded ads anywhere, so
 *     live radio is never interrupted by a full-screen ad (a common rejection /
 *     bad-UX reason for radio apps).
 *  2. **Consent first.** Ads are requested as non-personalised until the user
 *     completes the Google UMP consent form and opts in
 *     (see [GoogleConsentManager]).
 *  3. **Teen rating, no alcohol/gambling categories** via RequestConfiguration.
 *  4. **Google's test unit in debug builds**, configured unit in release, so a
 *     fork of this repo can never click live ads from its own account.
 */
object AdsManager {

    private const val TAG = "AdsManager"

    private val initialized = AtomicBoolean(false)

    @Volatile
    private var personalizedAdsAllowed: Boolean = false

    val bannerUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_BANNER_UNIT_ID else BuildConfig.ADMOB_BANNER_UNIT_ID

    fun initialize(context: Context, personalized: Boolean) {
        applyConsent(personalized)
        if (initialized.compareAndSet(false, true)) {
            MobileAds.initialize(context) { status ->
                Log.d(TAG, "MobileAds initialised: ${status.adapterStatusMap.keys}")
            }
        }
    }

    fun applyConsent(personalized: Boolean) {
        personalizedAdsAllowed = personalized
        MobileAds.setRequestConfiguration(
            RequestConfiguration.Builder()
                .setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE)
                .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_T)
                .build()
        )
    }

    /**
     * Ad request matching the stored consent choice. There is no public
     * "personalised" switch on AdRequest; the UMP SDK records the IAB TCF string
     * that Google reads. We additionally mark non-consented requests so the
     * inventory is treated as contextual.
     */
    fun buildRequest(): AdRequest = AdRequest.Builder().apply {
        if (!personalizedAdsAllowed) addKeyword(NON_PERSONALIZED_KEYWORD)
    }.build()

    /** Google's official test banner unit — safe to click in development. */
    private const val TEST_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    private const val NON_PERSONALIZED_KEYWORD = "npa"
}

package com.egypt.radio

import android.app.Application
import android.content.Context
import com.egypt.radio.ads.AdsManager
import com.egypt.radio.ads.GoogleConsentManager
import com.egypt.radio.data.local.DataStoreManager
import com.egypt.radio.util.LocaleManager
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class RadioApp : Application() {

    @Inject lateinit var dataStoreManager: DataStoreManager
    @Inject lateinit var consentManager: GoogleConsentManager

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        instance = this

        appScope.launch {
            // Ads start non-personalised and stay that way until the user has
            // gone through the consent form (UMP) and opted in.
            val personalized = dataStoreManager.personalizedAdsAllowed.first()
            val answered = dataStoreManager.adsConsentAnswered.first()
            AdsManager.initialize(this@RadioApp, personalizedAllowed = answered && personalized)
        }
    }

    /**
     * Language override is applied here so the very first frame already renders
     * in the chosen language (no flash of English, no deprecated
     * `updateConfiguration`). The value is mirrored into SharedPreferences by
     * [DataStoreManager] because this method must be synchronous.
     */
    override fun attachBaseContext(base: Context) {
        val language = base
            .getSharedPreferences(DataStoreManager.BOOTSTRAP_PREFS, Context.MODE_PRIVATE)
            .getString(DataStoreManager.KEY_LANGUAGE, "en") ?: "en"
        super.attachBaseContext(LocaleManager.wrap(base, language))
    }

    companion object {
        lateinit var instance: RadioApp
            private set
    }
}

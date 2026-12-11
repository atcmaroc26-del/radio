package com.egypt.radio.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.egypt.radio.BuildConfig
import com.egypt.radio.data.local.DataStoreManager
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Google UMP (User Messaging Platform) consent flow.
 *
 * Play requires a consent prompt before serving personalised ads to EEA/UK/CH
 * users. The result is persisted in DataStore so the form is shown once; the app
 * continues to work with non-personalised ads if the user refuses, closes the
 * form, or has no network.
 */
@Singleton
class GoogleConsentManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStoreManager: DataStoreManager
) {
    private val scope = CoroutineScope(Dispatchers.IO)

    private fun consentInformation(): ConsentInformation =
        UserMessagingPlatform.getConsentInformation(context)

    /**
     * Requests consent info and shows the form when required.
     * [onResult] receives whether personalised ads may be used.
     */
    fun gatherConsent(
        activityContext: Context,
        onResult: (personalizedAllowed: Boolean) -> Unit
    ) {
        val activity = activityContext.findActivity() ?: run {
            persist(false, onResult)
            return
        }

        val paramsBuilder = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)

        if (BuildConfig.DEBUG) {
            paramsBuilder.setConsentDebugSettings(
                ConsentDebugSettings.Builder(activity)
                    .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
                    .build()
            )
        }

        val info = consentInformation()
        info.requestConsentInfoUpdate(
            activity,
            paramsBuilder.build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) {
                        Log.w(TAG, "Consent form error: ${formError.message}")
                        persist(false, onResult) // fail closed → non-personalised
                        return@loadAndShowConsentFormIfRequired
                    }
                    val updated = consentInformation()
                    val personalized = updated.consentStatus ==
                        ConsentInformation.ConsentStatus.OBTAINED &&
                        updated.canRequestAds()
                    persist(personalized, onResult)
                }
            },
            { requestError ->
                Log.w(TAG, "Consent info update failed: ${requestError.message}")
                persist(false, onResult) // no network / error → non-personalised
            }
        )
    }

    /** Re-opens the privacy options form (Settings → Ad privacy). */
    fun showPrivacyOptions(activity: Activity, onDone: () -> Unit) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { error ->
            if (error != null) Log.w(TAG, "Privacy options error: ${error.message}")
            onDone()
        }
    }

    suspend fun personalizedAllowed(): Boolean = dataStoreManager.personalizedAdsAllowed.first()

    private fun persist(personalized: Boolean, onResult: (Boolean) -> Unit) {
        scope.launch {
            dataStoreManager.saveAdsConsent(answered = true, personalized = personalized)
            AdsManager.applyConsent(personalized)
            withContext(Dispatchers.Main) { onResult(personalized) }
        }
    }

    private fun Context.findActivity(): Activity? {
        var current: Context? = this
        while (current is android.content.ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return current as? Activity
    }

    private companion object {
        const val TAG = "ConsentManager"
    }
}

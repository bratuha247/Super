package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val CONSENT_TAG = "ConsentManager"

/**
 * Manages Google AdMob privacy & GDPR/CCPA consent using the official
 * Google User Messaging Platform (UMP) SDK.
 *
 * Offline-safe: if the user is offline or consent lookup fails, the game
 * continues normally and honors whatever consent state UMP cached locally.
 */
class ConsentManager(context: Context) {
    private val appContext = context.applicationContext
    private val consentInformation: ConsentInformation? = try {
        UserMessagingPlatform.getConsentInformation(appContext)
    } catch (e: Exception) {
        Log.w(CONSENT_TAG, "UMP ConsentInformation unavailable: ${e.message}")
        null
    }

    private val _canRequestAds = MutableStateFlow(readCanRequestAds())
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(readPrivacyOptionsRequired())
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    private val _consentStatusLabel = MutableStateFlow(readStatusLabel())
    val consentStatusLabel: StateFlow<String> = _consentStatusLabel.asStateFlow()

    private fun readCanRequestAds(): Boolean {
        return try {
            consentInformation?.canRequestAds() ?: false
        } catch (_: Exception) {
            false
        }
    }

    private fun readPrivacyOptionsRequired(): Boolean {
        return try {
            consentInformation?.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        } catch (_: Exception) {
            false
        }
    }

    private fun readStatusLabel(): String {
        val info = consentInformation ?: return "Offline / Not checked"
        return when (info.consentStatus) {
            ConsentInformation.ConsentStatus.OBTAINED -> "Consent obtained"
            ConsentInformation.ConsentStatus.NOT_REQUIRED -> "Not required in your region"
            ConsentInformation.ConsentStatus.REQUIRED -> "Action required"
            else -> "Pending / Offline"
        }
    }

    private fun syncState() {
        val allowed = readCanRequestAds()
        val privacyReq = readPrivacyOptionsRequired()
        val label = readStatusLabel()
        _canRequestAds.value = allowed
        _privacyOptionsRequired.value = privacyReq
        _consentStatusLabel.value = label
        Log.d(CONSENT_TAG, "UMP state updated: canRequestAds=$allowed, status='$label', privacyOptionsRequired=$privacyReq")
    }

    /**
     * Checks whether consent is required and shows the Google UMP form if needed.
     * Always invokes [onComplete] with the latest canRequestAds state.
     */
    fun gatherConsent(
        activity: Activity,
        onComplete: (canRequestAds: Boolean) -> Unit,
    ) {
        val info = consentInformation
        if (info == null) {
            syncState()
            onComplete(false)
            return
        }
        val params = ConsentRequestParameters.Builder().build()
        try {
            info.requestConsentInfoUpdate(
                activity,
                params,
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                        if (formError != null) {
                            Log.w(CONSENT_TAG, "Consent form error (${formError.errorCode}): ${formError.message}")
                        }
                        syncState()
                        onComplete(_canRequestAds.value)
                    }
                },
                { requestError ->
                    Log.w(CONSENT_TAG, "Consent info update skipped (${requestError.errorCode}): ${requestError.message}")
                    syncState()
                    onComplete(_canRequestAds.value)
                },
            )
        } catch (e: Exception) {
            Log.w(CONSENT_TAG, "Consent update exception: ${e.message}")
            syncState()
            onComplete(_canRequestAds.value)
        }
    }

    /**
     * Shows Google's official Privacy Options form so players can review or
     * revoke ad consent at any time.
     */
    fun showPrivacyOptionsForm(
        activity: Activity,
        onDismissed: (String?) -> Unit = {},
    ) {
        try {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                syncState()
                if (formError != null) {
                    Log.w(CONSENT_TAG, "Privacy options error (${formError.errorCode}): ${formError.message}")
                    onDismissed(formError.message)
                } else {
                    onDismissed(null)
                }
            }
        } catch (e: Exception) {
            Log.w(CONSENT_TAG, "Privacy options unavailable: ${e.message}")
            onDismissed("Privacy form is unavailable while offline.")
        }
    }
}

package dev.alt0191.shealthtweak.hook

import android.content.Context
import dev.alt0191.shealthtweak.FeatureFlags
import io.github.libxposed.api.XposedInterface

object RegionHook {

    private const val FEATURE_MANAGER = "com.samsung.android.app.shealth.config.FeatureManager"
    private const val ACCOUNT_OPERATION =
        "com.samsung.android.sdk.healthdata.privileged.AccountOperation"
    private const val ACCOUNT_UTIL =
        "com.samsung.android.sdk.healthdata.privileged.util.AccountUtil"

    fun install(api: XposedInterface, cl: ClassLoader, country: FeatureFlags.Country) {
        val overrides = country.featureOverrides()

        runCatching {
            val TM = Class.forName("android.telephony.TelephonyManager")
            TM.getDeclaredMethod("getSimCountryIso").let { m -> api.shortCircuit(m) { country.iso2 } }
            TM.getDeclaredMethod("getNetworkCountryIso").let { m -> api.shortCircuit(m) { country.iso2 } }
        }

        // Both CSC readers check Common_csc against the platform's unmodified locales.
        cl.loadOrNull(FEATURE_MANAGER)
            ?.methodOrNull("getStringValue", String::class.java)
            ?.let { origin ->
                api.shortCircuit(origin) { chain ->
                    overrides[chain.getArg(0) as? String] ?: chain.proceed()
                }
            }

        cl.loadOrNull(ACCOUNT_UTIL)
            ?.methodOrNull("isChina")
            ?.let { api.shortCircuit(it) { country.isChina } }

        cl.loadOrNull(ACCOUNT_OPERATION)
            ?.methodOrNull("isChinaConsentGranted", Context::class.java)
            ?.let { api.returnConstant(it, true) }

        writeFeaturePref(cl, overrides)
    }

    private fun writeFeaturePref(cl: ClassLoader, overrides: Map<String, String>) {
        Thread {
            repeat(30) {
                runCatching {
                    val holderCls = cl.loadOrNull("com.samsung.android.app.shealth.app.helper.ContextHolder")
                    val ctx = holderCls?.methodOrNull("getContext")?.invoke(null) as? Context
                    if (ctx != null) {
                        val pref = ctx.getSharedPreferences("final_feature_list_pref", Context.MODE_PRIVATE)
                        val editor = pref.edit()
                        for ((key, value) in overrides) editor.putString(key, value)
                        editor.apply()
                        return@Thread
                    }
                }
                Thread.sleep(500)
            }
        }.start()
    }
}

internal fun FeatureFlags.Country.featureOverrides(): Map<String, String> {
    // NetworkUtils reads the country after the colon, MccRequest reads the digits before it.
    val network = "$mcc:$iso2"
    return mapOf(
        "Common_csc" to csc,
        "COMMON_CSC" to csc,
        "Common_mcc" to network,
        "COMMON_MCC" to network,
        "samsung_account_country_code" to iso2,
        "samsung_account_three_digit_country_code" to iso3,
    )
}

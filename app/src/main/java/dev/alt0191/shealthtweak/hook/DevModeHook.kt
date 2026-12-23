package dev.alt0191.shealthtweak.hook

import android.content.Context
import android.util.Log
import android.widget.RadioGroup
import io.github.libxposed.api.XposedInterface


object DevModeHook {

    private const val FEATURE_MANAGER = "com.samsung.android.app.shealth.config.FeatureManager"
    private const val SDK_DEV_POLICY =
        "com.samsung.android.sdk.health.sdkpolicy.SdkDevPolicyControl\$Companion"
    private const val FEATURE_LIST_ACTIVITY =
        "com.samsung.android.app.shealth.config.FeatureListActivity"
    private const val VERIFICATION_UTILS =
        "com.samsung.android.app.shealth.config.FeatureVerificationUtils"

    fun install(api: XposedInterface, cl: ClassLoader) {
        val fm = cl.loadOrNull(FEATURE_MANAGER)

        // C1() gates the SetFeatures entry on isDeveloperModeOn && isEnabled(); both must be true.
        if (fm != null) {
            fm.methodOrNull("isEnabled")?.let { api.returnConstant(it, true) }
            fm.methodOrNull("isCscFeatureEnabled")?.let { api.returnConstant(it, true) }
        }

        cl.loadOrNull(SDK_DEV_POLICY)
            ?.methodOrNull("isDeveloperModeOn", Context::class.java)
            ?.let { api.returnConstant(it, true) }

        // VerificationDialogActivity.onCreate short-circuits on isVerified(): setResult(RESULT_OK); finish();
        cl.loadOrNull(VERIFICATION_UTILS)
            ?.methodOrNull("isVerified")
            ?.let { api.returnConstant(it, true) }

        if (fm == null) return
        val list = cl.loadOrNull(FEATURE_LIST_ACTIVITY) ?: return
        val origin = list.methodOrNull("handleDeveloperModeEnable", String::class.java, RadioGroup::class.java)
            ?: return
        val getInstance = fm.methodOrNull("getInstance") ?: return
        val write = fm.methodOrNull("setStringValue", String::class.java, String::class.java) ?: return
        val read = fm.methodOrNull("getStringValue", String::class.java) ?: return
        val addChange = list.methodOrNull("addChangeItem", String::class.java) ?: return
        val setChanged = list.methodOrNull("setChangedTag") ?: return

        api.shortCircuit(origin) { chain ->
            val key = chain.getArg(0) as? String ?: return@shortCircuit chain.proceed()
            val activity = chain.thisObject ?: return@shortCircuit chain.proceed()
            runCatching {
                val manager = checkNotNull(getInstance.invoke(null))
                write.invoke(manager, key, "on")
                check(read.invoke(manager, key) == "on") { "Feature value was not saved" }
                // FeatureListActivity sends its normal change broadcast when it closes.
                addChange.invoke(activity, key)
                setChanged.invoke(activity)
            }.onFailure {
                api.log(Log.ERROR, "SHealthTweak", "Failed to save or report feature change", it)
            }
            null
        }
    }
}

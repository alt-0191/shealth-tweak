package dev.alt0191.shealthtweak.hook

import android.util.Log
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap

object HiddenFeatureHook {
    private const val TAG = "SHealthTweak"
    private const val FEATURE_MANAGER = "com.samsung.android.app.shealth.config.FeatureManager"

    const val ANIMATED_REPORT_ENTRY = "animated_report_show_entry_point"
    const val SHOE_MILEAGE = "tracker_sport_enable_shoe_mileage"
    const val CAMERA_OCR = "sensor_trackers_enable_ocr"
    const val VITALS_WITHOUT_CAPABILITIES = "vitals_enable_feature_without_capabilities"
    const val VITALITY_WITHOUT_CAPABILITIES = "vitality_show_tile_without_capabilities"

    val ALL_KEYS = setOf(
        ANIMATED_REPORT_ENTRY,
        SHOE_MILEAGE,
        CAMERA_OCR,
        VITALS_WITHOUT_CAPABILITIES,
        VITALITY_WITHOUT_CAPABILITIES,
    )

    private val ACCESSOR_NAMES = listOf("getBooleanValue", "isSupported")

    fun install(
        api: XposedInterface,
        cl: ClassLoader,
        enabledKeys: Set<String>,
    ): Boolean {
        val unknown = enabledKeys - ALL_KEYS
        if (unknown.isNotEmpty()) {
            api.log(
                Log.WARN,
                TAG,
                "HiddenFeatureHook ignored unknown keys: ${unknown.sorted().joinToString()}",
            )
        }
        val overrides = enabledKeys.intersect(ALL_KEYS)
        if (overrides.isEmpty()) return false

        val fm = cl.loadOrNull(FEATURE_MANAGER)
        if (fm == null) {
            api.log(Log.WARN, TAG, "HiddenFeatureHook skipped: FeatureManager missing")
            return false
        }

        // Resolve every accessor before registering anything so a signature
        // change cannot leave a partially installed hook set.
        val methods = ArrayList<Method>(ACCESSOR_NAMES.size)
        for (name in ACCESSOR_NAMES) {
            val method = fm.booleanMethod(name)
            if (method == null) {
                api.log(
                    Log.WARN,
                    TAG,
                    "HiddenFeatureHook skipped: incompatible FeatureManager.$name(String)",
                )
                return false
            }
            methods += method
        }

        val logged = ConcurrentHashMap.newKeySet<String>()
        val handles = ArrayList<XposedInterface.HookHandle>(methods.size)
        try {
            for (method in methods) {
                handles += api.hook(method)
                    .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                    .intercept(XposedInterface.Hooker { chain ->
                        val key = chain.getArg(0) as? String
                        if (key != null && key in overrides) {
                            if (logged.add(key)) {
                                api.log(Log.INFO, TAG, "HiddenFeatureHook override: $key -> true")
                            }
                            true
                        } else {
                            chain.proceed()
                        }
                    })
            }
        } catch (error: Throwable) {
            for (index in handles.indices.reversed()) {
                runCatching { handles[index].unhook() }
                    .onFailure { rollbackError ->
                        api.log(
                            Log.ERROR,
                            TAG,
                            "HiddenFeatureHook rollback failed for " +
                                handles[index].executable,
                            rollbackError,
                        )
                    }
            }
            api.log(
                Log.ERROR,
                TAG,
                "HiddenFeatureHook installation failed and was rolled back",
                error,
            )
            return false
        }

        api.log(
            Log.INFO,
            TAG,
            "HiddenFeatureHook installed: ${overrides.sorted().joinToString()}",
        )
        return true
    }

    private fun Class<*>.booleanMethod(name: String): Method? =
        methodOrNull(name, String::class.java)?.takeIf {
            it.returnType == Boolean::class.javaPrimitiveType
        }
}

package dev.alt0191.shealthtweak.hook

import android.util.Log
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap

object WatchHealthMonitorHook {
    private const val TAG = "SHealthTweak"
    private const val CSC_UTIL = "vh1"
    private const val APNEA_SENSOR_VERSION = "oa"

    private val installLock = Any()
    private val loggedHits = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var installed = false

    fun install(api: XposedInterface, cl: ClassLoader): Boolean = synchronized(installLock) {
        if (installed) {
            api.log(Log.INFO, TAG, "WatchHealthMonitorHook already installed")
            return@synchronized true
        }

        val missing = LinkedHashSet<String>()
        val booleanType = requireNotNull(Boolean::class.javaPrimitiveType)

        fun resolve(className: String, methodName: String, vararg params: Class<*>): Method? {
            val cls = cl.loadOrNull(className)
            if (cls == null) {
                missing += "class $className"
                return null
            }
            val signature = params.joinToString(", ") { it.name }
            val method = runCatching {
                cls.getDeclaredMethod(methodName, *params).also { it.isAccessible = true }
            }.onFailure { error ->
                missing += "$className.$methodName($signature): ${error.javaClass.simpleName}"
            }.getOrNull() ?: return null
            if (method.returnType != booleanType) {
                missing += "$className.$methodName($signature): unexpected return type ${method.returnType.name}"
                return null
            }
            return method
        }

        val cscAllowlist = resolve(CSC_UTIL, "w")
        val sensorVersionAllowlist = resolve(
            APNEA_SENSOR_VERSION,
            "a",
            String::class.java,
        )

        if (missing.isNotEmpty()) {
            api.log(
                Log.WARN,
                TAG,
                "WatchHealthMonitorHook skipped: incompatible target: " +
                    missing.joinToString("; "),
            )
            return@synchronized false
        }

        val handles = ArrayList<XposedInterface.HookHandle>(2)
        try {
            handles += installTrue(
                api,
                checkNotNull(cscAllowlist),
                "vh1.w (watch sleep-apnea CSC allowlist)",
            )
            handles += installTrue(
                api,
                checkNotNull(sensorVersionAllowlist),
                "oa.a (watch SpO2 algorithm version allowlist)",
            )
        } catch (error: Throwable) {
            for (index in handles.indices.reversed()) {
                runCatching { handles[index].unhook() }
                    .onFailure { rollbackError ->
                        api.log(
                            Log.ERROR,
                            TAG,
                            "WatchHealthMonitorHook rollback failed for " +
                                handles[index].executable,
                            rollbackError,
                        )
                    }
            }
            api.log(
                Log.ERROR,
                TAG,
                "WatchHealthMonitorHook installation failed and was rolled back",
                error,
            )
            return@synchronized false
        }

        installed = true
        api.log(Log.INFO, TAG, "WatchHealthMonitorHook installed")
        true
    }

    private fun installTrue(
        api: XposedInterface,
        origin: Method,
        label: String,
    ): XposedInterface.HookHandle =
        api.hook(origin)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept(XposedInterface.Hooker { _ ->
                if (loggedHits.add(label)) {
                    api.log(Log.INFO, TAG, "WatchHealthMonitorHook hit: $label -> true")
                }
                true
            })
}

package dev.alt0191.shealthtweak.hook

import android.util.Log
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.concurrent.ConcurrentHashMap

object HealthAssistHook {
    private const val TAG = "SHealthTweak"
    // These DEX classes live in the default package. JADX labels them as `defpackage`.
    private const val KK90 = "kk90"
    private const val UZB = "uzb"
    private const val DBX = "dbx"

    private val installLock = Any()
    private val loggedHits = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var installed = false

    /**
     * Installs the Health Assist eligibility overrides. Returns true when the
     * required overrides were installed. Optional overrides are skipped when a
     * signature changes, leaving the rest of the module functional.
     */
    fun install(api: XposedInterface, cl: ClassLoader): Boolean = synchronized(installLock) {
        if (installed) {
            api.log(Log.INFO, TAG, "HealthAssistHook already installed")
            return@synchronized true
        }

        val requiredMissing = ArrayList<String>(4)
        val optionalMissing = ArrayList<String>(2)

        fun resolveStaticBoolean(
            className: String,
            methodName: String,
            label: String,
            missing: MutableList<String>,
        ): Method? {
            val cls = cl.loadOrNull(className)
            if (cls == null) {
                missing += "class $className"
                return null
            }
            val method = cls.methodOrNull(methodName)
            if (method == null) {
                missing += "$className.$methodName()"
                return null
            }
            if (method.parameterCount != 0 ||
                method.returnType != Boolean::class.javaPrimitiveType ||
                !Modifier.isStatic(method.modifiers)
            ) {
                missing += "$className.$methodName(): unexpected signature ($label)"
                return null
            }
            return method
        }

        val aiEligibility = resolveStaticBoolean(
            KK90,
            "e",
            "Health Assist feature eligibility",
            requiredMissing,
        )
        val knoxGrayout = resolveStaticBoolean(
            KK90,
            "b",
            "Knox Galaxy AI grayout",
            requiredMissing,
        )
        val offlineModelCheck = resolveStaticBoolean(
            UZB,
            "b",
            "offline model check for direct callers",
            optionalMissing,
        )

        val scanMealReason = cl.loadOrNull(DBX)?.methodOrNull("b")?.takeIf { method ->
            method.parameterCount == 0 &&
                method.returnType == String::class.java &&
                !Modifier.isStatic(method.modifiers) &&
                !Modifier.isAbstract(method.modifiers)
        } ?: run {
            optionalMissing += "$DBX.b(): expected instance String method"
            null
        }

        if (requiredMissing.isNotEmpty()) {
            api.log(
                Log.WARN,
                TAG,
                "HealthAssistHook skipped: incompatible required target: " +
                    requiredMissing.joinToString("; "),
            )
            return@synchronized false
        }
        if (optionalMissing.isNotEmpty()) {
            api.log(
                Log.WARN,
                TAG,
                "HealthAssistHook skipped optional target: " +
                    optionalMissing.joinToString("; "),
            )
        }

        val targets = ArrayList<ResolvedTarget>(4)
        targets += ResolvedTarget(
            checkNotNull(aiEligibility),
            "kk90.e (Health Assist eligibility)",
            true,
        )
        targets += ResolvedTarget(
            checkNotNull(knoxGrayout),
            "kk90.b (Knox Galaxy AI grayout)",
            true,
        )
        if (offlineModelCheck != null) {
            targets += ResolvedTarget(
                offlineModelCheck,
                "uzb.b (offline model check)",
                true,
            )
        }
        if (scanMealReason != null) {
            targets += ResolvedTarget(
                scanMealReason,
                "dbx.b (Scan Meal eligibility reason)",
                null,
            )
        }

        val handles = ArrayList<XposedInterface.HookHandle>(targets.size)
        try {
            for (target in targets) {
                handles += installConstant(api, target)
            }
        } catch (error: Throwable) {
            for (index in handles.indices.reversed()) {
                runCatching { handles[index].unhook() }
                    .onFailure { rollbackError ->
                        api.log(
                            Log.ERROR,
                            TAG,
                            "HealthAssistHook rollback failed for " +
                                handles[index].executable,
                            rollbackError,
                        )
                    }
            }
            api.log(
                Log.ERROR,
                TAG,
                "HealthAssistHook installation failed and was rolled back",
                error,
            )
            return@synchronized false
        }

        installed = true
        api.log(
            Log.INFO,
            TAG,
            "HealthAssistHook installed: " + targets.joinToString { it.label },
        )
        true
    }

    private fun installConstant(
        api: XposedInterface,
        target: ResolvedTarget,
    ): XposedInterface.HookHandle =
        api.hook(target.origin)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept(XposedInterface.Hooker {
                logFirstHit(api, target)
                target.value
            })

    private fun logFirstHit(api: XposedInterface, target: ResolvedTarget) {
        val message = "${target.label} -> ${target.value}"
        if (loggedHits.add(message)) {
            runCatching { api.log(Log.INFO, TAG, "HealthAssistHook hit: $message") }
        }
    }

    private data class ResolvedTarget(
        val origin: Method,
        val label: String,
        val value: Any?,
    )
}

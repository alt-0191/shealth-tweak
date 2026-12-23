package dev.alt0191.shealthtweak.hook

import android.util.Log
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

object PerimenopauseHook {
    private const val TAG = "SHealthTweak"
    // This DEX class lives in the default package. JADX labels it as `defpackage`.
    private const val ELIGIBILITY_COROUTINE = "gpc0"
    private const val MAIN_VIEW_MODEL =
        "com.samsung.android.app.shealth.tracker.cycle.viewmodel.WhMainViewModel"
    private const val MUTABLE_LIVE_DATA = "androidx.lifecycle.MutableLiveData"

    fun install(api: XposedInterface, cl: ClassLoader): Boolean {
        val coroutine = cl.loadOrNull(ELIGIBILITY_COROUTINE)
        if (coroutine == null) {
            api.skip("eligibility coroutine missing")
            return false
        }
        val viewModel = cl.loadOrNull(MAIN_VIEW_MODEL)
        if (viewModel == null) {
            api.skip("WhMainViewModel missing")
            return false
        }
        val liveData = cl.loadOrNull(MUTABLE_LIVE_DATA)
        if (liveData == null) {
            api.skip("MutableLiveData missing")
            return false
        }

        // Resolve every target before registering the hook so a changed class
        // layout cannot leave a partially installed interception.
        val invokeSuspend = coroutine.declaredMethodOrNull("invokeSuspend", Any::class.java)
            ?.takeIf { it.returnType == Any::class.java }
        val branchField = coroutine.declaredFieldOrNull("n")
            ?.takeIf { it.type == Int::class.javaPrimitiveType }
        val ownerField = coroutine.declaredFieldOrNull("o")
            ?.takeIf { it.type == viewModel }
        val eligibilityField = viewModel.declaredFieldOrNull("t")
            ?.takeIf { it.type == liveData }
        // 7.2.0.063 ships a member-obfuscated LiveData; `o(Object)V` is
        // setValue. Keep the standard name first so deobfuscated builds work.
        val setValue = listOf("setValue", "o").firstNotNullOfOrNull { name ->
            runCatching {
                liveData.getMethod(name, Any::class.java).also { it.isAccessible = true }
            }.getOrNull()?.takeIf { it.returnType == java.lang.Void.TYPE }
        }

        if (invokeSuspend == null || branchField == null || ownerField == null ||
            eligibilityField == null || setValue == null
        ) {
            api.skip("incompatible perimenopause eligibility symbols")
            return false
        }

        val logged = AtomicBoolean(false)
        api.hook(invokeSuspend)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept(XposedInterface.Hooker { chain ->
                val branch = runCatching { branchField.getInt(chain.thisObject) }.getOrDefault(-1)
                val result = chain.proceed()
                if (branch == 0) {
                    runCatching {
                        val model = ownerField.get(chain.thisObject)
                            ?: error("WhMainViewModel owner is null")
                        val live = eligibilityField.get(model)
                            ?: error("WhMainViewModel eligibility LiveData is null")
                        setValue.invoke(live, true)
                    }.onSuccess {
                        if (logged.compareAndSet(false, true)) {
                            api.log(
                                Log.INFO,
                                TAG,
                                "PerimenopauseHook override: local eligibility -> true",
                            )
                        }
                    }.onFailure { error ->
                        if (logged.compareAndSet(false, true)) {
                            api.log(
                                Log.WARN,
                                TAG,
                                "PerimenopauseHook could not update eligibility: $error",
                            )
                        }
                    }
                }
                result
            })

        api.log(Log.INFO, TAG, "PerimenopauseHook installed")
        return true
    }

    private fun XposedInterface.skip(reason: String) {
        log(Log.WARN, TAG, "PerimenopauseHook skipped: $reason")
    }

    private fun Class<*>.declaredMethodOrNull(name: String, vararg params: Class<*>): Method? =
        runCatching {
            getDeclaredMethod(name, *params).also { it.isAccessible = true }
        }.getOrNull()

    private fun Class<*>.declaredFieldOrNull(name: String): Field? =
        runCatching {
            getDeclaredField(name).also { it.isAccessible = true }
        }.getOrNull()
}

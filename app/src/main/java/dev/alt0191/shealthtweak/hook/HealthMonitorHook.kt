package dev.alt0191.shealthtweak.hook

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.Log
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap


object HealthMonitorHook {
    private const val TAG = "SHealthTweak"
    private const val SAMSUNG_MANUFACTURER = "Samsung"

    private const val MAIN_ACTIVITY =
        "com.samsung.android.shealthmonitor.ui.activity.MainActivity"
    private const val ROOT_CHECK_UTIL = "ol.a"
    private const val UTIL = "com.samsung.android.shealthmonitor.util.o"
    private const val SUPPORTED_TYPE =
        "com.samsung.android.shealthmonitor.util.CommonConstants\$SupportedType"
    private const val ALL_SUPPORT_ENUM = "ALL_SUPPORT"

    private val installLock = Any()
    private val manufacturerLock = Any()
    private val loggedHits = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var installed = false

    fun install(api: XposedInterface, cl: ClassLoader, country: String): Boolean =
        synchronized(installLock) {
            if (installed) {
                api.log(Log.INFO, TAG, "HealthMonitorHook already installed")
                return@synchronized true
            }

            val spoofCountry = country.trim().uppercase(Locale.ROOT)
            if (spoofCountry.length != 2 || spoofCountry.any { it !in 'A'..'Z' }) {
                api.log(
                    Log.WARN,
                    TAG,
                    "HealthMonitorHook skipped: invalid country code '$country'",
                )
                return@synchronized false
            }

            val missing = LinkedHashSet<String>()

            fun loadTarget(name: String): Class<*>? {
                val cls = cl.loadOrNull(name)
                if (cls == null) missing += "class $name"
                return cls
            }

            fun resolveMethod(
                expectedReturn: Class<*>?,
                className: String,
                name: String,
                vararg parameterTypes: Class<*>,
            ): Method? {
                if (expectedReturn == null) return null
                val cls = loadTarget(className) ?: return null
                val signature = parameterTypes.joinToString(", ") { it.name }
                val method = try {
                    cls.getDeclaredMethod(name, *parameterTypes).also { it.isAccessible = true }
                } catch (error: Throwable) {
                    missing += "$className.$name($signature): ${error.javaClass.simpleName}"
                    return null
                }
                if (method.returnType != expectedReturn) {
                    missing += "$className.$name($signature): unexpected return type " +
                        method.returnType.name
                    return null
                }
                return method
            }

            val booleanType = requireNotNull(Boolean::class.javaPrimitiveType)
            val intType = requireNotNull(Int::class.javaPrimitiveType)
            val voidType = java.lang.Void.TYPE

            val supportedTypeClass = loadTarget(SUPPORTED_TYPE)
            val allSupport = supportedTypeClass?.let { type ->
                runCatching {
                    check(type.isEnum) { "SupportedType is not an enum" }
                    type.enumConstants
                        ?.firstOrNull { (it as? Enum<*>)?.name == ALL_SUPPORT_ENUM }
                        ?: error("enum constant $ALL_SUPPORT_ENUM is missing")
                }.onFailure { error ->
                    missing += "$SUPPORTED_TYPE.$ALL_SUPPORT_ENUM: ${error.message}"
                }.getOrNull()
            }

            val mainOnCreate = resolveMethod(
                voidType,
                MAIN_ACTIVITY,
                "onCreate",
                Bundle::class.java,
            )
            val rootCheck = resolveMethod(
                booleanType,
                ROOT_CHECK_UTIL,
                "k",
            )
            val countryGate = resolveMethod(
                supportedTypeClass,
                UTIL,
                "J",
            )
            val cscReader = resolveMethod(
                String::class.java,
                UTIL,
                "p",
            )
            val savedSimCountryReader = resolveMethod(
                String::class.java,
                UTIL,
                "E",
            )
            val networkCountryReader = resolveMethod(
                String::class.java,
                UTIL,
                "B",
                Context::class.java,
            )
            val ageRestriction = resolveMethod(
                booleanType,
                UTIL,
                "c0",
                intType,
            )
            val sleepApneaPhoneSupport = resolveMethod(
                booleanType,
                UTIL,
                "i0",
            )

            val manufacturerField = runCatching {
                Build::class.java.getDeclaredField("MANUFACTURER").also { field ->
                    field.isAccessible = true
                    check(Modifier.isStatic(field.modifiers)) {
                        "Build.MANUFACTURER is not static"
                    }
                    check(field.type == String::class.java) {
                        "Build.MANUFACTURER is not a String"
                    }
                }
            }.onFailure { error ->
                missing += "Build.MANUFACTURER: ${error.message}"
            }.getOrNull()

            if (missing.isNotEmpty()) {
                api.log(
                    Log.WARN,
                    TAG,
                    "HealthMonitorHook skipped: incompatible target: " +
                        missing.joinToString("; "),
                )
                return@synchronized false
            }

            val mainHookTarget = checkNotNull(mainOnCreate)
            val allSupportValue = checkNotNull(allSupport)
            val manufacturer = checkNotNull(manufacturerField)

            val writable = runCatching {
                synchronized(manufacturerLock) {
                    val original = manufacturer.get(null)
                    try {
                        manufacturer.set(null, SAMSUNG_MANUFACTURER)
                        check(manufacturer.get(null) == SAMSUNG_MANUFACTURER) {
                            "Build.MANUFACTURER write did not take effect"
                        }
                    } finally {
                        manufacturer.set(null, original)
                    }
                }
            }.onFailure { error ->
                api.log(
                    Log.WARN,
                    TAG,
                    "HealthMonitorHook skipped: Build.MANUFACTURER is not writable",
                    error,
                )
            }.isSuccess
            if (!writable) return@synchronized false

            val handles = ArrayList<XposedInterface.HookHandle>(8)
            try {
                handles += installManufacturerWindow(
                    api,
                    mainHookTarget,
                    "MainActivity.onCreate",
                    manufacturer,
                )
                handles += installConstant(
                    api,
                    checkNotNull(rootCheck),
                    "ol.a.k (root/signature check)",
                    false,
                )
                handles += installConstant(
                    api,
                    checkNotNull(countryGate),
                    "util.o.J (country support)",
                    allSupportValue,
                )
                handles += installConstant(
                    api,
                    checkNotNull(cscReader),
                    "util.o.p (CSC country)",
                    spoofCountry,
                )
                handles += installConstant(
                    api,
                    checkNotNull(savedSimCountryReader),
                    "util.o.E (saved SIM country)",
                    spoofCountry,
                )
                handles += installConstant(
                    api,
                    checkNotNull(networkCountryReader),
                    "util.o.B (network country)",
                    spoofCountry,
                )
                handles += installConstant(
                    api,
                    checkNotNull(ageRestriction),
                    "util.o.c0 (age restriction)",
                    false,
                )
                handles += installConstant(
                    api,
                    checkNotNull(sleepApneaPhoneSupport),
                    "util.o.i0 (sleep apnea phone support)",
                    true,
                )
            } catch (error: Throwable) {
                for (index in handles.indices.reversed()) {
                    runCatching { handles[index].unhook() }
                        .onFailure { rollbackError ->
                            api.log(
                                Log.ERROR,
                                TAG,
                                "HealthMonitorHook rollback failed for " +
                                    handles[index].executable,
                                rollbackError,
                            )
                        }
                }
                api.log(
                    Log.ERROR,
                    TAG,
                    "HealthMonitorHook installation failed and was rolled back",
                    error,
                )
                return@synchronized false
            }

            installed = true
            api.log(
                Log.INFO,
                TAG,
                "HealthMonitorHook installed (manufacturer=Samsung, country=$spoofCountry)",
            )
            true
        }

    private fun installManufacturerWindow(
        api: XposedInterface,
        origin: Method,
        label: String,
        manufacturerField: Field,
    ): XposedInterface.HookHandle =
        api.hook(origin)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept(XposedInterface.Hooker { chain ->
                logFirstHit(api, "$label: Build.MANUFACTURER -> $SAMSUNG_MANUFACTURER")
                synchronized(manufacturerLock) {
                    val original = manufacturerField.get(null)
                    try {
                        manufacturerField.set(null, SAMSUNG_MANUFACTURER)
                        chain.proceed()
                    } finally {
                        try {
                            manufacturerField.set(null, original)
                        } catch (error: Throwable) {
                            api.log(Log.ERROR, TAG, "Failed to restore Build.MANUFACTURER", error)
                            throw error
                        }
                    }
                }
            })

    private fun installConstant(
        api: XposedInterface,
        origin: Method,
        label: String,
        value: Any?,
    ): XposedInterface.HookHandle =
        api.hook(origin)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept(XposedInterface.Hooker { _ ->
                logFirstHit(api, label)
                value
            })

    private fun logFirstHit(api: XposedInterface, label: String) {
        if (loggedHits.add(label)) {
            api.log(Log.INFO, TAG, "HealthMonitorHook hit: $label")
        }
    }
}

package dev.alt0191.shealthtweak.hook

import android.content.Context
import android.util.Log
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Makes Galaxy Watch Manager advertise a Samsung companion vendor.
 *
 * Samsung Health Monitor on the watch trusts the vendor cached by the WCS
 * extension during capability exchange. Galaxy Watch Manager 2.2.11 writes
 * Build.BRAND into that message, so non-Samsung phones are rejected before
 * the watch's blood-pressure screen opens.
 */
object CapabilityExchangeHook {
    private const val TAG = "SHealthTweak"
    private const val MESSAGE_CLASS =
        "com.samsung.android.companionservice.capability.CapabilityExchangeMessage"
    private const val COMPANION_CLASS =
        "com.samsung.android.companionservice.service.CapabilityCompanion"
    private const val VENDOR_KEY = "vender"
    private const val SAMSUNG_VENDOR = "Samsung"
    private const val DATA_FIELD = "data"
    private const val LAST_ADDRESS_FIELD = "mLastestConnectedBtAddr"
    private const val REQUEST_EXCHANGE_METHOD = "requestCapabilityExchange"

    private val installLock = Any()
    private val loggedHits = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var installed = false

    fun install(api: XposedInterface, cl: ClassLoader): Boolean = synchronized(installLock) {
        if (installed) {
            api.log(Log.INFO, TAG, "CapabilityExchangeHook already installed")
            return@synchronized true
        }

        val missing = LinkedHashSet<String>()

        val messageClass = cl.loadOrNull(MESSAGE_CLASS) ?: run {
            missing += "class $MESSAGE_CLASS"
            null
        }
        val companionClass = cl.loadOrNull(COMPANION_CLASS) ?: run {
            missing += "class $COMPANION_CLASS"
            null
        }

        val constructor = messageClass?.let { cls ->
            runCatching {
                cls.getDeclaredConstructor(Context::class.java, String::class.java).also {
                    it.isAccessible = true
                }
            }.onFailure { error ->
                missing += "$MESSAGE_CLASS.<init>(Context, String): ${error.javaClass.simpleName}"
            }.getOrNull()
        }
        val dataField = messageClass?.let { cls ->
            runCatching {
                cls.getDeclaredField(DATA_FIELD).also { field ->
                    field.isAccessible = true
                    check(Map::class.java.isAssignableFrom(field.type)) {
                        "$DATA_FIELD is not a Map"
                    }
                }
            }.onFailure { error ->
                missing += "$MESSAGE_CLASS.$DATA_FIELD: ${error.message}"
            }.getOrNull()
        }
        val connectionMethod = companionClass?.let { cls ->
            cls.declaredMethods.firstOrNull { method ->
                method.name == "onConnectionStateChanged" && method.parameterTypes.size == 2
            }?.also { method ->
                method.isAccessible = true
                if (method.returnType != java.lang.Void.TYPE) {
                    missing += "$COMPANION_CLASS.onConnectionStateChanged: unexpected return type"
                }
            } ?: run {
                missing += "$COMPANION_CLASS.onConnectionStateChanged(2 args)"
                null
            }
        }
        val addressField = companionClass?.let { cls ->
            runCatching {
                cls.getDeclaredField(LAST_ADDRESS_FIELD).also { field ->
                    field.isAccessible = true
                    check(field.type == String::class.java) {
                        "$LAST_ADDRESS_FIELD is not a String"
                    }
                }
            }.onFailure { error ->
                missing += "$COMPANION_CLASS.$LAST_ADDRESS_FIELD: ${error.message}"
            }.getOrNull()
        }
        val requestMethod = companionClass?.let { cls ->
            runCatching {
                cls.getDeclaredMethod(REQUEST_EXCHANGE_METHOD, String::class.java).also { method ->
                    method.isAccessible = true
                    check(method.returnType == java.lang.Void.TYPE) {
                        "unexpected return type"
                    }
                }
            }.onFailure { error ->
                missing += "$COMPANION_CLASS.$REQUEST_EXCHANGE_METHOD(String): ${error.message}"
            }.getOrNull()
        }

        if (missing.isNotEmpty()) {
            api.log(
                Log.WARN,
                TAG,
                "CapabilityExchangeHook skipped: incompatible target: " +
                    missing.joinToString("; "),
            )
            return@synchronized false
        }

        val handles = ArrayList<XposedInterface.HookHandle>(2)
        try {
            handles += installVendorOverride(
                api,
                checkNotNull(constructor),
                checkNotNull(dataField),
            )
            handles += installExchangeRefresh(
                api,
                checkNotNull(connectionMethod),
                checkNotNull(addressField),
                checkNotNull(requestMethod),
            )
        } catch (error: Throwable) {
            for (index in handles.indices.reversed()) {
                runCatching { handles[index].unhook() }
                    .onFailure { rollbackError ->
                        api.log(
                            Log.ERROR,
                            TAG,
                            "CapabilityExchangeHook rollback failed for " +
                                handles[index].executable,
                            rollbackError,
                        )
                    }
            }
            api.log(
                Log.ERROR,
                TAG,
                "CapabilityExchangeHook installation failed and was rolled back",
                error,
            )
            return@synchronized false
        }

        installed = true
        api.log(Log.INFO, TAG, "CapabilityExchangeHook installed (vendor=$SAMSUNG_VENDOR)")
        true
    }

    private fun installVendorOverride(
        api: XposedInterface,
        constructor: java.lang.reflect.Constructor<*>,
        dataField: Field,
    ): XposedInterface.HookHandle =
        api.hook(constructor)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept(XposedInterface.Hooker { chain ->
                val result = chain.proceed()
                val owner = chain.thisObject
                if (owner != null) {
                    runCatching {
                        @Suppress("UNCHECKED_CAST")
                        val data = dataField.get(owner) as? MutableMap<String, Any?>
                            ?: error("$DATA_FIELD is null or not mutable")
                        val previous = data[VENDOR_KEY]
                        if (overrideWatchCompanionVendor(data)) {
                            logFirstHit(api, "companion vendor $previous -> $SAMSUNG_VENDOR")
                        }
                    }.onFailure { error ->
                        if (loggedHits.add("vendor-error")) {
                            api.log(Log.ERROR, TAG, "Failed to override companion vendor", error)
                        }
                    }
                }
                result
            })

    private fun installExchangeRefresh(
        api: XposedInterface,
        connectionMethod: Method,
        addressField: Field,
        requestMethod: Method,
    ): XposedInterface.HookHandle =
        api.hook(connectionMethod)
            .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
            .intercept(XposedInterface.Hooker { chain ->
                val result = chain.proceed()
                val owner = chain.thisObject ?: return@Hooker result
                val status = chain.getArg(1)
                val connected = runCatching {
                    status.javaClass.getMethod("isConnected").invoke(status) as? Boolean ?: false
                }.getOrDefault(false)
                if (connected) {
                    val address = runCatching { addressField.get(owner) as? String }
                        .getOrNull()
                        .orEmpty()
                    if (address.isNotEmpty()) {
                        runCatching { requestMethod.invoke(owner, address) }
                            .onSuccess {
                                logFirstHit(api, "refresh capability exchange")
                            }.onFailure { error ->
                                if (loggedHits.add("refresh-error")) {
                                    api.log(
                                        Log.ERROR,
                                        TAG,
                                        "Failed to refresh watch capability exchange",
                                        error,
                                    )
                                }
                            }
                    }
                }
                result
            })

    private fun logFirstHit(api: XposedInterface, label: String) {
        if (loggedHits.add(label)) {
            api.log(Log.INFO, TAG, "CapabilityExchangeHook hit: $label")
        }
    }
}

internal fun isAcceptedWatchVendor(value: Any?): Boolean {
    val vendor = (value as? String)?.lowercase(Locale.ROOT) ?: return false
    return "samsung" in vendor || "verizon" in vendor
}

internal fun overrideWatchCompanionVendor(data: MutableMap<String, Any?>): Boolean {
    if (isAcceptedWatchVendor(data["vender"])) return false
    data["vender"] = "Samsung"
    return true
}

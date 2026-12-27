package com.example.applogger

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.util.concurrent.ConcurrentHashMap

class AppLabelResolver(context: Context) {

    private val appContext = context.applicationContext
    private val cache = ConcurrentHashMap<String, String>()

    fun resolveLabel(packageName: String): String {
        if (packageName.isBlank()) return "Unknown"
        cache[packageName]?.let { return it }

        val resolved = try {
            val pm = appContext.packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(appInfo).toString().ifBlank { fallbackLabel(packageName) }
        } catch (_: Exception) {
            fallbackLabel(packageName)
        }

        cache[packageName] = resolved
        return resolved
    }

    private fun fallbackLabel(packageName: String): String {
        val segment = packageName.substringAfterLast('.')
        if (segment.isBlank()) return packageName
        return segment.replaceFirstChar { it.uppercase() }
    }
}

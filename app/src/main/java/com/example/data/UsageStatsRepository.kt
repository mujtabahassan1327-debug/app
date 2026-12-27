package com.example.data

import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import com.example.applogger.AppLabelResolver
import com.example.applogger.PermissionStatusHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

enum class UsageRange(val label: String) {
    TODAY("Today"),
    LAST_24H("24h"),
    LAST_7D("7 Days")
}

data class AppUsageEntry(
    val packageName: String,
    val appLabel: String,
    val foregroundTimeMillis: Long,
    val lastTimeUsedMillis: Long,
    val shareFraction: Float
)

data class UsageSummary(
    val range: UsageRange = UsageRange.TODAY,
    val totalForegroundMillis: Long = 0L,
    val entries: List<AppUsageEntry> = emptyList(),
    val isPermissionGranted: Boolean = false
)

class UsageStatsRepository(
    context: Context,
    private val labelResolver: AppLabelResolver
) {
    private val appContext = context.applicationContext

    suspend fun queryUsageSummary(range: UsageRange): UsageSummary = withContext(Dispatchers.IO) {
        if (!PermissionStatusHelper.isUsageAccessGranted(appContext)) {
            return@withContext UsageSummary(
                range = range,
                isPermissionGranted = false
            )
        }

        val usm = appContext.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext UsageSummary(range = range, isPermissionGranted = true)

        val now = System.currentTimeMillis()
        val (startTime, interval) = when (range) {
            UsageRange.TODAY -> startOfTodayMillis() to UsageStatsManager.INTERVAL_DAILY
            UsageRange.LAST_24H -> (now - 24L * 60L * 60L * 1000L) to UsageStatsManager.INTERVAL_DAILY
            UsageRange.LAST_7D -> (now - 7L * 24L * 60L * 60L * 1000L) to UsageStatsManager.INTERVAL_WEEKLY
        }

        val rawStats: List<UsageStats> = runCatching {
            usm.queryUsageStats(interval, startTime, now).orEmpty()
        }.getOrDefault(emptyList())

        val aggregated = mutableMapOf<String, Pair<Long, Long>>()
        for (stat in rawStats) {
            val fg = stat.totalTimeInForeground
            if (fg <= 0L) continue
            val existing = aggregated[stat.packageName]
            val newFg = (existing?.first ?: 0L) + fg
            val newLast = maxOf(existing?.second ?: 0L, stat.lastTimeUsed)
            aggregated[stat.packageName] = newFg to newLast
        }

        val totalFg = aggregated.values.sumOf { it.first }
        val sortedEntries = aggregated.entries
            .sortedByDescending { it.value.first }
            .map { (pkg, pair) ->
                AppUsageEntry(
                    packageName = pkg,
                    appLabel = labelResolver.resolveLabel(pkg),
                    foregroundTimeMillis = pair.first,
                    lastTimeUsedMillis = pair.second,
                    shareFraction = if (totalFg > 0L) pair.first.toFloat() / totalFg.toFloat() else 0f
                )
            }

        UsageSummary(
            range = range,
            totalForegroundMillis = totalFg,
            entries = sortedEntries,
            isPermissionGranted = true
        )
    }

    companion object {
        fun startOfTodayMillis(): Long {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }
    }
}

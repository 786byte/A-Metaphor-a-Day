package com.aura.daily

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.workDataOf
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object Scheduler {
    const val TAG_MORNING = "aura_morning"
    private const val WORK_MORNING = "aura_morning_6am"
    private const val WORK_CATCHUP = "aura_catchup"
    private const val WORK_NOW = "aura_apply_now"
    const val KEY_FORCE = "force"

    /** Redraw today's lock screen in the background (after a change in settings or schedule). */
    fun applyNow(context: Context) {
        val req = OneTimeWorkRequestBuilder<WallpaperWorker>()
            .setInputData(workDataOf(KEY_FORCE to true))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NOW, ExistingWorkPolicy.REPLACE, req)
    }

    fun scheduleAll(context: Context) {
        scheduleNextMorning(context, fromWorker = false)

        // Safety net: if the phone was off or dozing at 6 AM, this sets the
        // wallpaper as soon as it can (it does nothing if already set today).
        val catchUp = PeriodicWorkRequestBuilder<WallpaperWorker>(3, TimeUnit.HOURS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_CATCHUP, ExistingPeriodicWorkPolicy.KEEP, catchUp,
        )
    }

    /** One-time job at the next 6:00 AM; each run schedules the following one. */
    fun scheduleNextMorning(context: Context, fromWorker: Boolean) {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(LocalTime.of(Library.ROLLOVER_HOUR, 0))
        if (!next.isAfter(now.plusMinutes(1))) next = next.plusDays(1)
        val delay = Duration.between(now, next).toMillis()

        val req = OneTimeWorkRequestBuilder<WallpaperWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(TAG_MORNING)
            .build()
        // From inside the running worker, REPLACE would cancel itself, so append.
        val policy = if (fromWorker) ExistingWorkPolicy.APPEND_OR_REPLACE
        else ExistingWorkPolicy.REPLACE
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_MORNING, policy, req)
    }
}

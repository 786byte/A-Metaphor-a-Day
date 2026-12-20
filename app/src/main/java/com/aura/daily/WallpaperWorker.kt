package com.aura.daily

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

class WallpaperWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val isMorningRun = tags.contains(Scheduler.TAG_MORNING)
        // The 6 AM run and "apply now" requests always redraw; the catch-up run
        // only fills in a day that was missed.
        val force = isMorningRun || inputData.getBoolean(Scheduler.KEY_FORCE, false)
        val ok = try {
            WallpaperSetter.applyToday(applicationContext, force)
        } catch (e: Exception) {
            false
        }
        if (isMorningRun) {
            Scheduler.scheduleNextMorning(applicationContext, fromWorker = true)
            // Don't retry the morning job (a retry would schedule tomorrow twice);
            // the periodic catch-up job fills in if this run failed.
            return Result.success()
        }
        return if (ok) Result.success() else Result.retry()
    }
}

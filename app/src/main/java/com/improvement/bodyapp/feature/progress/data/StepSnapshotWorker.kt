package com.improvement.bodyapp.feature.progress.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.improvement.bodyapp.data.sensors.StepCounterTracker
import com.improvement.bodyapp.domain.CalendarUtils
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit

/**
 * Periodic background worker that snapshots the hardware TYPE_STEP_COUNTER value
 * so daily step baselines survive midnight rollovers even when the app stays closed.
 */
@HiltWorker
class StepSnapshotWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val activityRepository: ActivityRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val tracker = StepCounterTracker(applicationContext)
        if (!tracker.hasStepSensor) return Result.success()

        val deferred = CompletableDeferred<Int>()
        val started = tracker.start { totalSinceBoot ->
            if (!deferred.isCompleted) {
                deferred.complete(totalSinceBoot)
            }
        }
        if (!started) return Result.success()

        try {
            val reading = withTimeoutOrNull(4_000L) { deferred.await() }
            if (reading != null) {
                activityRepository.recordHardwareStepTotal(
                    epochDay = CalendarUtils.todayEpochDay(),
                    sensorTotal = reading
                )
            }
        } finally {
            tracker.stop()
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "bodyapp_step_snapshot_periodic"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<StepSnapshotWorker>(
                6L,
                TimeUnit.HOURS
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}

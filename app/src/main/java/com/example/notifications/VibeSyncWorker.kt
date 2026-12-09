package com.example.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.Conversation
import com.example.data.UserWorkspaceDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class VibeSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val UNIQUE_WORK_NAME = "vibe_background_sync_alerts"
        private const val PREFS_NAME = "vibe_worker_prefs"
        private const val KEY_LAST_SYNC_MS = "last_sync_ms"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<VibeSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }

    override suspend fun doWork(): Result {
        val currentUser = Firebase.auth.currentUser ?: return Result.success()
        val uid = currentUser.uid
        if (uid.isBlank() || !VibeNotificationHelper.areNotificationsEnabled(applicationContext)) {
            return Result.success()
        }

        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastCheckMs = prefs.getLong(KEY_LAST_SYNC_MS, System.currentTimeMillis() - 15 * 60_000L)
        val nowMs = System.currentTimeMillis()

        return try {
            val dbId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)

            val workspace = db.collection("users").document(uid).get().await()
                .toObject(UserWorkspaceDoc::class.java)

            val alertsEnabled = workspace?.notificationsEnabled ?: true
            val discreet = workspace?.discreetNotifications ?: true
            if (!alertsEnabled) {
                prefs.edit().putLong(KEY_LAST_SYNC_MS, nowMs).apply()
                return Result.success()
            }

            val convos = db.collection("conversations")
                .whereArrayContains("memberUids", uid)
                .limit(20)
                .get()
                .await()
                .toObjects(Conversation::class.java)

            convos.filter { convo ->
                convo.isUnreadFor(uid) && convo.updatedOrder > lastCheckMs
            }.forEach { convo ->
                if (!convo.accepted) {
                    VibeNotificationHelper.notifyNewRequest(
                        context = applicationContext,
                        conversationId = convo.id,
                        senderAlias = convo.visibleDisplayName(uid),
                        contextText = convo.context,
                        discreet = discreet,
                    )
                } else {
                    VibeNotificationHelper.notifyNewMessage(
                        context = applicationContext,
                        conversationId = convo.id,
                        senderName = convo.visibleDisplayName(uid),
                        messageText = convo.preview,
                        discreet = discreet,
                    )
                }
            }

            prefs.edit().putLong(KEY_LAST_SYNC_MS, nowMs).apply()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

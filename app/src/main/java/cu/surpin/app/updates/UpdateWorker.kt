package cu.surpin.app.updates

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import cu.surpin.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

object UpdateScheduler {
    private val connected = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
    fun schedule(context: Context) {
        val work = PeriodicWorkRequestBuilder<UpdateWorker>(24, TimeUnit.HOURS).setConstraints(connected).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("surpin-update-periodic", ExistingPeriodicWorkPolicy.KEEP, work)
    }
    fun checkSoon(context: Context) {
        val work = OneTimeWorkRequestBuilder<UpdateWorker>().setConstraints(connected).build()
        WorkManager.getInstance(context).enqueueUniqueWork("surpin-update-immediate", ExistingWorkPolicy.KEEP, work)
    }
}

class UpdateWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val manager = NotificationManagerCompat.from(applicationContext)
            if (!manager.areNotificationsEnabled() || (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)) return@withContext Result.success()
            val connection = URL("https://api.github.com/repos/Telestas/surpinstore-movile/releases/latest").openConnection() as HttpURLConnection
            val body = try {
                connection.connectTimeout = 10_000; connection.readTimeout = 10_000
                connection.setRequestProperty("Accept", "application/vnd.github+json")
                connection.setRequestProperty("User-Agent", "Surpin-Android")
                when (connection.responseCode) {
                    404 -> return@withContext Result.success()
                    200 -> Unit
                    else -> return@withContext Result.retry()
                }
                connection.inputStream.use { input ->
                    val output = ByteArrayOutputStream(); val buffer = ByteArray(4096)
                    while (true) { val count = input.read(buffer); if (count < 0) break; require(output.size() + count <= 512_000); output.write(buffer, 0, count) }
                    output.toString("UTF-8")
                }
            } finally { connection.disconnect() }
            @Suppress("DEPRECATION")
            val installed = applicationContext.packageManager.getPackageInfo(applicationContext.packageName, 0).versionName ?: return@withContext Result.success()
            val version = ReleasePolicy.availableVersion(body, installed) ?: return@withContext Result.success()
            val preferences = applicationContext.getSharedPreferences("update_notifications", Context.MODE_PRIVATE)
            if (preferences.getString("last_notified", null) == version) return@withContext Result.success()
            val channelId = "surpin_updates"
            val channel = NotificationChannel(channelId, applicationContext.getString(R.string.updates_channel_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = applicationContext.getString(R.string.updates_channel_description)
            }
            val systemManager = applicationContext.getSystemService(NotificationManager::class.java)
            systemManager.createNotificationChannel(channel)
            if (systemManager.getNotificationChannel(channelId)?.importance == NotificationManager.IMPORTANCE_NONE) return@withContext Result.success()
            // The destination is fixed in the app; no link from the server is executed.
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://telestas.github.io/surpinstore-movile/"))
            val action = PendingIntent.getActivity(applicationContext, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notification = NotificationCompat.Builder(applicationContext, channelId)
                .setSmallIcon(R.drawable.ic_surpin)
                .setContentTitle(applicationContext.getString(R.string.update_available_title))
                .setContentText(applicationContext.getString(R.string.update_available_body, version))
                .setStyle(NotificationCompat.BigTextStyle().bigText(applicationContext.getString(R.string.update_available_body, version)))
                .setContentIntent(action)
                .addAction(0, applicationContext.getString(R.string.update_action), action)
                .setAutoCancel(true).build()
            manager.notify(8101, notification)
            preferences.edit().putString("last_notified", version).apply()
            Result.success()
        } catch (e: java.util.concurrent.CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

package com.scarrun.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import com.google.android.gms.location.*
import kotlin.math.max

class RunService : LifecycleService() {

    companion object {
        const val CHANNEL_ID = "run"
        const val NOTIF_ID = 42
        const val ACTION_UPDATE = "com.scarrun.app.UPDATE"
        const val ACTION_STOPPED = "com.scarrun.app.STOPPED"
        const val ACTION_ACHIEVEMENT = "com.scarrun.app.ACH"
    }

    private lateinit var fused: FusedLocationProviderClient
    private val req: LocationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
        .setMinUpdateIntervalMillis(1000L)
        .setMinUpdateDistanceMeters(5f)
        .build()

    private var startedAt = 0L
    private var distanceMeters = 0.0
    private var last: Location? = null
    private var nextMilestone = 1000 // in meters

    private lateinit var store: AchievementStore

    override fun onCreate() {
        super.onCreate()
        store = AchievementStore(this)
        fused = LocationServices.getFusedLocationProviderClient(this)
        createChannel()
        startForeground(NOTIF_ID, buildNotification("Ready"))
        startedAt = System.currentTimeMillis()
        startUpdates()
    }

    private fun startUpdates() {
        fused.requestLocationUpdates(req, callback, mainLooper)
    }

    private val callback = object: LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return
            if (last != null) {
                val d = last!!.distanceTo(loc).toDouble()
                if (d < 100) { // basic noise filter
                    distanceMeters += d
                }
            }
            last = loc
            val elapsedSec = max(1, ((System.currentTimeMillis() - startedAt) / 1000).toInt())
            val km = distanceMeters / 1000.0
            val paceSecPerKm = if (km > 0) elapsedSec / km else 0.0
            updateNotification(km)
            broadcastUpdate(km, paceSecPerKm.toFloat())
            checkMilestone()
        }
    }

    private fun checkMilestone() {
        if (distanceMeters >= nextMilestone && nextMilestone <= 500_000) {
            val km = nextMilestone / 1000
            val name = store.nameFor(km) ?: "Milestone"
            val i = Intent(ACTION_ACHIEVEMENT).putExtra("km", km).putExtra("name", name)
            sendBroadcast(i)
            nextMilestone += 1000
        }
    }

    private fun broadcastUpdate(km: Double, pace: Float) {
        val i = Intent(ACTION_UPDATE).putExtra("distance_km", km).putExtra("pace_sec_per_km", pace)
        sendBroadcast(i)
    }

    private fun updateNotification(km: Double) {
        val n = buildNotification(String.format("%.2f km", km))
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, n)
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ScarRun")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "Run Tracking", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        LocationServices.getFusedLocationProviderClient(this).removeLocationUpdates(callback)
        sendBroadcast(Intent(ACTION_STOPPED))
    }
}

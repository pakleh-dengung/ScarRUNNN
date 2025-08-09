package com.scarrun.app

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.scarrun.app.databinding.ActivityMainBinding
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private val adapter = AchievementAdapter()
    private lateinit var store: AchievementStore

    private val permList = mutableListOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ).apply {
        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
    }.toTypedArray()

    private val permLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        val granted = res.values.all { it }
        if (!granted) {
            Toast.makeText(this, "Permission required for tracking.", Toast.LENGTH_SHORT).show()
        }
    }

    private val updateReceiver = object: BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                RunService.ACTION_UPDATE -> {
                    val dist = intent.getDoubleExtra("distance_km", 0.0)
                    val paceSec = intent.getFloatExtra("pace_sec_per_km", 0f)
                    b.distance.text = String.format(Locale.US, "%.2f km", dist)
                    val min = (paceSec / 60f)
                    val whole = min.toInt()
                    val sec = ((min - whole) * 60).toInt()
                    b.pace.text = String.format(Locale.US, "%d:%02d /km", whole, sec)
                    b.status.text = getString(R.string.status_running)
                }
                RunService.ACTION_STOPPED -> b.status.text = getString(R.string.status_stopped)
                RunService.ACTION_ACHIEVEMENT -> {
                    val km = intent.getIntExtra("km", 1)
                    val name = intent.getStringExtra("name") ?: "Unlocked"
                    adapter.addItem(Achievement("Unlocked: ${km} km — ${name}", now()))
                }
            }
        }
    }

    private fun now(): String = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        store = AchievementStore(this)
        b.recycler.layoutManager = LinearLayoutManager(this)
        b.recycler.adapter = adapter

        b.btnStart.setOnClickListener { startRun() }
        b.btnStop.setOnClickListener { stopRun() }

        checkPermissions()
    }

    private fun checkPermissions() {
        val notGranted = permList.any { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (notGranted) permLauncher.launch(permList)
    }

    private fun startRun() {
        val i = Intent(this, RunService::class.java)
        ContextCompat.startForegroundService(this, i)
        Snackbar.make(b.root, "ScarRun started. Unlock those km.", Snackbar.LENGTH_SHORT).show()
    }

    private fun stopRun() {
        stopService(Intent(this, RunService::class.java))
        Snackbar.make(b.root, "ScarRun stopped.", Snackbar.LENGTH_SHORT).show()
    }

    override fun onStart() {
        super.onStart()
        registerReceiver(updateReceiver, IntentFilter().apply {
            addAction(RunService.ACTION_UPDATE)
            addAction(RunService.ACTION_STOPPED)
            addAction(RunService.ACTION_ACHIEVEMENT)
        })
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(updateReceiver)
    }
}

package com.scarrun.app

import android.content.Context
import java.io.BufferedReader

class AchievementStore(private val ctx: Context) {
    private val map = HashMap<Int, String>()

    init {
        loadFromAssets()
    }

    private fun loadFromAssets() {
        try {
            ctx.assets.open("achievements.csv").use { input ->
                BufferedReader(input.reader()).use { br ->
                    br.readLine() // header
                    var line = br.readLine()
                    while (line != null) {
                        val parts = line.split(",")
                        if (parts.size >= 2) {
                            val km = parts[0].trim().toIntOrNull()
                            val name = parts.subList(1, parts.size).joinToString(",").trim()
                            if (km != null) map[km] = name
                        }
                        line = br.readLine()
                    }
                }
            }
        } catch (_: Exception) {}
    }

    fun nameFor(km: Int): String? = map[km]
}

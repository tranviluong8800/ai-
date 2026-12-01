package com.viluong.trolyai.service

import android.content.Context
import android.content.Intent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat

class AssistantQuickSettingsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        val prefs = getSharedPreferences("viluong_assistant_prefs", Context.MODE_PRIVATE)
        val nextEnabled = !prefs.getBoolean("service_enabled", true)
        prefs.edit().putBoolean("service_enabled", nextEnabled).apply()

        val serviceIntent = Intent(this, AssistantForegroundService::class.java)
        try {
            if (nextEnabled) {
                ContextCompat.startForegroundService(this, serviceIntent)
            } else {
                stopService(serviceIntent)
            }
        } catch (_: Exception) {
        }

        syncTileState()
    }

    private fun syncTileState() {
        val tile = qsTile ?: return
        val prefs = getSharedPreferences("viluong_assistant_prefs", Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("service_enabled", true)
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (enabled) "Trợ lý AI: Bật" else "Trợ lý AI: Tắt"
        tile.updateTile()
    }
}

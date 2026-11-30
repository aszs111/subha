package com.adel.subha.keys

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.adel.subha.data.AppState

/** مربع في الإعدادات السريعة (لوحة الإشعارات) لتشغيل العدّ بزرَّي الصوت وإيقافه. */
class KeysTile : TileService() {
    override fun onStartListening() = refresh()

    override fun onClick() {
        val st = AppState.get(this)
        if (st.volumeKeys) { st.changeVolumeKeys(false); VolumeKeys.stop(this) }
        else { st.changeVolumeKeys(true); VolumeKeys.start(this) }
        refresh()
    }

    private fun refresh() {
        val t = qsTile ?: return
        val on = AppState.get(this).volumeKeys
        t.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        t.label = "سُبحة"
        if (Build.VERSION.SDK_INT >= 29) t.subtitle = if (on) "زرّا الصوت: يعدّان" else "زرّا الصوت: متوقف"
        t.updateTile()
    }
}

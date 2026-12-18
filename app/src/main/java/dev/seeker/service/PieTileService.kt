package dev.seeker.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import dev.seeker.core.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Pauses and resumes Seeker from the shade, which is the fastest kill switch. */
class PieTileService : TileService() {

    private var listeningScope: CoroutineScope? = null

    override fun onStartListening() {
        super.onStartListening()
        listeningScope?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        listeningScope = scope
        scope.launch {
            SettingsStore(applicationContext).settings.collectLatest { settings ->
                qsTile?.apply {
                    state = if (settings.enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                    label = "Seeker"
                    updateTile()
                }
            }
        }
    }

    override fun onStopListening() {
        listeningScope?.cancel()
        listeningScope = null
        super.onStopListening()
    }

    override fun onDestroy() {
        listeningScope?.cancel()
        listeningScope = null
        super.onDestroy()
    }

    override fun onClick() {
        super.onClick()
        CoroutineScope(Dispatchers.IO).launch {
            val store = SettingsStore(applicationContext)
            store.setEnabled(!store.current().enabled)
        }
    }
}

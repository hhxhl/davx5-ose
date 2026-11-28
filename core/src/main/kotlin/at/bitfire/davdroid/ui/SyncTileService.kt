/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */
package at.bitfire.davdroid.ui

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import androidx.core.content.ContextCompat
import at.bitfire.davdroid.R
import at.bitfire.davdroid.sync.worker.ManualSyncAllWorker

/** A momentary action, not a switch for automatic synchronization. */
class SyncTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val context = applicationContext
        try {
            val operation = ManualSyncAllWorker.enqueue(context)
            val result = operation.result
            result.addListener({
                val message = try {
                    result.get()
                    R.string.manual_sync_requested
                } catch (_: Exception) {
                    R.string.manual_sync_request_failed
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }, ContextCompat.getMainExecutor(context))
        } catch (_: Exception) {
            Toast.makeText(context, R.string.manual_sync_request_failed, Toast.LENGTH_SHORT).show()
        }
    }
}

/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package at.bitfire.davdroid.startup

import android.content.Context
import at.bitfire.davdroid.di.qualifier.ApplicationScope
import at.bitfire.davdroid.di.qualifier.IoDispatcher
import at.bitfire.davdroid.startup.StartupAction.Companion.PRIORITY_LAST
import android.content.pm.ShortcutManager
import android.os.Build
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Removes obsolete scheduled push work and launcher shortcuts left by earlier versions.
 */
class RemovedFeaturesCleanupAction @Inject constructor(
    @ApplicationScope private val applicationScope: CoroutineScope,
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : StartupAction {

    override val priority = PRIORITY_LAST

    override fun onAppCreate() {
        applicationScope.launch(ioDispatcher) {
            androidx.work.WorkManager.getInstance(context).cancelUniqueWork("push-registration")
            if (Build.VERSION.SDK_INT >= 25) {
                context.getSystemService<ShortcutManager>()?.let { manager ->
                    runCatching {
                        manager.disableShortcuts(listOf("syncAllAccounts"))
                        manager.removeDynamicShortcuts(listOf("syncAllAccounts"))
                    }
                }
            }
        }
    }

}

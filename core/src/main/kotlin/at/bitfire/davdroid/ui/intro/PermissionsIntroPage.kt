/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package at.bitfire.davdroid.ui.intro

import android.content.Context
import androidx.compose.runtime.Composable
import at.bitfire.davdroid.permissions.PermissionUtils
import at.bitfire.davdroid.permissions.PermissionUtils.CALENDAR_PERMISSIONS
import at.bitfire.davdroid.permissions.PermissionUtils.CONTACT_PERMISSIONS
import at.bitfire.davdroid.permissions.PermissionUtils.requiredPermissions
import at.bitfire.synctools.storage.TaskProvider
import at.bitfire.davdroid.ui.PermissionsScreen
import at.bitfire.davdroid.ui.PermissionsViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class PermissionsIntroPage @Inject constructor(
    @ApplicationContext private val context: Context
): IntroPage() {

    var model: PermissionsViewModel? = null

    override fun getShowPolicy(): ShowPolicy {
        // show PermissionsFragment as intro fragment when no permissions are granted
        val taskPermissions = TaskProvider.ProviderName.entries
            .filter { TaskProvider.isAvailable(context, it) }
            .flatMap { it.requiredPermissions() }
        val permissions = CONTACT_PERMISSIONS + CALENDAR_PERMISSIONS + taskPermissions
        return if (PermissionUtils.haveAnyPermission(context, permissions))
            ShowPolicy.DONT_SHOW
        else
            ShowPolicy.SHOW_ALWAYS
    }

    @Composable
    override fun ComposePage() {
        PermissionsScreen()
    }

}
/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package at.bitfire.davdroid.permissions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.getSystemService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import at.bitfire.davdroid.R
import at.bitfire.davdroid.util.broadcastReceiverFlow
import at.bitfire.synctools.storage.TaskProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.logging.Logger

object PermissionUtils {

    /** There's an undocumented intent that is sent when the battery optimization whitelist changes. */
    const val ACTION_POWER_SAVE_WHITELIST_CHANGED = "android.os.action.POWER_SAVE_WHITELIST_CHANGED"

    val CONTACT_PERMISSIONS = if (
        // MANAGE_CONTACTS is introduced in Android 17 QPR 2, so we have to check the full version code
        Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.CINNAMON_BUN_2
    ) listOf(
        RequiredPermission(
            Manifest.permission.MANAGE_CONTACTS,
            isRuntime = false,
            specialAccessOperation = RequiredPermission.SpecialAccessOperation(
                message = { ctx ->
                    val appName = ctx.getString(R.string.app_name)
                    ctx.getString(R.string.permissions_contacts_manage_toast, appName)
                }
            ) { context ->
                val uri = Uri.fromParts("package", context.packageName, null)
                Intent(Settings.ACTION_MANAGE_CONTACTS, uri)
            }
        )
    ) else listOf(
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.WRITE_CONTACTS
    ).asRuntimePermissions()
    val CALENDAR_PERMISSIONS = listOf(
        Manifest.permission.READ_CALENDAR,
        Manifest.permission.WRITE_CALENDAR
    ).asRuntimePermissions()

    val POST_NOTIFICATIONS_PERMISSIONS = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> listOf(Manifest.permission.POST_NOTIFICATIONS)
        else -> emptyList()
    }.asRuntimePermissions()

    val ACCESS_LOCAL_NETWORK_PERMISSIONS = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN -> listOf(Manifest.permission.ACCESS_LOCAL_NETWORK)
        else -> emptyList()
    }.asRuntimePermissions()

    /**
     * Checks whether at least one of the given permissions is granted.
     *
     * @param context context to check
     * @param permissions array of permissions to check
     *
     * @return whether at least one of [permissions] is granted
     */
    fun haveAnyPermission(context: Context, permissions: List<RequiredPermission>) = permissions.any { it.isGranted(context) }

    /**
     * Checks whether all given permissions are granted.
     *
     * @param context context to check
     * @param permissions array of permissions to check
     *
     * @return whether all [permissions] are granted
     */
    fun havePermissions(context: Context, permissions: List<RequiredPermission>) = permissions.all { it.isGranted(context) }

    fun showAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null))
        if (intent.resolveActivity(context.packageManager) != null)
            context.startActivity(intent)
        else
            Logger.getGlobal().warning("App settings Intent not resolvable")
    }

    /**
     * Converts a list of Android permission [android.Manifest.permission] into a list of [RequiredPermission].
     *
     * The list is not checked, so it's the caller's responsibility to make sure the given permissions are valid.
     */
    fun List<String>.asRuntimePermissions() = map { RequiredPermission(it) }

    /**
     * Converts the [permissions] list into [RequiredPermission].
     */
    fun TaskProvider.ProviderName.requiredPermissions(): List<RequiredPermission> {
        return permissions.asRuntimePermissions()
    }

}
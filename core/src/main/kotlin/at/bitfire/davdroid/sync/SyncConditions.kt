/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package at.bitfire.davdroid.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.getSystemService
import at.bitfire.davdroid.settings.AccountSettings
import at.bitfire.davdroid.ui.NotificationRegistry
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.logging.Level
import java.util.logging.Logger

/**
 * Provides methods to check whether a sync shall be run for a given account.
 */
class SyncConditions @AssistedInject constructor(
    @Assisted private val accountSettings: AccountSettings,
    @ApplicationContext private val context: Context,
    private val logger: Logger,
    private val notificationRegistry: NotificationRegistry
) {

    @AssistedFactory
    interface Factory {
        fun create(accountSettings: AccountSettings): SyncConditions
    }


    /**
     * Checks whether we are connected to the Internet.
     *
     * On API 26+ devices, if a VPN is used, WorkManager might start the SyncWorker without an
     * Internet connection (because [NetworkCapabilities.NET_CAPABILITY_VALIDATED] is always set for VPN connections).
     * To prevent the start without internet access, we don't check for VPN connections by default
     * (by using [NetworkCapabilities.NET_CAPABILITY_NOT_VPN]).
     *
     * However in special occasions (when syncing over a VPN without validated Internet on the
     * underlying connection) we do not want to exclude VPNs.
     *
     * This method uses [AccountSettings.getIgnoreVpns]: if `true`, it filters VPN connections in the Internet check;
     * `false` allows them as valid connection.
     *
     * @return whether we are connected to the Internet
     */
    internal fun internetAvailable(): Boolean {
        val connectivityManager = context.getSystemService<ConnectivityManager>()!!
        @Suppress("DEPRECATION")
        return connectivityManager.allNetworks.any { network ->
            val capabilities = connectivityManager.getNetworkCapabilities(network)
            logger.log(
                Level.FINE, "Looking for validated Internet over this connection.",
                arrayOf(connectivityManager.getNetworkInfo(network), capabilities)
            )

            if (capabilities != null) {
                if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                    logger.fine("Missing network capability: INTERNET")
                    return@any false
                }

                if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) {
                    logger.fine("Missing network capability: VALIDATED")
                    return@any false
                }

                val ignoreVpns = accountSettings.getIgnoreVpns()
                if (ignoreVpns)
                    if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)) {
                        logger.fine("Missing network capability: NOT_VPN")
                        return@any false
                    }

                logger.fine("This connection can be used.")
                /* return@any */ true
            } else
            // no network capabilities available, we can't use this connection
            /* return@any */ false
        }
    }

    /**
     * Checks whether we are connected to validated WiFi
     */
    internal fun wifiAvailable(): Boolean {
        val connectivityManager = context.getSystemService<ConnectivityManager>()!!
        @Suppress("DEPRECATION")
        connectivityManager.allNetworks.forEach { network ->
            connectivityManager.getNetworkCapabilities(network)?.let { capabilities ->
                if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                    capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
                    return true
            }
        }
        return false
    }

    /**
     * Checks whether user imposed sync conditions from settings are met:
     * - Sync only on WiFi?
     *
     * @return *true* if conditions are met; *false* if not
     */
    fun wifiConditionsMet(): Boolean {
        // May we sync without WiFi?
        if (!accountSettings.getSyncWifiOnly())
            return true     // yes, continue

        // WiFi required, is it available?
        if (!wifiAvailable()) {
            logger.info("Not on connected WiFi, stopping")
            return false
        }
        return true
    }

}
/*
 * SPDX-FileCopyrightText: 2026 Albert Vaca Cintora <albertvaka@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.plugins.share

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.ActionBar
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import org.kde.kdeconnect.BackgroundService
import org.kde.kdeconnect.Device
import org.kde.kdeconnect.KdeConnect
import org.kde.kdeconnect.base.BaseActivity
import org.kde.kdeconnect.helpers.IntentHelper
import org.kde.kdeconnect.plugins.Plugin
import org.kde.kdeconnect.ui.compose.KdeTheme
import org.kde.kdeconnect.ui.compose.extensions.device.toUiModel
import org.kde.kdeconnect.ui.compose.model.device.DeviceUiModel
import org.kde.kdeconnect.ui.compose.screen.share.ShareScreen
import org.kde.kdeconnect_tp.R
import org.kde.kdeconnect_tp.databinding.ActivityShareBinding

class ShareActivity : BaseActivity<ActivityShareBinding>() {

    override val binding: ActivityShareBinding by lazy { ActivityShareBinding.inflate(layoutInflater) }

    override val isScrollable: Boolean = true

    private var isRefreshing by mutableStateOf(value = false)
    private var uiDevices by mutableStateOf<List<DeviceUiModel>>(value = emptyList())
    private var intentHasUrl by mutableStateOf(value = false)
    private var shareStarted = false
    private var isDirectSending by mutableStateOf(value = false)

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        val inflater = menuInflater
        inflater.inflate(R.menu.refresh, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return if (item.itemId == R.id.menu_refresh) {
            refreshDevicesAction()
            true
        } else {
            super.onOptionsItemSelected(item)
        }
    }

    private fun refreshDevicesAction() {
        isRefreshing = true

        BackgroundService.ForceRefreshConnections(context = this)

        binding.devicesListLayout.composeView.postDelayed({
            isRefreshing = false
        }, 1500)
    }

    private fun isDirectShareAliasIntent(intent: Intent): Boolean =
        intent.component?.className == DIRECT_SHARE_ALIAS_CLASS

    private fun resolveTargetDeviceId(intent: Intent): String? {
        var deviceId = intent.getStringExtra(EXTRA_DEVICE_ID)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && deviceId == null) {
            deviceId = intent.getStringExtra(Intent.EXTRA_SHORTCUT_ID)
        }
        if (deviceId != null) return deviceId

        val forceAutoSend = isDirectShareAliasIntent(intent) ||
            ShareSettingsFragment.isAutoSendSingleDeviceEnabled(this)
        return SharePlugin.resolveSingleConnectedDeviceId(
            devices = KdeConnect.getInstance().devices.values,
            autoSendEnabled = forceAutoSend,
        )
    }

    private fun updateDeviceList() {
        val intent = intent
        val action = intent.action
        if (Intent.ACTION_SEND != action && Intent.ACTION_SEND_MULTIPLE != action) {
            finish()
            return
        }
        val autoTargetId = resolveTargetDeviceId(intent)
        if (autoTargetId != null) {
            shareToDeviceAndFinish(autoTargetId, intent, showSendingToast = true)
            return
        }
        val devices = KdeConnect.getInstance().devices.values
        this.intentHasUrl = IntentHelper.parseIntentUrls(intent).isNotEmpty()
        val sharePluginKey = Plugin.getPluginKey(SharePlugin::class.java)
        this.uiDevices = devices
            .filter { device -> device.isPaired && (intentHasUrl || device.isReachable) && device.isPluginEnabled(sharePluginKey) }
            .map { it.toUiModel() }
    }

    private fun shareToDeviceAndFinish(
        deviceId: String,
        intent: Intent,
        showSendingToast: Boolean = false,
    ) {
        // Prevent sharing twice
        if (shareStarted) return
        shareStarted = true
        isDirectSending = true

        val device = KdeConnect.getInstance().getDevice(id = deviceId)
        if (device == null) {
            Toast.makeText(this, getString(R.string.unknown_device), Toast.LENGTH_LONG ).show()
            finish()
        } else if (!device.isReachable) {
            // Store the URL to be delivered once device becomes online
            val urls = IntentHelper.parseIntentUrls(intent)
            if (urls.isNotEmpty()) {
                storeUrlForFutureDelivery(device, urls.toSet())
            } else {
                Toast.makeText(this, getString(R.string.error_not_reachable), Toast.LENGTH_LONG).show()
            }
            finish()
        } else {
            if (showSendingToast) {
                Toast.makeText(this, getString(R.string.share_sending_to, device.name), Toast.LENGTH_SHORT).show()
            }
            device.getPlugin<SharePlugin>()?.share(intent) {
                runOnUiThread(this::finish)
            } ?: finish()
        }
    }

    private fun storeUrlForFutureDelivery(
        device: Device,
        urls: Set<String>
    ) {
        val mSharedPrefs = PreferenceManager.getDefaultSharedPreferences(this)
        val key = KEY_UNREACHABLE_URL_LIST + device.deviceId
        val existingUrls = mSharedPrefs.getStringSet(key, null) ?: emptySet()
        mSharedPrefs.edit { putStringSet(key, urls + existingUrls) }
        Toast.makeText(this, getString(R.string.unreachable_share_toast), Toast.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        shareStarted = savedInstanceState?.getBoolean(KEY_SHARE_STARTED) ?: false
        if (shareStarted || resolveTargetDeviceId(intent) != null) {
            isDirectSending = true
        }

        setSupportActionBar(binding.toolbarLayout.toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            displayOptions =
                ActionBar.DISPLAY_SHOW_HOME or ActionBar.DISPLAY_SHOW_TITLE or ActionBar.DISPLAY_SHOW_CUSTOM
        }

        binding.devicesListLayout.composeView.setContent {
            KdeTheme(this) {
                if (!isDirectSending) {
                    ShareScreen(
                        devices = uiDevices,
                        intentHasUrl = intentHasUrl,
                        isRefreshing = isRefreshing,
                        onDeviceClick = { deviceId ->
                            shareToDeviceAndFinish(
                                deviceId = deviceId,
                                intent = intent
                            )
                        },
                        onRefresh = { refreshDevicesAction() }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()

        val intent = intent
        val action = intent.action
        if (Intent.ACTION_SEND != action && Intent.ACTION_SEND_MULTIPLE != action) {
            finish()
            return
        }

        val targetDeviceId = resolveTargetDeviceId(intent)
        if (targetDeviceId != null) {
            val isExplicitShortcut = intent.getStringExtra(EXTRA_DEVICE_ID) != null ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && intent.getStringExtra(Intent.EXTRA_SHORTCUT_ID) != null)
            shareToDeviceAndFinish(targetDeviceId, intent, showSendingToast = !isExplicitShortcut)
        } else {
            KdeConnect.getInstance().addDeviceListChangedCallback("ShareActivity") {
                runOnUiThread { updateDeviceList() }
            }
            BackgroundService.ForceRefreshConnections(context = this) // force a network re-discover
            updateDeviceList()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_SHARE_STARTED, shareStarted)
    }

    override fun onStop() {
        KdeConnect.getInstance().removeDeviceListChangedCallback("ShareActivity")
        super.onStop()
    }

    companion object {
        const val EXTRA_DEVICE_ID = "deviceId"
        private const val DIRECT_SHARE_ALIAS_CLASS = "org.kde.kdeconnect.plugins.share.DirectShareActivity"
        private const val KEY_UNREACHABLE_URL_LIST = "key_unreachable_url_list"
        private const val KEY_SHARE_STARTED = "share_started"
    }
}

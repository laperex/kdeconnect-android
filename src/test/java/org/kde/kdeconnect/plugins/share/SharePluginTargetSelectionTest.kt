/*
 * SPDX-FileCopyrightText: 2026 KDE Connect Contributors
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.plugins.share

import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.kde.kdeconnect.Device
import org.kde.kdeconnect.plugins.Plugin

class SharePluginTargetSelectionTest {

    private val sharePluginKey = Plugin.getPluginKey(SharePlugin::class.java)

    private fun mockDevice(
        id: String,
        isPaired: Boolean = true,
        isReachable: Boolean = true,
        shareEnabled: Boolean = true,
    ): Device = mockk {
        every { deviceId } returns id
        every { this@mockk.isPaired } returns isPaired
        every { this@mockk.isReachable } returns isReachable
        every { isPluginEnabled(sharePluginKey) } returns shareEnabled
    }

    @Test
    fun `returns null when no devices exist`() {
        val result = SharePlugin.resolveSingleConnectedDeviceId(emptyList(), autoSendEnabled = true)
        assertNull(result)
    }

    @Test
    fun `returns deviceId when exactly one connected shareable device exists`() {
        val device = mockDevice("device-1")
        val result = SharePlugin.resolveSingleConnectedDeviceId(listOf(device), autoSendEnabled = true)
        assertEquals("device-1", result)
    }

    @Test
    fun `returns null when two connected shareable devices exist`() {
        val devices = listOf(mockDevice("device-1"), mockDevice("device-2"))
        val result = SharePlugin.resolveSingleConnectedDeviceId(devices, autoSendEnabled = true)
        assertNull(result)
    }

    @Test
    fun `returns connected device when another paired device is unreachable`() {
        val devices = listOf(
            mockDevice("connected-1", isReachable = true),
            mockDevice("offline-2", isReachable = false),
        )
        val result = SharePlugin.resolveSingleConnectedDeviceId(devices, autoSendEnabled = true)
        assertEquals("connected-1", result)
    }

    @Test
    fun `ignores unpaired and share-disabled devices`() {
        val devices = listOf(
            mockDevice("connected-1"),
            mockDevice("unpaired-2", isPaired = false),
            mockDevice("disabled-3", shareEnabled = false),
        )
        val connected = SharePlugin.connectedShareableDevices(devices)
        assertEquals(listOf("connected-1"), connected.map { it.deviceId })
        assertEquals("connected-1", SharePlugin.resolveSingleConnectedDeviceId(devices, autoSendEnabled = true))
    }

    @Test
    fun `returns null when autoSendEnabled is false`() {
        val device = mockDevice("device-1")
        val result = SharePlugin.resolveSingleConnectedDeviceId(listOf(device), autoSendEnabled = false)
        assertNull(result)
    }
}

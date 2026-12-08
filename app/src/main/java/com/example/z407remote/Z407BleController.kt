package com.example.z407remote

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.util.UUID

class Z407BleController(
    private val context: Context,
    private val onLog: (String) -> Unit,
    private val onResponseReceived: (hex: String, bytes: ByteArray) -> Unit,
    private val onConnectionStateChanged: (connected: Boolean) -> Unit,
    private val onNotificationsReady: (ready: Boolean) -> Unit = {},
) {

    companion object {
        const val TARGET_MAC = "D3:81:93:95:6C:C4"

        val SERVICE_UUID: UUID = UUID.fromString("0000fdc2-0000-1000-8000-00805f9b34fb")
        val NOTIFY_CHAR_UUID: UUID = UUID.fromString("b84ac9c6-29c5-46d4-bba1-9d534784330f")
        val WRITE_CHAR_UUID: UUID = UUID.fromString("c2e758b9-0e78-41e0-b0cb-98a593193fc5")
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

        // Handshake
        val CMD_HANDSHAKE_1 = byteArrayOf(0x84.toByte(), 0x05.toByte())
        val CMD_HANDSHAKE_2 = byteArrayOf(0x84.toByte(), 0x00.toByte())

        // Volume, Bass & Playback
        val CMD_VOL_UP = byteArrayOf(0x80.toByte(), 0x02.toByte())
        val CMD_VOL_DOWN = byteArrayOf(0x80.toByte(), 0x03.toByte())
        val CMD_BASS_UP = byteArrayOf(0x80.toByte(), 0x00.toByte())
        val CMD_BASS_DOWN = byteArrayOf(0x80.toByte(), 0x01.toByte())
        val CMD_PLAY_PAUSE = byteArrayOf(0x80.toByte(), 0x04.toByte())
        val CMD_NEXT_TRACK = byteArrayOf(0x80.toByte(), 0x05.toByte())
        val CMD_PREV_TRACK = byteArrayOf(0x80.toByte(), 0x06.toByte())

        // Input Source Selection (AUX = 81-02, USB = 81-03)
        val CMD_INPUT_BT = byteArrayOf(0x81.toByte(), 0x01.toByte())
        val CMD_INPUT_AUX = byteArrayOf(0x81.toByte(), 0x02.toByte())
        val CMD_INPUT_USB = byteArrayOf(0x81.toByte(), 0x03.toByte())

        // System Tones
        val CMD_TONE_1 = byteArrayOf(0x85.toByte(), 0x01.toByte())
        val CMD_TONE_2 = byteArrayOf(0x85.toByte(), 0x02.toByte())
        val CMD_TONE_3 = byteArrayOf(0x85.toByte(), 0x03.toByte())
        val CMD_UNKNOWN_1 = byteArrayOf(0x85.toByte(), 0x00.toByte())

        // Sensitive System Commands
        val CMD_PAIRING = byteArrayOf(0x82.toByte(), 0x00.toByte())
        val CMD_FACTORY_RESET = byteArrayOf(0x83.toByte(), 0x00.toByte())
    }

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val mainHandler = Handler(Looper.getMainLooper())

    private var gatt: BluetoothGatt? = null
    private var writeCharacteristic: BluetoothGattCharacteristic? = null
    private var notifyCharacteristic: BluetoothGattCharacteristic? = null

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun connect(macAddress: String = TARGET_MAC) {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            onLog("Error: Bluetooth is turned off or unavailable.")
            onConnectionStateChanged(false)
            return
        }

        val normalizedMac = macAddress.trim().uppercase()
        val device: BluetoothDevice = try {
            adapter.getRemoteDevice(normalizedMac)
        } catch (e: IllegalArgumentException) {
            onLog("Error: Invalid MAC address: $normalizedMac")
            onConnectionStateChanged(false)
            return
        }

        closeGattInternal()
        onLog("Connecting BLE (TRANSPORT_LE) to $normalizedMac ...")

        try {
            gatt = device.connectGatt(
                context,
                false,
                gattCallback,
                BluetoothDevice.TRANSPORT_LE,
            )
            if (gatt == null) {
                onLog("Error: Failed to create GATT connection.")
                onConnectionStateChanged(false)
            }
        } catch (se: SecurityException) {
            onLog("Error: Missing Bluetooth permission (${se.message}).")
            onConnectionStateChanged(false)
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        if (gatt != null) {
            onLog("Disconnecting GATT...")
        }
        closeGattInternal()
        onNotificationsReady(false)
        onConnectionStateChanged(false)
    }

    @SuppressLint("MissingPermission")
    private fun closeGattInternal() {
        mainHandler.removeCallbacksAndMessages(null)
        gatt?.let { currentGatt ->
            try {
                currentGatt.disconnect()
                currentGatt.close()
            } catch (_: SecurityException) {
                // Ignore if permission was revoked while disconnecting
            }
        }
        gatt = null
        writeCharacteristic = null
        notifyCharacteristic = null
    }

    @SuppressLint("MissingPermission")
    fun sendCommand(command: ByteArray, label: String = "") {
        val currentGatt = gatt
        val targetChar = writeCharacteristic
        if (currentGatt == null || targetChar == null) {
            onLog("Error: Write characteristic (c2e758b9-...) is not ready.")
            return
        }

        val hexStr = command.toHexString()
        val info = if (label.isNotEmpty()) "$label ($hexStr)" else hexStr

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val writeType =
                    if ((targetChar.properties and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0) {
                        BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                    } else {
                        BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                    }
                val status = currentGatt.writeCharacteristic(targetChar, command, writeType)
                onLog("TX $info -> status=$status")
            } else {
                @Suppress("DEPRECATION")
                targetChar.value = command
                @Suppress("DEPRECATION")
                val started = currentGatt.writeCharacteristic(targetChar)
                onLog("TX $info -> started=$started")
            }
        } catch (se: SecurityException) {
            onLog("Error sending command (missing permission): ${se.message}")
        }
    }

    fun sendHandshake() {
        sendCommand(CMD_HANDSHAKE_1, "HANDSHAKE_1")
        mainHandler.postDelayed({
            sendCommand(CMD_HANDSHAKE_2, "HANDSHAKE_2")
        }, 150L)
    }

    @SuppressLint("MissingPermission")
    private fun enableNotifications(
        currentGatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
    ) {
        try {
            currentGatt.setCharacteristicNotification(characteristic, true)
            val descriptor = characteristic.getDescriptor(CCCD_UUID)
            if (descriptor == null) {
                onLog("Warning: Descriptor 0x2902 not found.")
                return
            }

            val enableValue = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                currentGatt.writeDescriptor(descriptor, enableValue)
            } else {
                @Suppress("DEPRECATION")
                descriptor.value = enableValue
                @Suppress("DEPRECATION")
                currentGatt.writeDescriptor(descriptor)
            }
            onLog("Enabling notifications on b84ac9c6-... (0x2902 = 01-00)...")
        } catch (se: SecurityException) {
            onLog("Error enabling notifications: ${se.message}")
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {

        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                onLog("Error: Connection status=$status, newState=$newState")
                closeGattInternal()
                onNotificationsReady(false)
                onConnectionStateChanged(false)
                return
            }

            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    onLog("Connected. Discovering GATT services...")
                    onConnectionStateChanged(true)
                    try {
                        gatt.discoverServices()
                    } catch (se: SecurityException) {
                        onLog("Error discovering services: ${se.message}")
                    }
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    onLog("Disconnected.")
                    closeGattInternal()
                    onNotificationsReady(false)
                    onConnectionStateChanged(false)
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                onLog("Error: Service discovery failed (status=$status)")
                return
            }

            val service = gatt.getService(SERVICE_UUID)
            if (service == null) {
                onLog("Error: Service 0xFDC2 not found.")
                return
            }

            notifyCharacteristic = service.getCharacteristic(NOTIFY_CHAR_UUID)
            writeCharacteristic = service.getCharacteristic(WRITE_CHAR_UUID)

            if (notifyCharacteristic == null || writeCharacteristic == null) {
                onLog("Error: Required characteristics missing in service 0xFDC2.")
                return
            }

            onLog("Found service 0xFDC2 and characteristics.")
            enableNotifications(gatt, notifyCharacteristic!!)
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int,
        ) {
            if (descriptor.uuid == CCCD_UUID) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    onLog("Notifications enabled on b84ac9c6-....")
                    onNotificationsReady(true)
                } else {
                    onLog("Error enabling notifications: status=$status")
                    onNotificationsReady(false)
                }
            }
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            if (characteristic.uuid == WRITE_CHAR_UUID) {
                onLog("Write ack on c2e758b9-...: status=$status")
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            if (characteristic.uuid == NOTIFY_CHAR_UUID) {
                val hex = value.toHexString()
                onLog("RX $hex")
                onResponseReceived(hex, value)
            }
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                @Suppress("DEPRECATION")
                val data = characteristic.value ?: return
                if (characteristic.uuid == NOTIFY_CHAR_UUID) {
                    val hex = data.toHexString()
                    onLog("RX $hex")
                    onResponseReceived(hex, data)
                }
            }
        }
    }

    private fun ByteArray.toHexString(): String =
        joinToString("-") { String.format(java.util.Locale.US, "%02X", it.toInt() and 0xFF) }
}

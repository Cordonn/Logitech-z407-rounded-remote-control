package com.example.z407remote

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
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

        private const val SCAN_TIMEOUT_MS = 2200L
        private const val CONNECT_TIMEOUT_MS = 7500L
        private const val DISCOVERY_TIMEOUT_MS = 5000L
        private const val WRITE_TIMEOUT_MS = 450L
    }

    private data class QueuedWrite(
        val command: ByteArray,
        val label: String,
    )

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var gatt: BluetoothGatt? = null

    @Volatile
    private var writeCharacteristic: BluetoothGattCharacteristic? = null

    @Volatile
    private var notifyCharacteristic: BluetoothGattCharacteristic? = null

    @Volatile
    private var activeScanner: BluetoothLeScanner? = null

    @Volatile
    private var activeScanCallback: ScanCallback? = null

    @Volatile
    private var discoveryRetriedForCache = false

    private val writeLock = Any()
    private val writeQueue = ArrayDeque<QueuedWrite>()
    private var isWriteInFlight = false

    private val connectTimeoutRunnable = Runnable {
        onLog("Connection timeout; resetting GATT to retry...")
        closeGattInternal()
        onNotificationsReady(false)
        onConnectionStateChanged(false)
    }

    private val discoveryTimeoutRunnable = Runnable {
        onLog("Service discovery timeout; resetting GATT to retry...")
        closeGattInternal()
        onNotificationsReady(false)
        onConnectionStateChanged(false)
    }

    private val writeTimeoutRunnable = Runnable {
        synchronized(writeLock) {
            isWriteInFlight = false
        }
        drainWriteQueue()
    }

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    private fun hasScanPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            false
        }

    @SuppressLint("MissingPermission")
    fun connect(
        macAddress: String = TARGET_MAC,
        tryScanFirst: Boolean = false,
    ) {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            onLog("Error: Bluetooth is turned off or unavailable.")
            onNotificationsReady(false)
            onConnectionStateChanged(false)
            return
        }

        val normalizedMac = macAddress.trim().uppercase()
        val fallbackDevice: BluetoothDevice = try {
            adapter.getRemoteDevice(normalizedMac)
        } catch (_: IllegalArgumentException) {
            onLog("Error: Invalid MAC address: $normalizedMac")
            onNotificationsReady(false)
            onConnectionStateChanged(false)
            return
        }

        closeGattInternal()

        val scanner = if (tryScanFirst && hasScanPermission()) adapter.bluetoothLeScanner else null
        if (scanner != null) {
            startTargetedScanThenConnect(scanner, normalizedMac, fallbackDevice)
        } else {
            connectToDevice(fallbackDevice, normalizedMac)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startTargetedScanThenConnect(
        scanner: BluetoothLeScanner,
        normalizedMac: String,
        fallbackDevice: BluetoothDevice,
    ) {
        onLog("Scanning BLE for $normalizedMac ...")
        val filter = ScanFilter.Builder()
            .setDeviceAddress(normalizedMac)
            .build()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        var completed = false
        val scanTimeoutRunnable = Runnable {
            if (completed) return@Runnable
            completed = true
            stopScanInternal()
            onLog("Scan window complete; forcing direct BLE connect to $normalizedMac ...")
            connectToDevice(fallbackDevice, normalizedMac)
        }

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                if (completed) return
                completed = true
                mainHandler.removeCallbacks(scanTimeoutRunnable)
                stopScanInternal()
                onLog("Discovered $normalizedMac via BLE scan; connecting...")
                connectToDevice(result.device, normalizedMac)
            }

            override fun onScanFailed(errorCode: Int) {
                if (completed) return
                completed = true
                mainHandler.removeCallbacks(scanTimeoutRunnable)
                stopScanInternal()
                onLog("BLE scan failed ($errorCode); falling back to direct connect...")
                connectToDevice(fallbackDevice, normalizedMac)
            }
        }

        activeScanner = scanner
        activeScanCallback = callback
        try {
            scanner.startScan(listOf(filter), settings, callback)
            mainHandler.postDelayed(scanTimeoutRunnable, SCAN_TIMEOUT_MS)
        } catch (se: SecurityException) {
            stopScanInternal()
            onLog("Scan permission unavailable; using direct connect...")
            connectToDevice(fallbackDevice, normalizedMac)
        } catch (_: Exception) {
            stopScanInternal()
            connectToDevice(fallbackDevice, normalizedMac)
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectToDevice(device: BluetoothDevice, normalizedMac: String) {
        onLog("Connecting BLE (TRANSPORT_LE) to $normalizedMac ...")
        discoveryRetriedForCache = false
        mainHandler.removeCallbacks(connectTimeoutRunnable)
        mainHandler.postDelayed(connectTimeoutRunnable, CONNECT_TIMEOUT_MS)

        try {
            val createdGatt = device.connectGatt(
                context,
                false,
                gattCallback,
                BluetoothDevice.TRANSPORT_LE,
            )
            gatt = createdGatt
            if (createdGatt == null) {
                mainHandler.removeCallbacks(connectTimeoutRunnable)
                onLog("Error: Failed to create GATT connection.")
                onNotificationsReady(false)
                onConnectionStateChanged(false)
            }
        } catch (se: SecurityException) {
            mainHandler.removeCallbacks(connectTimeoutRunnable)
            onLog("Error: Missing Bluetooth permission (${se.message}).")
            onNotificationsReady(false)
            onConnectionStateChanged(false)
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopScanInternal() {
        val scanner = activeScanner
        val callback = activeScanCallback
        activeScanner = null
        activeScanCallback = null
        if (scanner != null && callback != null) {
            try {
                scanner.stopScan(callback)
            } catch (_: Exception) {
                // Ignore if adapter was turned off
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        if (gatt != null || activeScanCallback != null) {
            onLog("Disconnecting GATT...")
        }
        closeGattInternal()
        onNotificationsReady(false)
        onConnectionStateChanged(false)
    }

    @SuppressLint("MissingPermission")
    private fun closeGattInternal() {
        mainHandler.removeCallbacksAndMessages(null)
        stopScanInternal()
        synchronized(writeLock) {
            writeQueue.clear()
            isWriteInFlight = false
        }
        gatt?.let { currentGatt ->
            try {
                currentGatt.disconnect()
                currentGatt.close()
            } catch (_: SecurityException) {
                // Ignore if permission was revoked while disconnecting
            } catch (_: Exception) {
                // Ignore GATT close errors
            }
        }
        gatt = null
        writeCharacteristic = null
        notifyCharacteristic = null
    }

    private fun refreshDeviceCache(targetGatt: BluetoothGatt): Boolean =
        try {
            val method = targetGatt.javaClass.getMethod("refresh")
            (method.invoke(targetGatt) as? Boolean) ?: false
        } catch (_: Exception) {
            false
        }

    fun sendCommand(command: ByteArray, label: String = "") {
        val currentGatt = gatt
        val targetChar = writeCharacteristic
        if (currentGatt == null || targetChar == null) {
            onLog("Error: Write characteristic (c2e758b9-...) is not ready.")
            return
        }
        synchronized(writeLock) {
            writeQueue.addLast(QueuedWrite(command.copyOf(), label))
        }
        drainWriteQueue()
    }

    fun sendHandshake() {
        sendCommand(CMD_HANDSHAKE_1, "HANDSHAKE_1")
        sendCommand(CMD_HANDSHAKE_2, "HANDSHAKE_2")
    }

    @SuppressLint("MissingPermission")
    private fun drainWriteQueue() {
        val nextWrite: QueuedWrite
        synchronized(writeLock) {
            if (isWriteInFlight || writeQueue.isEmpty()) return
            nextWrite = writeQueue.removeFirst()
            isWriteInFlight = true
        }

        val currentGatt = gatt
        val targetChar = writeCharacteristic
        if (currentGatt == null || targetChar == null) {
            synchronized(writeLock) {
                writeQueue.clear()
                isWriteInFlight = false
            }
            onLog("Error: Write characteristic (c2e758b9-...) is not ready.")
            return
        }

        val hexStr = nextWrite.command.toHexString()
        val info = if (nextWrite.label.isNotEmpty()) "${nextWrite.label} ($hexStr)" else hexStr

        mainHandler.removeCallbacks(writeTimeoutRunnable)
        mainHandler.postDelayed(writeTimeoutRunnable, WRITE_TIMEOUT_MS)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val writeType =
                    if ((targetChar.properties and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0) {
                        BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                    } else {
                        BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                    }
                val status = currentGatt.writeCharacteristic(targetChar, nextWrite.command, writeType)
                onLog("TX $info -> status=$status")
                if (status != android.bluetooth.BluetoothStatusCodes.SUCCESS) {
                    mainHandler.removeCallbacks(writeTimeoutRunnable)
                    synchronized(writeLock) { isWriteInFlight = false }
                    mainHandler.postDelayed({ drainWriteQueue() }, 50L)
                }
            } else {
                @Suppress("DEPRECATION")
                targetChar.value = nextWrite.command
                @Suppress("DEPRECATION")
                val started = currentGatt.writeCharacteristic(targetChar)
                onLog("TX $info -> started=$started")
                if (!started) {
                    mainHandler.removeCallbacks(writeTimeoutRunnable)
                    synchronized(writeLock) { isWriteInFlight = false }
                    mainHandler.postDelayed({ drainWriteQueue() }, 50L)
                }
            }
        } catch (se: SecurityException) {
            mainHandler.removeCallbacks(writeTimeoutRunnable)
            synchronized(writeLock) { isWriteInFlight = false }
            onLog("Error sending command (missing permission): ${se.message}")
        }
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
                onLog("Warning: Descriptor 0x2902 not found; activating directly.")
                mainHandler.removeCallbacks(discoveryTimeoutRunnable)
                onNotificationsReady(true)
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
            if (this@Z407BleController.gatt !== gatt) return
            mainHandler.removeCallbacks(connectTimeoutRunnable)

            if (status != BluetoothGatt.GATT_SUCCESS) {
                onLog("Error: Connection status=$status, newState=$newState")
                refreshDeviceCache(gatt)
                closeGattInternal()
                onNotificationsReady(false)
                onConnectionStateChanged(false)
                return
            }

            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    onLog("Connected. Discovering GATT services...")
                    onConnectionStateChanged(true)
                    mainHandler.removeCallbacks(discoveryTimeoutRunnable)
                    mainHandler.postDelayed(discoveryTimeoutRunnable, DISCOVERY_TIMEOUT_MS)
                    mainHandler.postDelayed({
                        if (this@Z407BleController.gatt !== gatt) return@postDelayed
                        try {
                            gatt.discoverServices()
                        } catch (se: SecurityException) {
                            onLog("Error discovering services: ${se.message}")
                        }
                    }, 120L)
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    onLog("Disconnected.")
                    closeGattInternal()
                    onNotificationsReady(false)
                    onConnectionStateChanged(false)
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (this@Z407BleController.gatt !== gatt) return
            if (status != BluetoothGatt.GATT_SUCCESS) {
                onLog("Error: Service discovery failed (status=$status)")
                mainHandler.removeCallbacks(discoveryTimeoutRunnable)
                refreshDeviceCache(gatt)
                closeGattInternal()
                onNotificationsReady(false)
                onConnectionStateChanged(false)
                return
            }

            val service = gatt.getService(SERVICE_UUID)
            if (service == null) {
                if (!discoveryRetriedForCache) {
                    discoveryRetriedForCache = true
                    refreshDeviceCache(gatt)
                    onLog("Service 0xFDC2 missing in cache; refreshing & retrying discovery...")
                    mainHandler.postDelayed({
                        if (this@Z407BleController.gatt !== gatt) return@postDelayed
                        try {
                            gatt.discoverServices()
                        } catch (_: SecurityException) {
                        }
                    }, 300L)
                    return
                }
                mainHandler.removeCallbacks(discoveryTimeoutRunnable)
                onLog("Error: Service 0xFDC2 not found.")
                closeGattInternal()
                onNotificationsReady(false)
                onConnectionStateChanged(false)
                return
            }

            notifyCharacteristic = service.getCharacteristic(NOTIFY_CHAR_UUID)
            writeCharacteristic = service.getCharacteristic(WRITE_CHAR_UUID)

            if (notifyCharacteristic == null || writeCharacteristic == null) {
                mainHandler.removeCallbacks(discoveryTimeoutRunnable)
                onLog("Error: Required characteristics missing in service 0xFDC2.")
                closeGattInternal()
                onNotificationsReady(false)
                onConnectionStateChanged(false)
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
            if (this@Z407BleController.gatt !== gatt) return
            if (descriptor.uuid == CCCD_UUID) {
                mainHandler.removeCallbacks(discoveryTimeoutRunnable)
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    onLog("Notifications enabled on b84ac9c6-....")
                    onNotificationsReady(true)
                } else {
                    onLog("Error enabling notifications: status=$status; resetting GATT...")
                    closeGattInternal()
                    onNotificationsReady(false)
                    onConnectionStateChanged(false)
                }
            }
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            if (this@Z407BleController.gatt !== gatt) return
            if (characteristic.uuid == WRITE_CHAR_UUID) {
                onLog("Write ack on c2e758b9-...: status=$status")
                mainHandler.removeCallbacks(writeTimeoutRunnable)
                synchronized(writeLock) {
                    isWriteInFlight = false
                }
                drainWriteQueue()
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

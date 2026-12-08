package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import com.example.z407remote.Z407BleController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
}

enum class InputSource {
    BLUETOOTH,
    USB,
    AUX,
}

enum class LogEntryType {
    INFO,
    TX,
    RX,
    ERROR,
}

data class BleLogEntry(
    val id: Long,
    val timestamp: String,
    val message: String,
    val type: LogEntryType,
)

data class Z407UiState(
    val connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val notificationsReady: Boolean = false,
    val macAddress: String = Z407BleController.TARGET_MAC,
    val lastResponseHex: String = "",
    val lastResponseDescription: String = "",
    val selectedInput: InputSource? = null,
    val hasBluetoothPermissions: Boolean = false,
    val isBluetoothEnabled: Boolean = true,
    val logs: List<BleLogEntry> = emptyList(),
)

class Z407ViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(Z407UiState())
    val uiState: StateFlow<Z407UiState> = _uiState.asStateFlow()

    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)
    private var logSequence = 0L

    private val controller: Z407BleController = Z407BleController(
        context = application.applicationContext,
        onLog = { message ->
            val type = when {
                message.startsWith("خطا") || message.startsWith("هشدار") -> LogEntryType.ERROR
                message.startsWith("ارسال") -> LogEntryType.TX
                message.startsWith("پاسخ") -> LogEntryType.RX
                else -> LogEntryType.INFO
            }
            appendLog(message, type)
        },
        onResponseReceived = { hex, _ ->
            val decoded = decodeResponseMeaning(hex)
            val detectedInput = when (hex) {
                "C1-01" -> InputSource.BLUETOOTH
                "C1-02" -> InputSource.USB
                "C1-03" -> InputSource.AUX
                else -> null
            }
            _uiState.update { current ->
                current.copy(
                    lastResponseHex = hex,
                    lastResponseDescription = decoded,
                    selectedInput = detectedInput ?: current.selectedInput,
                )
            }
        },
        onConnectionStateChanged = { connected ->
            _uiState.update { current ->
                current.copy(
                    connectionStatus = if (connected) {
                        ConnectionStatus.CONNECTED
                    } else {
                        ConnectionStatus.DISCONNECTED
                    },
                    notificationsReady = if (connected) current.notificationsReady else false,
                )
            }
        },
        onNotificationsReady = { ready ->
            _uiState.update { it.copy(notificationsReady = ready) }
        },
    )

    init {
        refreshEnvironmentState()
    }

    fun requiredPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN,
            )
        } else {
            emptyArray()
        }

    fun refreshEnvironmentState() {
        val ctx = getApplication<Application>()
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                ctx,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val btEnabled = controller.isBluetoothEnabled()
        _uiState.update {
            it.copy(
                hasBluetoothPermissions = granted,
                isBluetoothEnabled = btEnabled,
            )
        }
    }

    fun onPermissionsResult(results: Map<String, Boolean>) {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            results[Manifest.permission.BLUETOOTH_CONNECT] == true
        } else {
            true
        }
        _uiState.update { it.copy(hasBluetoothPermissions = granted) }
        if (granted) {
            appendLog("مجوز بلوتوث تایید شد.", LogEntryType.INFO)
        } else {
            appendLog("خطا: مجوز BLUETOOTH_CONNECT رد شد.", LogEntryType.ERROR)
        }
    }

    fun updateMacAddress(newMac: String) {
        val sanitized = newMac.trim().uppercase()
        if (sanitized.isNotEmpty()) {
            _uiState.update { it.copy(macAddress = sanitized) }
            appendLog("آدرس MAC روی $sanitized تنظیم شد.", LogEntryType.INFO)
        }
    }

    fun connect() {
        refreshEnvironmentState()
        val state = _uiState.value
        if (!state.hasBluetoothPermissions) {
            appendLog("خطا: ابتدا مجوز بلوتوث را تایید کنید.", LogEntryType.ERROR)
            return
        }
        if (!state.isBluetoothEnabled) {
            appendLog("خطا: بلوتوث دستگاه خاموش است.", LogEntryType.ERROR)
            return
        }
        _uiState.update { it.copy(connectionStatus = ConnectionStatus.CONNECTING) }
        controller.connect(state.macAddress)
    }

    fun disconnect() {
        controller.disconnect()
    }

    fun sendHandshake() {
        controller.sendHandshake()
    }

    fun sendCommand(command: ByteArray, label: String, inputSource: InputSource? = null) {
        controller.sendCommand(command, label)
        if (inputSource != null) {
            _uiState.update { it.copy(selectedInput = inputSource) }
        }
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = emptyList()) }
    }

    fun formatLogsForClipboard(): String =
        _uiState.value.logs.joinToString("\n") { "[${it.timestamp}] ${it.message}" }

    private fun appendLog(message: String, type: LogEntryType) {
        val timestamp = timeFormatter.format(Date())
        val entry = BleLogEntry(
            id = ++logSequence,
            timestamp = timestamp,
            message = message,
            type = type,
        )
        _uiState.update { current ->
            val updated = (current.logs + entry).takeLast(120)
            current.copy(logs = updated)
        }
    }

    private fun decodeResponseMeaning(hex: String): String = when (hex) {
        "C0-00" -> "تایید Bass +"
        "C0-01" -> "تایید Bass -"
        "C0-02" -> "تایید Vol +"
        "C0-03" -> "تایید Vol -"
        "C0-04" -> "تایید Play / Pause"
        "C0-05" -> "تایید Next Track"
        "C0-06" -> "تایید Prev Track"
        "C1-01" -> "ورودی فعال: بلوتوث"
        "C1-02" -> "ورودی فعال: USB"
        "C1-03" -> "ورودی فعال: AUX"
        "D4-00", "D4-05" -> "پاسخ Handshake"
        "C5-01", "C5-02", "C5-03", "C5-00" -> "پاسخ صدای سیستم"
        else -> "پاسخ BLE دریافتی"
    }

    override fun onCleared() {
        super.onCleared()
        controller.disconnect()
    }
}

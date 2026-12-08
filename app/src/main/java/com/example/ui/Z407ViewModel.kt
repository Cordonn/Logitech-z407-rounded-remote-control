package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.z407remote.Z407BleController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val Context.z407DataStore by preferencesDataStore(name = "z407_remote_prefs")

enum class ConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
}

enum class InputSource {
    BLUETOOTH,
    AUX,
    USB,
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
    val bassLevel: Int = 50,
    val volumeLevel: Int = 50,
    val isLogExpanded: Boolean = false,
    val hasBluetoothPermissions: Boolean = false,
    val isBluetoothEnabled: Boolean = true,
    val logs: List<BleLogEntry> = emptyList(),
)

class Z407ViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val BASS_MAX_STEPS = 100
        const val VOLUME_MAX_STEPS = 100
        private const val BURST_STEP_DELAY_MS = 40L

        private val KEY_LOG_EXPANDED = booleanPreferencesKey("log_expanded")
        private val KEY_MAC_ADDRESS = stringPreferencesKey("mac_address")
        private val KEY_BASS_LEVEL = intPreferencesKey("bass_level_v2")
        private val KEY_VOLUME_LEVEL = intPreferencesKey("volume_level_v2")
        private val KEY_SELECTED_INPUT = stringPreferencesKey("selected_input")
    }

    private val _uiState = MutableStateFlow(Z407UiState())
    val uiState: StateFlow<Z407UiState> = _uiState.asStateFlow()

    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)
    private var logSequence = 0L
    private val bleWriteMutex = Mutex()

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val controller: Z407BleController = Z407BleController(
        context = application.applicationContext,
        onLog = { message ->
            val type = when {
                message.startsWith("Error") || message.startsWith("Warning") -> LogEntryType.ERROR
                message.startsWith("TX") -> LogEntryType.TX
                message.startsWith("RX") -> LogEntryType.RX
                else -> LogEntryType.INFO
            }
            appendLog(message, type)
        },
        onResponseReceived = { hex, _ ->
            val decoded = decodeResponseMeaning(hex)
            val detectedInput = when (hex) {
                "C1-01" -> InputSource.BLUETOOTH
                "C1-02" -> InputSource.AUX
                "C1-03" -> InputSource.USB
                else -> null
            }
            if (detectedInput != null) {
                persistSelectedInput(detectedInput)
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
        loadPersistedPreferences()
    }

    private fun loadPersistedPreferences() {
        viewModelScope.launch {
            val prefs = getApplication<Application>().z407DataStore.data.first()
            val savedInput = prefs[KEY_SELECTED_INPUT]?.let { raw ->
                runCatching { InputSource.valueOf(raw) }.getOrNull()
            }
            _uiState.update { current ->
                current.copy(
                    isLogExpanded = prefs[KEY_LOG_EXPANDED] ?: false,
                    macAddress = prefs[KEY_MAC_ADDRESS] ?: Z407BleController.TARGET_MAC,
                    bassLevel = (prefs[KEY_BASS_LEVEL] ?: 50).coerceIn(0, BASS_MAX_STEPS),
                    volumeLevel = (prefs[KEY_VOLUME_LEVEL] ?: 50).coerceIn(0, VOLUME_MAX_STEPS),
                    selectedInput = savedInput ?: current.selectedInput,
                )
            }
        }
    }

    private fun persistSelectedInput(inputSource: InputSource) {
        viewModelScope.launch {
            getApplication<Application>().z407DataStore.edit { prefs ->
                prefs[KEY_SELECTED_INPUT] = inputSource.name
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun vibrateStep() {
        val vib = vibrator ?: return
        try {
            if (!vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(14L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(14L)
            }
        } catch (_: Exception) {
            // Ignore devices without vibrator access
        }
    }

    fun toggleLogExpanded() {
        val nextValue = !_uiState.value.isLogExpanded
        _uiState.update { it.copy(isLogExpanded = nextValue) }
        viewModelScope.launch {
            getApplication<Application>().z407DataStore.edit { prefs ->
                prefs[KEY_LOG_EXPANDED] = nextValue
            }
        }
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
            appendLog("Bluetooth permissions granted.", LogEntryType.INFO)
        } else {
            appendLog("Error: BLUETOOTH_CONNECT permission denied.", LogEntryType.ERROR)
        }
    }

    fun updateMacAddress(newMac: String) {
        val sanitized = newMac.trim().uppercase()
        if (sanitized.isNotEmpty()) {
            _uiState.update { it.copy(macAddress = sanitized) }
            appendLog("MAC address set to $sanitized.", LogEntryType.INFO)
            viewModelScope.launch {
                getApplication<Application>().z407DataStore.edit { prefs ->
                    prefs[KEY_MAC_ADDRESS] = sanitized
                }
            }
        }
    }

    fun connect() {
        refreshEnvironmentState()
        val state = _uiState.value
        if (!state.hasBluetoothPermissions) {
            appendLog("Error: Please grant Bluetooth permissions first.", LogEntryType.ERROR)
            return
        }
        if (!state.isBluetoothEnabled) {
            appendLog("Error: Device Bluetooth is turned off.", LogEntryType.ERROR)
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
            persistSelectedInput(inputSource)
        }
    }

    fun stepBass(delta: Int) {
        vibrateStep()
        applyBassStepChange(_uiState.value.bassLevel + delta)
    }

    fun stepVolume(delta: Int) {
        vibrateStep()
        applyVolumeStepChange(_uiState.value.volumeLevel + delta)
    }

    fun applyBassStepChange(targetStep: Int) {
        val clamped = targetStep.coerceIn(0, BASS_MAX_STEPS)
        val previous = _uiState.value.bassLevel
        val delta = clamped - previous
        if (delta == 0) return

        _uiState.update { it.copy(bassLevel = clamped) }
        viewModelScope.launch {
            getApplication<Application>().z407DataStore.edit { prefs ->
                prefs[KEY_BASS_LEVEL] = clamped
            }
        }

        val count = abs(delta)
        val command = if (delta > 0) Z407BleController.CMD_BASS_UP else Z407BleController.CMD_BASS_DOWN
        val label = if (delta > 0) "BASS_UP" else "BASS_DOWN"
        enqueueRepeatedCommand(command, label, count)
    }

    fun applyVolumeStepChange(targetStep: Int) {
        val clamped = targetStep.coerceIn(0, VOLUME_MAX_STEPS)
        val previous = _uiState.value.volumeLevel
        val delta = clamped - previous
        if (delta == 0) return

        _uiState.update { it.copy(volumeLevel = clamped) }
        viewModelScope.launch {
            getApplication<Application>().z407DataStore.edit { prefs ->
                prefs[KEY_VOLUME_LEVEL] = clamped
            }
        }

        val count = abs(delta)
        val command = if (delta > 0) Z407BleController.CMD_VOL_UP else Z407BleController.CMD_VOL_DOWN
        val label = if (delta > 0) "VOL_UP" else "VOL_DOWN"
        enqueueRepeatedCommand(command, label, count)
    }

    private fun enqueueRepeatedCommand(command: ByteArray, label: String, count: Int) {
        if (count <= 0) return
        viewModelScope.launch {
            bleWriteMutex.withLock {
                repeat(count) { index ->
                    controller.sendCommand(command, "$label [${index + 1}/$count]")
                    if (index < count - 1) {
                        delay(BURST_STEP_DELAY_MS)
                    }
                }
            }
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
            val updated = (current.logs + entry).takeLast(160)
            current.copy(logs = updated)
        }
    }

    private fun decodeResponseMeaning(hex: String): String = when (hex) {
        "C0-00" -> "Bass + Ack"
        "C0-01" -> "Bass - Ack"
        "C0-02" -> "Vol + Ack"
        "C0-03" -> "Vol - Ack"
        "C0-04" -> "Play / Pause Ack"
        "C0-05" -> "Next Track Ack"
        "C0-06" -> "Prev Track Ack"
        "C1-01" -> "Bluetooth Active"
        "C1-02" -> "AUX Active"
        "C1-03" -> "USB Active"
        "D4-00", "D4-05" -> "Handshake Ack"
        "C5-01", "C5-02", "C5-03", "C5-00" -> "System Tone Ack"
        else -> "BLE Notification"
    }

    override fun onCleared() {
        super.onCleared()
        controller.disconnect()
    }
}

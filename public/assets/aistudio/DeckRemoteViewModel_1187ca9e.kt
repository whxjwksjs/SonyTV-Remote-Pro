package com.example.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.automation.AutomationCodec
import com.example.data.local.AutomationEntity
import com.example.data.local.RemoteModuleEntity
import com.example.data.local.SavedTvEntity
import com.example.data.local.UserPreferences
import com.example.data.model.AutomationActionStep
import com.example.data.model.BraviaIrcc
import com.example.data.model.CommandFeedback
import com.example.data.model.ConnectionState
import com.example.data.model.ControlDensity
import com.example.data.model.DiagnosticStepResult
import com.example.data.model.DiscoveredTv
import com.example.data.model.ExternalInputInfo
import com.example.data.model.NavMode
import com.example.data.model.RemoteModuleType
import com.example.data.model.RemoteStyle
import com.example.data.model.TvStatusSnapshot
import com.example.data.model.WidgetAction
import com.example.data.model.WidgetThemeStyle
import com.example.data.remote.BraviaResult
import com.example.data.remote.DebugLogEntry
import com.example.data.remote.DebugLogStore
import com.example.data.remote.WakeOnLanSender
import com.example.voice.ParsedVoiceCommand
import com.example.voice.VoiceCommandParser
import com.example.widget.BraviaRemoteWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class VoiceUiState(
    val isListening: Boolean = false,
    val rmsLevel: Float = 0f,
    val partialText: String = "",
    val lastTranscript: String = "",
    val lastCommandSummary: String = "",
    val errorMessage: String? = null
)

data class DeckUiState(
    val preferences: UserPreferences = UserPreferences(),
    val savedTvs: List<SavedTvEntity> = emptyList(),
    val activeTv: SavedTvEntity? = null,
    val connectionState: ConnectionState = ConnectionState.NO_TV,
    val statusSnapshot: TvStatusSnapshot = TvStatusSnapshot(),
    val externalInputs: List<ExternalInputInfo> = emptyList(),
    val modules: List<RemoteModuleEntity> = emptyList(),
    val automations: List<AutomationEntity> = emptyList(),
    val isEditLayoutMode: Boolean = false,
    val isScanningTvs: Boolean = false,
    val discoveredTvs: List<DiscoveredTv> = emptyList(),
    val isRunningDiagnostics: Boolean = false,
    val diagnosticSteps: List<DiagnosticStepResult> = emptyList(),
    val voiceState: VoiceUiState = VoiceUiState(),
    val feedback: CommandFeedback? = null,
    val lastPastedText: String = ""
)

data class PinPairingUiState(
    val tv: SavedTvEntity? = null,
    val isLoading: Boolean = false,
    val awaitingPinEntry: Boolean = false,
    val pskSuggested: Boolean = false,
    val pinRequestSeq: Int = 0,
    val message: String = "",
    val errorMessage: String? = null
)

class DeckRemoteViewModel(
    application: Application,
    private val container: AppContainer
) : AndroidViewModel(application) {

    private val repo = container.repository
    private val _connectionState = MutableStateFlow(ConnectionState.NO_TV)
    private val _statusSnapshot = MutableStateFlow(TvStatusSnapshot())
    private val _externalInputs = MutableStateFlow<List<ExternalInputInfo>>(emptyList())
    private val _isEditLayoutMode = MutableStateFlow(false)
    private val _isScanningTvs = MutableStateFlow(false)
    private val _discoveredTvs = MutableStateFlow<List<DiscoveredTv>>(emptyList())
    private val _isRunningDiagnostics = MutableStateFlow(false)
    private val _diagnosticSteps = MutableStateFlow<List<DiagnosticStepResult>>(emptyList())
    private val _voiceState = MutableStateFlow(VoiceUiState())
    private val _feedback = MutableStateFlow<CommandFeedback?>(null)
    private val _lastPastedText = MutableStateFlow("")
    private val _pinPairing = MutableStateFlow(PinPairingUiState())
    val pinPairingState: StateFlow<PinPairingUiState> = _pinPairing.asStateFlow()

    private var reconnectJob: Job? = null
    private var consecutiveNetworkFailures = 0
    private var lastAutoRelocateMs = 0L
    private val tvIrccOverrides = mutableMapOf<Long, Map<String, String>>()

    val uiState: StateFlow<DeckUiState> = combine(
        repo.preferences.preferences,
        repo.savedTvs,
        repo.remoteModules,
        repo.automations,
        _connectionState
    ) { prefs, tvs, modules, automations, connState ->
        val activeTv = tvs.firstOrNull { it.id == prefs.activeTvId } ?: tvs.firstOrNull()
        DeckUiState(
            preferences = prefs,
            savedTvs = tvs,
            activeTv = activeTv,
            connectionState = if (activeTv == null) ConnectionState.NO_TV else connState,
            modules = modules,
            automations = automations
        )
    }.combine(
        combine(
            _statusSnapshot,
            _externalInputs,
            _isEditLayoutMode,
            _isScanningTvs,
            _discoveredTvs
        ) { snap, inputs, editMode, scanning, discovered ->
            PartialExtra(snap, inputs, editMode, scanning, discovered)
        }
    ) { base, extra ->
        base.copy(
            statusSnapshot = extra.snap,
            externalInputs = extra.inputs,
            isEditLayoutMode = extra.editMode,
            isScanningTvs = extra.scanning,
            discoveredTvs = extra.discovered
        )
    }.combine(
        combine(
            _isRunningDiagnostics,
            _diagnosticSteps,
            _voiceState,
            _feedback,
            _lastPastedText
        ) { diagRunning, diagSteps, voice, fb, pasted ->
            PartialTail(diagRunning, diagSteps, voice, fb, pasted)
        }
    ) { base, tail ->
        base.copy(
            isRunningDiagnostics = tail.diagRunning,
            diagnosticSteps = tail.diagSteps,
            voiceState = tail.voice,
            feedback = tail.fb,
            lastPastedText = tail.pasted
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DeckUiState()
    )

    private data class PartialExtra(
        val snap: TvStatusSnapshot,
        val inputs: List<ExternalInputInfo>,
        val editMode: Boolean,
        val scanning: Boolean,
        val discovered: List<DiscoveredTv>
    )

    private data class PartialTail(
        val diagRunning: Boolean,
        val diagSteps: List<DiagnosticStepResult>,
        val voice: VoiceUiState,
        val fb: CommandFeedback?,
        val pasted: String
    )

    val debugLogs: StateFlow<List<DebugLogEntry>> = DebugLogStore.entries

    init {
        DebugLogStore.info("APP", "DeckRemote initialized")
        viewModelScope.launch {
            repo.ensureDefaultLayout()
        }
        startAutoReconnectLoop()
    }

    private fun startAutoReconnectLoop() {
        reconnectJob?.cancel()
        reconnectJob = viewModelScope.launch {
            var backoffMs = 5000L
            while (isActive) {
                val state = uiState.value
                val tv = state.activeTv
                if (tv == null) {
                    _connectionState.value = ConnectionState.NO_TV
                    consecutiveNetworkFailures = 0
                    delay(4000L)
                    continue
                }

                // Do not hammer the TV while waiting for the user to fix PSK/PIN auth.
                if (_connectionState.value == ConnectionState.AUTH_ERROR) {
                    delay(20000L)
                    continue
                }

                if (state.preferences.autoReconnect || _connectionState.value == ConnectionState.CONNECTING) {
                    val connected = refreshTvStatusInternal(tv, silent = true)
                    backoffMs = if (connected) 8000L else (backoffMs * 1.5).toLong().coerceAtMost(25000L)
                    delay(backoffMs)
                } else {
                    delay(6000L)
                }
            }
        }
    }

    fun connectToTv(tv: SavedTvEntity) {
        viewModelScope.launch {
            consecutiveNetworkFailures = 0
            repo.preferences.setActiveTvId(tv.id)
            _connectionState.value = ConnectionState.CONNECTING
            val effectiveTv = maybeAutoFixPort(tv)
            val ok = refreshTvStatusInternal(effectiveTv, silent = false)
            if (ok) {
                showFeedback("Connected to ${effectiveTv.name}")
            }
            BraviaRemoteWidgetProvider.requestUpdateAll(getApplication())
        }
    }

    fun reconnectNow() {
        val tv = uiState.value.activeTv ?: run {
            showFeedback("Add a Sony TV first", isError = true)
            return
        }
        viewModelScope.launch {
            consecutiveNetworkFailures = 0
            _connectionState.value = ConnectionState.RECONNECTING
            val effectiveTv = maybeAutoFixPort(tv)
            val ok = refreshTvStatusInternal(effectiveTv, silent = false)
            if (ok) showFeedback("Reconnected to ${effectiveTv.name}")
        }
    }

    private suspend fun maybeAutoFixPort(tv: SavedTvEntity): SavedTvEntity {
        if (tv.port == 80) return tv
        val bestPort = repo.apiClient.probeBestApiPort(tv.ipAddress, tv.port)
        if (bestPort != null && bestPort != tv.port) {
            repo.updateTvPort(tv.id, bestPort)
            DebugLogStore.info("APP", "Auto-corrected TV port", "${tv.name} ${tv.port} -> $bestPort")
            return tv.copy(port = bestPort)
        }
        return tv
    }

    private suspend fun refreshTvStatusInternal(
        tv: SavedTvEntity,
        silent: Boolean,
        allowAutoRelocate: Boolean = true
    ): Boolean {
        return when (val res = repo.apiClient.fetchSnapshot(tv)) {
            is BraviaResult.Success -> {
                consecutiveNetworkFailures = 0
                _statusSnapshot.value = res.data
                _connectionState.value = if (res.data.isPoweredOn) {
                    ConnectionState.CONNECTED
                } else {
                    ConnectionState.STANDBY
                }
                repo.markConnected(tv.id)
                if (res.data.isPoweredOn && (tv.psk.isNotBlank() || tv.authCookie.isNotBlank())) {
                    if (tv.macAddress.isBlank()) {
                        val details = repo.apiClient.getSystemDetails(tv)
                        if (details is BraviaResult.Success && details.data.second.isNotBlank()) {
                            repo.updateTvMac(tv.id, details.data.second)
                            DebugLogStore.info("APP", "Auto-saved TV MAC address", "${tv.name} -> ${details.data.second}")
                        }
                    }
                    if (!tvIrccOverrides.containsKey(tv.id)) {
                        val codesRes = repo.apiClient.getRemoteControllerInfo(tv)
                        if (codesRes is BraviaResult.Success && codesRes.data.isNotEmpty()) {
                            tvIrccOverrides[tv.id] = codesRes.data
                        }
                    }
                    val inputsRes = repo.apiClient.getExternalInputs(tv)
                    if (inputsRes is BraviaResult.Success) {
                        _externalInputs.value = inputsRes.data
                    }
                }
                true
            }
            is BraviaResult.AuthError -> {
                consecutiveNetworkFailures = 0
                _connectionState.value = ConnectionState.AUTH_ERROR
                if (!silent) showFeedback(res.message, isError = true)
                false
            }
            is BraviaResult.ApiError -> {
                _connectionState.value = ConnectionState.OFFLINE
                if (!silent) showFeedback(res.message, isError = true)
                false
            }
            is BraviaResult.NetworkError -> {
                consecutiveNetworkFailures++
                // If the TV appears unreachable (e.g., DHCP IP changed), try auto-locating it silently via SSDP.
                if (allowAutoRelocate && (consecutiveNetworkFailures >= 2 || !silent)) {
                    val relocated = tryAutoRelocateTv(tv)
                    if (relocated != null) {
                        consecutiveNetworkFailures = 0
                        return refreshTvStatusInternal(relocated, silent = silent, allowAutoRelocate = false)
                    }
                }
                // Tolerate brief transient Wi-Fi glitches before dropping to OFFLINE.
                _connectionState.value = when {
                    !silent -> ConnectionState.OFFLINE
                    consecutiveNetworkFailures < 3 && _connectionState.value == ConnectionState.CONNECTED -> ConnectionState.RECONNECTING
                    consecutiveNetworkFailures < 2 -> ConnectionState.RECONNECTING
                    else -> ConnectionState.OFFLINE
                }
                if (!silent) showFeedback("Cannot reach ${tv.name} at ${tv.ipAddress}:${tv.port}", isError = true)
                false
            }
        }
    }

    /**
     * Automatically finds a saved Sony TV on Wi-Fi when its IP address changes (via router DHCP).
     * Matches strictly by UPnP UDN first, then by unique model name (e.g., XBR-55X800H).
     */
    private suspend fun tryAutoRelocateTv(tv: SavedTvEntity): SavedTvEntity? {
        val now = System.currentTimeMillis()
        if (now - lastAutoRelocateMs < 30_000L) return null
        lastAutoRelocateMs = now

        val found = container.ssdpScanner.scanForSonyTvs(timeoutMs = 2800)
        if (found.isEmpty()) return null

        val match = findMatchingDiscoveredTv(tv, found) ?: return null
        if (match.ipAddress == tv.ipAddress && match.port == tv.port && (tv.udn.isNotBlank() || match.udn.isBlank())) {
            return null
        }

        val updated = tv.copy(
            ipAddress = match.ipAddress,
            port = match.port,
            udn = match.udn.ifBlank { tv.udn }
        )
        repo.updateTvEndpoint(tv.id, updated.ipAddress, updated.port, updated.udn)
        DebugLogStore.info(
            "APP",
            "Auto-relocated saved TV IP",
            "${tv.name} (${tv.modelName}) ${tv.ipAddress}:${tv.port} -> ${updated.ipAddress}:${updated.port}"
        )
        showFeedback("Found ${tv.name} at new IP ${updated.ipAddress}")
        return updated
    }

    private fun findMatchingDiscoveredTv(tv: SavedTvEntity, found: List<DiscoveredTv>): DiscoveredTv? {
        if (tv.udn.isNotBlank()) {
            val byUdn = found.firstOrNull { it.udn.equals(tv.udn, ignoreCase = true) }
            if (byUdn != null) return byUdn
        }
        val model = tv.modelName.trim()
        if (model.isNotBlank() && !model.equals("Sony Bravia TV", ignoreCase = true)) {
            val byModel = found.filter { it.modelName.equals(model, ignoreCase = true) }
            if (byModel.size == 1) return byModel.first()
        }
        val name = tv.name.trim()
        if (name.isNotBlank()) {
            val byName = found.filter { it.friendlyName.equals(name, ignoreCase = true) }
            if (byName.size == 1) return byName.first()
        }
        return null
    }

    // ---- Remote Commands ----

    private fun resolveIrccCode(tvId: Long, ircc: BraviaIrcc): String {
        val overrides = tvIrccOverrides[tvId] ?: return ircc.code
        for (name in ircc.apiNames) {
            val found = overrides[name.lowercase()]
            if (!found.isNullOrBlank()) return found
        }
        return ircc.code
    }

    fun sendIrcc(ircc: BraviaIrcc) {
        triggerHaptic()
        val tv = uiState.value.activeTv ?: run {
            showFeedback("No TV connected · tap TVs to pair", isError = true)
            return
        }
        viewModelScope.launch {
            val code = resolveIrccCode(tv.id, ircc)
            when (val res = repo.apiClient.sendIrccCode(tv, code)) {
                is BraviaResult.Success -> {
                    _connectionState.value = ConnectionState.CONNECTED
                    if (ircc == BraviaIrcc.VOLUME_UP) {
                        _statusSnapshot.update { it.copy(volume = (it.volume + 1).coerceAtMost(it.maxVolume)) }
                    } else if (ircc == BraviaIrcc.VOLUME_DOWN) {
                        _statusSnapshot.update { it.copy(volume = (it.volume - 1).coerceAtLeast(0)) }
                    } else if (ircc == BraviaIrcc.MUTE) {
                        _statusSnapshot.update { it.copy(isMuted = !it.isMuted) }
                    }
                }
                is BraviaResult.AuthError -> {
                    _connectionState.value = ConnectionState.AUTH_ERROR
                    showFeedback(res.message, isError = true)
                }
                is BraviaResult.ApiError -> showFeedback(res.message, isError = true)
                is BraviaResult.NetworkError -> {
                    _connectionState.value = ConnectionState.OFFLINE
                    showFeedback("TV unreachable — open Diagnose tab to check", isError = true)
                }
            }
        }
    }

    fun togglePower() {
        triggerHaptic()
        val tv = uiState.value.activeTv ?: run {
            showFeedback("No TV connected · add a Sony TV first", isError = true)
            return
        }
        val currentlyOn = uiState.value.statusSnapshot.isPoweredOn &&
            uiState.value.connectionState == ConnectionState.CONNECTED
        val targetOn = !currentlyOn
        viewModelScope.launch {
            if (targetOn && tv.macAddress.isNotBlank()) {
                WakeOnLanSender.sendMagicPacket(tv.macAddress, tv.ipAddress)
            }
            when (val res = repo.apiClient.setPowerStatus(tv, targetOn)) {
                is BraviaResult.Success -> {
                    _statusSnapshot.update { it.copy(isPoweredOn = targetOn) }
                    _connectionState.value = if (targetOn) ConnectionState.CONNECTED else ConnectionState.STANDBY
                    showFeedback(if (targetOn) "Powering on ${tv.name}" else "Putting ${tv.name} in standby")
                }
                is BraviaResult.AuthError -> {
                    _connectionState.value = ConnectionState.AUTH_ERROR
                    showFeedback(res.message, isError = true)
                }
                is BraviaResult.ApiError -> showFeedback(res.message, isError = true)
                is BraviaResult.NetworkError -> {
                    if (targetOn && tv.macAddress.isNotBlank()) {
                        showFeedback("Sent Wake-on-LAN packet to ${tv.name}")
                    } else {
                        _connectionState.value = ConnectionState.OFFLINE
                        showFeedback("TV unreachable — add MAC address for Wake-on-LAN", isError = true)
                    }
                }
            }
        }
    }

    fun sendWakeOnLan(tv: SavedTvEntity? = uiState.value.activeTv) {
        triggerHaptic()
        val target = tv ?: return
        if (target.macAddress.isBlank()) {
            showFeedback("Add the TV's MAC address first to use Wake-on-LAN", isError = true)
            return
        }
        viewModelScope.launch {
            val res = WakeOnLanSender.sendMagicPacket(target.macAddress, target.ipAddress)
            if (res.isSuccess) {
                showFeedback("Wake-on-LAN packet sent to ${target.name}")
            } else {
                showFeedback(res.exceptionOrNull()?.message ?: "Wake packet failed", isError = true)
            }
        }
    }

    fun setVolumeDirect(level: Int) {
        val tv = uiState.value.activeTv ?: return
        val clamped = level.coerceIn(0, uiState.value.statusSnapshot.maxVolume.coerceAtLeast(100))
        _statusSnapshot.update { it.copy(volume = clamped, isMuted = false) }
        viewModelScope.launch {
            when (val res = repo.apiClient.setVolume(tv, clamped)) {
                is BraviaResult.Success -> Unit
                is BraviaResult.AuthError -> showFeedback(res.message, isError = true)
                is BraviaResult.ApiError -> showFeedback(res.message, isError = true)
                is BraviaResult.NetworkError -> showFeedback("Could not update volume", isError = true)
            }
        }
    }

    fun switchInputUri(uri: String, label: String) {
        triggerHaptic()
        val tv = uiState.value.activeTv ?: run {
            showFeedback("No TV connected", isError = true)
            return
        }
        viewModelScope.launch {
            when (val res = repo.apiClient.setPlayContent(tv, uri)) {
                is BraviaResult.Success -> {
                    _statusSnapshot.update { it.copy(activeInput = label) }
                    showFeedback("Switched to $label")
                }
                is BraviaResult.AuthError -> showFeedback(res.message, isError = true)
                is BraviaResult.ApiError -> showFeedback(res.message, isError = true)
                is BraviaResult.NetworkError -> showFeedback("Could not switch to $label", isError = true)
            }
        }
    }

    fun launchApp(appName: String) {
        triggerHaptic()
        val tv = uiState.value.activeTv ?: run {
            showFeedback("No TV connected", isError = true)
            return
        }
        viewModelScope.launch {
            when (val res = repo.apiClient.launchAppByName(tv, appName)) {
                is BraviaResult.Success -> showFeedback("Opening $appName")
                is BraviaResult.AuthError -> showFeedback(res.message, isError = true)
                is BraviaResult.ApiError -> showFeedback(res.message, isError = true)
                is BraviaResult.NetworkError -> showFeedback("Failed to open $appName", isError = true)
            }
        }
    }

    // ---- Easy Copy / Paste Text ----

    fun readPhoneClipboard(): String {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        return cm?.primaryClip?.getItemAt(0)?.coerceToText(getApplication())?.toString().orEmpty()
    }

    fun copyToPhoneClipboard(text: String) {
        if (text.isBlank()) return
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("DeckRemote", text))
        showFeedback("Copied to phone clipboard")
    }

    fun sendTextToTv(text: String, alsoConfirm: Boolean = false) {
        triggerHaptic()
        val clean = text.trim()
        if (clean.isEmpty()) {
            showFeedback("Enter or paste text first", isError = true)
            return
        }
        viewModelScope.launch {
            repo.preferences.addClipboardHistoryItem(clean)
            _lastPastedText.value = clean
            val tv = uiState.value.activeTv ?: run {
                showFeedback("Saved locally · pair a TV to send", isError = true)
                return@launch
            }
            when (val res = repo.apiClient.sendTextForm(tv, clean)) {
                is BraviaResult.Success -> {
                    if (alsoConfirm) {
                        delay(150)
                        repo.apiClient.sendIrcc(tv, BraviaIrcc.CONFIRM)
                    }
                    showFeedback("Sent text to ${tv.name}")
                }
                is BraviaResult.AuthError -> showFeedback(res.message, isError = true)
                is BraviaResult.ApiError -> showFeedback("Focus a text field on TV first (${res.message})", isError = true)
                is BraviaResult.NetworkError -> showFeedback("TV unreachable — cannot send text", isError = true)
            }
        }
    }

    fun pasteClipboardAndSend() {
        val clip = readPhoneClipboard()
        if (clip.isBlank()) {
            showFeedback("Clipboard is empty", isError = true)
            return
        }
        sendTextToTv(clip, alsoConfirm = false)
    }

    // ---- Voice Remote ----

    fun updateVoiceListening(isListening: Boolean) {
        _voiceState.update { it.copy(isListening = isListening, errorMessage = if (isListening) null else it.errorMessage) }
    }

    fun updateVoiceRms(rms: Float) {
        _voiceState.update { it.copy(rmsLevel = rms.coerceIn(0f, 10f)) }
    }

    fun updateVoicePartial(text: String) {
        _voiceState.update { it.copy(partialText = text) }
    }

    fun setVoiceError(message: String) {
        _voiceState.update { it.copy(isListening = false, rmsLevel = 0f, errorMessage = message) }
    }

    fun handleVoiceTranscript(transcript: String) {
        val parsed = VoiceCommandParser.parse(transcript)
        _voiceState.update {
            it.copy(
                isListening = false,
                rmsLevel = 0f,
                partialText = "",
                lastTranscript = transcript,
                lastCommandSummary = parsed.summary,
                errorMessage = null
            )
        }
        executeVoiceCommand(parsed)
    }

    private fun executeVoiceCommand(command: ParsedVoiceCommand) {
        when (command) {
            is ParsedVoiceCommand.PowerOn -> {
                val tv = uiState.value.activeTv ?: return showFeedback("No TV paired", isError = true)
                viewModelScope.launch {
                    if (tv.macAddress.isNotBlank()) WakeOnLanSender.sendMagicPacket(tv.macAddress, tv.ipAddress)
                    repo.apiClient.setPowerStatus(tv, true)
                    showFeedback("Voice: ${command.summary}")
                }
            }
            is ParsedVoiceCommand.PowerOff -> {
                val tv = uiState.value.activeTv ?: return showFeedback("No TV paired", isError = true)
                viewModelScope.launch {
                    repo.apiClient.setPowerStatus(tv, false)
                    showFeedback("Voice: ${command.summary}")
                }
            }
            is ParsedVoiceCommand.SetVolume -> {
                setVolumeDirect(command.level)
                showFeedback("Voice: ${command.summary}")
            }
            is ParsedVoiceCommand.VolumeUp -> {
                sendIrcc(BraviaIrcc.VOLUME_UP)
                showFeedback("Voice: ${command.summary}")
            }
            is ParsedVoiceCommand.VolumeDown -> {
                sendIrcc(BraviaIrcc.VOLUME_DOWN)
                showFeedback("Voice: ${command.summary}")
            }
            is ParsedVoiceCommand.Mute -> {
                val tv = uiState.value.activeTv ?: return
                viewModelScope.launch { repo.apiClient.setMute(tv, true) }
                showFeedback("Voice: Muted TV")
            }
            is ParsedVoiceCommand.Unmute -> {
                val tv = uiState.value.activeTv ?: return
                viewModelScope.launch { repo.apiClient.setMute(tv, false) }
                showFeedback("Voice: Unmuted TV")
            }
            is ParsedVoiceCommand.SwitchHdmi -> {
                switchInputUri("extInput:hdmi?port=${command.port}", "HDMI ${command.port}")
            }
            is ParsedVoiceCommand.LaunchApp -> launchApp(command.appName)
            is ParsedVoiceCommand.SendIrcc -> {
                sendIrcc(command.ircc)
                showFeedback("Voice: ${command.summary}")
            }
            is ParsedVoiceCommand.TypeText -> sendTextToTv(command.text, alsoConfirm = true)
            is ParsedVoiceCommand.Unknown -> showFeedback("Didn't recognize \"${command.raw}\"", isError = true)
        }
    }

    // ---- Layout & Theme Customization ----

    fun setEditLayoutMode(enabled: Boolean) {
        _isEditLayoutMode.value = enabled
    }

    fun moveModule(moduleType: String, direction: Int) {
        triggerHaptic()
        val list = uiState.value.modules.toMutableList()
        val idx = list.indexOfFirst { it.moduleType == moduleType }
        if (idx == -1) return
        val newIdx = (idx + direction).coerceIn(0, list.lastIndex)
        if (newIdx == idx) return
        val item = list.removeAt(idx)
        list.add(newIdx, item)
        viewModelScope.launch {
            repo.saveModuleOrder(list)
        }
    }

    fun toggleModuleVisibility(moduleType: String) {
        triggerHaptic()
        val list = uiState.value.modules.map {
            if (it.moduleType == moduleType) it.copy(isVisible = !it.isVisible) else it
        }
        viewModelScope.launch {
            repo.saveModuleOrder(list)
        }
    }

    fun resetLayout() {
        triggerHaptic()
        viewModelScope.launch {
            repo.resetLayoutToDefault()
            repo.preferences.setNavMode(NavMode.DPAD)
            repo.preferences.setControlDensity(ControlDensity.STANDARD)
            showFeedback("Remote layout reset to default")
        }
    }

    fun setNavMode(mode: NavMode) {
        triggerHaptic()
        viewModelScope.launch { repo.preferences.setNavMode(mode) }
    }

    fun setControlDensity(density: ControlDensity) {
        triggerHaptic()
        viewModelScope.launch { repo.preferences.setControlDensity(density) }
    }

    fun setFitOneScreen(enabled: Boolean) {
        triggerHaptic()
        viewModelScope.launch { repo.preferences.setFitOneScreen(enabled) }
    }

    fun setRemoteStyle(style: RemoteStyle) {
        triggerHaptic()
        viewModelScope.launch { repo.preferences.setRemoteStyle(style) }
    }

    fun exportSettingsBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val contents = repo.preferences.exportSettingsBackup()
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use {
                    it.write(contents.toByteArray(Charsets.UTF_8))
                } ?: error("Couldn't open the backup file for writing.")
            }.onSuccess { showFeedback("Settings backup exported") }
             .onFailure { showFeedback("Backup export failed: ${it.message ?: "unknown error"}", isError = true) }
        }
    }

    fun importSettingsBackup(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val contents = getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Couldn't open that backup file.")
                repo.preferences.importSettingsBackup(contents).also { restored ->
                    if (!restored) error("That backup is invalid or uses an unsupported version.")
                }
            }.onSuccess { showFeedback("Settings restored") }
             .onFailure { showFeedback("Import failed: ${it.message ?: "unknown error"}", isError = true) }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { repo.preferences.setDarkMode(enabled) }
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch { repo.preferences.setAutoReconnect(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.preferences.setHapticsEnabled(enabled) }
    }

    // ---- TVs Management & SSDP Discovery ----

    fun scanForTvs() {
        if (_isScanningTvs.value) return
        viewModelScope.launch {
            _isScanningTvs.value = true
            _discoveredTvs.value = emptyList()
            val found = container.ssdpScanner.scanForSonyTvs()
            _discoveredTvs.value = found
            _isScanningTvs.value = false
            if (found.isEmpty()) {
                showFeedback("No Sony TVs responded — check Wi-Fi & IP Control", isError = false)
            } else {
                showFeedback("Found ${found.size} Sony TV(s) on Wi-Fi")
            }
        }
    }

    fun saveTv(tv: SavedTvEntity, selectAsActive: Boolean = true) {
        viewModelScope.launch {
            val normalizedPort = if (tv.port == 52323 || tv.port == 8069) 80 else tv.port
            val normalizedTv = tv.copy(port = normalizedPort)
            val id = repo.saveTv(normalizedTv)
            val saved = normalizedTv.copy(id = id)
            if (selectAsActive) {
                consecutiveNetworkFailures = 0
                repo.preferences.setActiveTvId(id)
                _connectionState.value = ConnectionState.CONNECTING
                val effective = maybeAutoFixPort(saved)
                refreshTvStatusInternal(effective, silent = false)
            }
            BraviaRemoteWidgetProvider.requestUpdateAll(getApplication())
            showFeedback("Saved ${saved.name}")
        }
    }

    fun deleteTv(tv: SavedTvEntity) {
        viewModelScope.launch {
            repo.deleteTv(tv)
            showFeedback("Removed ${tv.name}")
            BraviaRemoteWidgetProvider.requestUpdateAll(getApplication())
        }
    }

    fun toggleFavoriteTv(tv: SavedTvEntity) {
        viewModelScope.launch { repo.toggleFavorite(tv) }
    }

    // ---- Sony Bravia 4-digit PIN Pairing (actRegister) & Inline PSK Setup ----

    private var currentPairingClientId: String = ""
    private var currentPairingTvId: Long = -1L

    private fun generatePairingClientId(): String {
        val suffix = ((System.currentTimeMillis() / 100L) % 0xFFFFFFL).toString(16).padStart(6, '0')
        return "DeckRemote:$suffix"
    }

    private fun pairingNickname(): String {
        val cleanModel = Build.MODEL.replace(Regex("[^A-Za-z0-9 ]"), "").trim().take(16)
        return if (cleanModel.isNotBlank()) "DeckRemote $cleanModel" else "DeckRemote"
    }

    fun startPinPairing(tv: SavedTvEntity? = uiState.value.activeTv) {
        val target = tv ?: run {
            showFeedback("Select a Sony TV first", isError = true)
            return
        }
        viewModelScope.launch {
            val effective = maybeAutoFixPort(target)
            if (currentPairingTvId != effective.id || currentPairingClientId.isBlank()) {
                currentPairingTvId = effective.id
                currentPairingClientId = generatePairingClientId()
            }
            val prevSeq = _pinPairing.value.pinRequestSeq
            DebugLogStore.info("AUTH", "Requesting PIN pairing", "host=${effective.ipAddress}:${effective.port} clientId=$currentPairingClientId")
            _pinPairing.value = PinPairingUiState(
                tv = effective,
                isLoading = true,
                awaitingPinEntry = _pinPairing.value.tv?.id == effective.id && _pinPairing.value.awaitingPinEntry,
                pskSuggested = false,
                pinRequestSeq = prevSeq,
                message = "Requesting 4-digit registration code on ${effective.name}…"
            )
            when (val res = repo.apiClient.requestPinPairing(effective, currentPairingClientId, pairingNickname())) {
                is BraviaResult.Success -> {
                    val token = res.data
                    if (!token.isNullOrBlank()) {
                        repo.updateTvAuthCookie(effective.id, token)
                        _pinPairing.value = PinPairingUiState()
                        showFeedback("Paired with ${effective.name}!")
                        refreshTvStatusInternal(effective.copy(authCookie = token), silent = false)
                    } else {
                        _pinPairing.value = PinPairingUiState(
                            tv = effective,
                            awaitingPinEntry = true,
                            pskSuggested = false,
                            pinRequestSeq = prevSeq + 1,
                            message = "TV responded OK without a new cookie. If a code is shown on screen, enter it below."
                        )
                    }
                }
                is BraviaResult.AuthError -> {
                    val isBusy503 = res.httpCode == 503
                    _pinPairing.value = PinPairingUiState(
                        tv = effective,
                        isLoading = false,
                        awaitingPinEntry = true,
                        pskSuggested = false,
                        pinRequestSeq = if (isBusy503) prevSeq else prevSeq + 1,
                        message = res.message
                    )
                }
                is BraviaResult.NetworkError -> {
                    _pinPairing.value = PinPairingUiState(
                        tv = effective,
                        isLoading = false,
                        awaitingPinEntry = false,
                        pskSuggested = false,
                        pinRequestSeq = prevSeq,
                        errorMessage = "${res.message}. Make sure the TV is on and on the same Wi-Fi."
                    )
                }
                is BraviaResult.ApiError -> {
                    _pinPairing.value = PinPairingUiState(
                        tv = effective,
                        isLoading = false,
                        awaitingPinEntry = false,
                        pskSuggested = res.code == 403,
                        pinRequestSeq = prevSeq,
                        errorMessage = res.message
                    )
                }
            }
        }
    }

    fun submitPinPairing(pin: String) {
        val target = _pinPairing.value.tv ?: return
        val cleanPin = pin.trim()
        if (cleanPin.length < 4) {
            _pinPairing.update { it.copy(errorMessage = "Enter all 4 digits shown on the TV.") }
            return
        }
        val clientId = currentPairingClientId.ifBlank { generatePairingClientId() }
        viewModelScope.launch {
            _pinPairing.update { it.copy(isLoading = true, errorMessage = null) }
            when (val res = repo.apiClient.completePinPairing(target, clientId, pairingNickname(), cleanPin)) {
                is BraviaResult.Success -> {
                    val token = res.data.orEmpty()
                    if (token.isNotBlank()) {
                        repo.updateTvAuthCookie(target.id, token)
                    }
                    currentPairingClientId = ""
                    currentPairingTvId = -1L
                    _pinPairing.value = PinPairingUiState()
                    consecutiveNetworkFailures = 0
                    showFeedback("Paired with ${target.name}!")
                    refreshTvStatusInternal(target.copy(authCookie = token.ifBlank { target.authCookie }), silent = false)
                }
                is BraviaResult.AuthError -> {
                    _pinPairing.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
                is BraviaResult.NetworkError -> {
                    _pinPairing.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
                is BraviaResult.ApiError -> {
                    _pinPairing.update { it.copy(isLoading = false, errorMessage = res.message) }
                }
            }
        }
    }

    fun saveAndVerifyPsk(psk: String) {
        val target = _pinPairing.value.tv ?: uiState.value.activeTv ?: return
        val cleanPsk = psk.trim()
        if (cleanPsk.isEmpty()) {
            _pinPairing.update { it.copy(errorMessage = "Enter the Pre-Shared Key set on your Sony TV.") }
            return
        }
        viewModelScope.launch {
            _pinPairing.update { it.copy(isLoading = true, errorMessage = null, message = "Testing Pre-Shared Key with ${target.name}…") }
            val candidate = target.copy(psk = cleanPsk, authCookie = "")
            when (val test = repo.apiClient.getSystemDetails(candidate)) {
                is BraviaResult.Success -> {
                    val autoMac = test.data.second.ifBlank { candidate.macAddress }
                    val savedTv = candidate.copy(macAddress = autoMac)
                    repo.saveTv(savedTv)
                    currentPairingClientId = ""
                    currentPairingTvId = -1L
                    _pinPairing.value = PinPairingUiState()
                    consecutiveNetworkFailures = 0
                    showFeedback("PSK verified & connected to ${target.name}!")
                    refreshTvStatusInternal(savedTv, silent = false)
                }
                is BraviaResult.AuthError -> {
                    _pinPairing.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "The TV at ${target.ipAddress} (${target.modelName}) rejected that PSK (HTTP ${test.httpCode}). Double-check the exact case-sensitive key set on that TV."
                        )
                    }
                }
                is BraviaResult.NetworkError -> {
                    _pinPairing.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Could not reach TV to verify PSK: ${test.message}"
                        )
                    }
                }
                is BraviaResult.ApiError -> {
                    _pinPairing.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "TV returned error: ${test.message}"
                        )
                    }
                }
            }
        }
    }

    fun dismissPinPairing() {
        _pinPairing.value = PinPairingUiState()
    }

    fun fixTvPortTo80(tv: SavedTvEntity? = uiState.value.activeTv) {
        val target = tv ?: return
        viewModelScope.launch {
            repo.updateTvPort(target.id, 80)
            DebugLogStore.info("APP", "Switched TV port to 80", target.name)
            showFeedback("Switched ${target.name} to port 80")
            val updated = target.copy(port = 80)
            refreshTvStatusInternal(updated, silent = false)
            runDiagnostics()
        }
    }

    // ---- Auto-Troubleshoot ----

    fun runDiagnostics() {
        if (_isRunningDiagnostics.value) return
        viewModelScope.launch {
            _isRunningDiagnostics.value = true
            val results = container.troubleshooter.runDiagnostics(uiState.value.activeTv) { partial ->
                _diagnosticSteps.value = partial
            }
            _diagnosticSteps.value = results
            _isRunningDiagnostics.value = false
        }
    }

    fun rescanAndFixIp() {
        viewModelScope.launch {
            _isScanningTvs.value = true
            val found = container.ssdpScanner.scanForSonyTvs()
            _discoveredTvs.value = found
            _isScanningTvs.value = false
            val active = uiState.value.activeTv
            val matched = if (active != null) findMatchingDiscoveredTv(active, found) else null
            when {
                found.isEmpty() -> {
                    showFeedback("No Sony Bravia TV responded on Wi-Fi", isError = true)
                }
                active != null && matched != null -> {
                    repo.updateTvEndpoint(active.id, matched.ipAddress, matched.port, matched.udn)
                    showFeedback("Matched ${matched.friendlyName} (${matched.ipAddress}:${matched.port})")
                    runDiagnostics()
                }
                active != null && found.size == 1 -> {
                    val match = found.first()
                    repo.updateTvEndpoint(active.id, match.ipAddress, match.port, match.udn)
                    showFeedback("Matched ${match.friendlyName} (${match.ipAddress}:${match.port})")
                    runDiagnostics()
                }
                else -> {
                    showFeedback("Found ${found.size} Sony TVs — pick the right one in the TVs tab")
                }
            }
        }
    }

    // ---- Automations ----

    fun saveAutomation(
        id: Long = 0L,
        name: String,
        tvId: Long,
        isScheduled: Boolean,
        hour: Int,
        minute: Int,
        daysMask: Int,
        actions: List<AutomationActionStep>,
        isEnabled: Boolean = true
    ) {
        viewModelScope.launch {
            val entity = AutomationEntity(
                id = id,
                name = name.trim().ifBlank { "TV Routine" },
                tvId = tvId,
                isScheduled = isScheduled,
                hour = hour,
                minute = minute,
                daysMask = daysMask,
                isEnabled = isEnabled,
                actionsSerialized = AutomationCodec.encode(actions)
            )
            val savedId = repo.saveAutomation(entity)
            val persisted = entity.copy(id = savedId)
            container.automationScheduler.schedule(persisted)
            showFeedback("Saved automation '${persisted.name}'")
        }
    }

    fun toggleAutomation(automation: AutomationEntity) {
        viewModelScope.launch {
            val next = !automation.isEnabled
            repo.setAutomationEnabled(automation.id, next)
            if (next) {
                container.automationScheduler.schedule(automation.copy(isEnabled = true))
                showFeedback("Enabled '${automation.name}'")
            } else {
                container.automationScheduler.cancel(automation.id)
                showFeedback("Paused '${automation.name}'")
            }
        }
    }

    fun runAutomationNow(automation: AutomationEntity) {
        triggerHaptic()
        viewModelScope.launch {
            val res = repo.executeAutomation(automation)
            res.onSuccess { showFeedback(it) }
                .onFailure { showFeedback(it.message ?: "Automation failed", isError = true) }
        }
    }

    fun deleteAutomation(automation: AutomationEntity) {
        viewModelScope.launch {
            container.automationScheduler.cancel(automation.id)
            repo.deleteAutomation(automation)
            showFeedback("Deleted '${automation.name}'")
        }
    }

    // ---- Widget Customization ----

    fun saveWidgetConfig(tvId: Long, theme: WidgetThemeStyle, buttons: List<WidgetAction>) {
        viewModelScope.launch {
            repo.preferences.setWidgetConfig(tvId, theme, buttons)
            BraviaRemoteWidgetProvider.requestUpdateAll(getApplication())
            showFeedback("Widget style & buttons updated")
        }
    }

    // ---- Debug & Troubleshooting Logs ----

    fun buildDebugLogExport(): String {
        val state = uiState.value
        return DebugLogStore.buildExportText(state.activeTv, state.connectionState.name)
    }

    fun copyDebugLogs() {
        val exportText = buildDebugLogExport()
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("DeckRemote Debug Logs", exportText))
        showFeedback("Copied debug logs (${debugLogs.value.size} entries)")
    }

    fun saveDebugLogsToUri(uri: Uri) {
        viewModelScope.launch {
            val exportText = buildDebugLogExport()
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(exportText.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Could not open destination file")
                }
            }
            result.onSuccess {
                DebugLogStore.info("APP", "Exported debug log file", "entries=${debugLogs.value.size}")
                showFeedback("Saved debug log file")
            }.onFailure { err ->
                DebugLogStore.error("APP", "Failed to save debug log file", err.message ?: "IO error")
                showFeedback("Failed to save log file", isError = true)
            }
        }
    }

    fun clearDebugLogs() {
        DebugLogStore.clear()
        showFeedback("Debug logs cleared")
    }

    // ---- Helpers ----

    fun dismissFeedback() {
        _feedback.value = null
    }

    private fun showFeedback(message: String, isError: Boolean = false) {
        _feedback.value = CommandFeedback(message, isError)
        if (isError) {
            DebugLogStore.warn("UI", message)
        }
    }

    private fun triggerHaptic() {
        if (!uiState.value.preferences.hapticsEnabled) return
        val ctx = getApplication<Application>()
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vibrator?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                it.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                it.vibrate(18L)
            }
        }
    }

    class Factory(
        private val application: Application,
        private val container: AppContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DeckRemoteViewModel(application, container) as T
        }
    }
}

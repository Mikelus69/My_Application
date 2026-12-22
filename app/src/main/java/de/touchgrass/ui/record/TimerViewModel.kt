package de.touchgrass.ui.record

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.touchgrass.data.ApiException
import de.touchgrass.data.SportApi
import de.touchgrass.data.TimerState
import de.touchgrass.data.TimerStore
import de.touchgrass.data.Track
import de.touchgrass.data.TrackStore
import de.touchgrass.data.apiCall
import de.touchgrass.data.dto.SportDto
import de.touchgrass.recording.Recorder
import de.touchgrass.recording.RecordingAccess
import de.touchgrass.recording.RecordingParts
import de.touchgrass.recording.recordingParts
import de.touchgrass.recording.recordingPermissions
import de.touchgrass.ui.activities.label
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock

data class TimerUiState(
    val sports: List<SportDto> = emptyList(),
    val sportsError: String? = null,
    val sportCode: String? = null,
    val timer: TimerState? = null,
    val error: String? = null,
    val openForm: Boolean = false,
    val track: Track? = null,
    val access: RecordingAccess = RecordingAccess(),
    val batterySaverSeen: Boolean = false,
) {
    val recordingLabel: String? get() = if (timer != null) null else sports.firstOrNull { it.code == sportCode }?.recordingLabel()
    val parts: RecordingParts? get() = track?.let { recordingParts(it, access) }
    val hints: List<String> get() = track?.let { recordingHints(it, access) }.orEmpty()
    val batterySaverWarning: Boolean get() = access.batterySaver && !batterySaverSeen && parts?.route == true
}

class TimerViewModel(
    private val api: SportApi,
    private val timerStore: TimerStore,
    private val tracks: TrackStore,
    private val recorder: Recorder,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val _state = MutableStateFlow(TimerUiState(access = recorder.access()))
    val state: StateFlow<TimerUiState> = _state.asStateFlow()

    // „⏹ Stopp“ öffnet das Formular erst, wenn der pausierte Timer gespeichert ist. Bis dahin steht in der Pause noch „▶ Weiter“ da, und ein Tipp darauf würde die Aufzeichnung neben dem Formular neu starten.
    private var stopping = false

    init {
        loadSports()
        viewModelScope.launch {
            timerStore.state.collect { timer ->
                _state.update { it.copy(timer = timer, sportCode = timer?.sportCode ?: it.sportCode) }
            }
        }
        viewModelScope.launch {
            tracks.track.collect { track -> _state.update { it.copy(track = track) } }
        }
    }

    fun loadSports() {
        viewModelScope.launch {
            try {
                val sports = apiCall { api.sports() }
                _state.update { it.copy(sports = sports, sportsError = null) }
            } catch (e: ApiException) {
                _state.update { it.copy(sportsError = e.message) }
            }
        }
    }

    fun onSportChange(code: String) = _state.update { it.copy(sportCode = code, error = null) }

    fun permissionsForStart(sdkInt: Int): List<String> {
        val current = _state.value
        return recordingPermissions(current.sports.firstOrNull { it.code == current.sportCode }, recorder.access().stepCounter, sdkInt)
    }

    fun refreshAccess() {
        val access = recorder.access()
        _state.update { it.copy(access = access, batterySaverSeen = it.batterySaverSeen && access.batterySaver) }
    }

    fun onBatterySaverSeen() = _state.update { it.copy(batterySaverSeen = true) }

    fun start() {
        val current = _state.value
        if (current.timer != null) return
        val sportCode = current.sportCode ?: return _state.update { it.copy(error = "Bitte eine Sportart wählen.") }
        val recordingSport = current.sports.firstOrNull { it.code == sportCode }?.takeIf { it.tracksRoute || it.countsSteps }
        _state.update { it.copy(access = recorder.access(), batterySaverSeen = false) }
        if (recordingSport != null) {
            tracks.start(Track(sportLabel = recordingSport.label(), tracksRoute = recordingSport.tracksRoute, countsSteps = recordingSport.countsSteps))
        } else {
            tracks.clear()
        }
        val timer = TimerState(sportCode, clock.instant())
        viewModelScope.launch {
            timerStore.save(timer)
            if (recordingSport != null) recorder.start(timer)
        }
    }

    fun pause() {
        val timer = _state.value.timer ?: return
        recorder.stop()
        tracks.update(Track::pause)
        save(timer.pause(clock.instant()))
    }

    fun resume() {
        if (stopping) return
        val timer = _state.value.timer?.resume(clock.instant()) ?: return
        refreshAccess()
        tracks.update(Track::resume)
        viewModelScope.launch {
            timerStore.save(timer)
            if (tracks.track.value != null) recorder.start(timer)
        }
    }

    fun stop() {
        val timer = _state.value.timer ?: return
        stopping = true
        recorder.stop()
        tracks.update(Track::pause)
        viewModelScope.launch {
            timerStore.save(timer.pause(clock.instant()))
            _state.update { it.copy(openForm = true) }
        }
    }

    fun onFormOpened() {
        stopping = false
        _state.update { it.copy(openForm = false) }
    }

    private fun save(timer: TimerState) {
        viewModelScope.launch { timerStore.save(timer) }
    }
}

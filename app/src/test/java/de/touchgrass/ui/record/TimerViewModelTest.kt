package de.touchgrass.ui.record

import de.touchgrass.data.TimerState
import de.touchgrass.data.TimerStore
import de.touchgrass.data.Track
import de.touchgrass.data.TrackStore
import de.touchgrass.data.dto.SportDto
import de.touchgrass.recording.RecordingAccess
import de.touchgrass.recording.RecordingParts
import de.touchgrass.testing.FakeRecorder
import de.touchgrass.testing.FakeSportApi
import de.touchgrass.testing.FakeTimerStore
import de.touchgrass.testing.MainDispatcherRule
import de.touchgrass.testing.recordingSports
import de.touchgrass.testing.testSports
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class TimerViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    @get:Rule
    val folder = TemporaryFolder()

    private val now = Instant.parse("2026-10-05T08:15:30Z")
    private val clock = Clock.fixed(now, ZoneId.of("Europe/Berlin"))

    private val api = object : FakeSportApi() {
        override suspend fun sports(): List<SportDto> = testSports
    }

    private val recordingApi = object : FakeSportApi() {
        override suspend fun sports(): List<SportDto> = recordingSports
    }

    private val tracks by lazy { TrackStore(File(folder.root, "track.json")) }

    private val recorder = FakeRecorder()

    @Test
    fun `Start ohne Sportart zeigt einen Hinweis`() {
        val store = FakeTimerStore()
        val viewModel = TimerViewModel(api, store, tracks, recorder, clock)

        viewModel.start()

        assertEquals("Bitte eine Sportart wählen.", viewModel.state.value.error)
        assertNull(store.current.value)
    }

    @Test
    fun `Start und Pause landen im TimerStore`() {
        val store = FakeTimerStore()
        val viewModel = TimerViewModel(api, store, tracks, recorder, clock)

        viewModel.onSportChange("RUNNING")
        viewModel.start()
        assertEquals(TimerState("RUNNING", now), store.current.value)
        assertEquals(TimerState("RUNNING", now), viewModel.state.value.timer)

        viewModel.pause()
        assertEquals(now, store.current.value?.pausedSince)

        viewModel.resume()
        assertEquals(false, store.current.value?.isPaused)
    }

    @Test
    fun `gespeicherter Timer erscheint nach einem Neustart`() {
        val running = TimerState("CYCLING", now.minus(Duration.ofMinutes(10)))

        val viewModel = TimerViewModel(api, FakeTimerStore(running), tracks, recorder, clock)

        assertEquals(running, viewModel.state.value.timer)
        assertEquals("CYCLING", viewModel.state.value.sportCode)
        assertEquals(testSports, viewModel.state.value.sports)
    }

    @Test
    fun `Stopp pausiert den Timer und öffnet das Formular`() {
        val store = FakeTimerStore(TimerState("RUNNING", now.minus(Duration.ofMinutes(10))))
        val viewModel = TimerViewModel(api, store, tracks, recorder, clock)

        viewModel.stop()

        assertEquals(now, store.current.value?.pausedSince)
        assertTrue(viewModel.state.value.openForm)
        viewModel.onFormOpened()
        assertFalse(viewModel.state.value.openForm)
    }

    @Test
    fun `Sportarten lassen sich nach einem Fehler erneut laden`() {
        var calls = 0
        val failingOnce = object : FakeSportApi() {
            override suspend fun sports(): List<SportDto> = if (calls++ == 0) throw IOException("offline") else testSports
        }
        val viewModel = TimerViewModel(failingOnce, FakeTimerStore(), tracks, recorder, clock)
        assertEquals("Server nicht erreichbar", viewModel.state.value.sportsError)

        viewModel.loadSports()

        assertEquals(testSports, viewModel.state.value.sports)
        assertNull(viewModel.state.value.sportsError)
    }

    @Test
    fun `Start mit Strecke und Schritten legt den Zwischenspeicher an und startet den Dienst, ein zweiter Start ändert nichts`() {
        val viewModel = TimerViewModel(recordingApi, FakeTimerStore(), tracks, recorder, clock)

        viewModel.onSportChange("RUNNING")
        val preview = viewModel.state.value.recordingLabel
        viewModel.start()
        viewModel.start()

        val state = viewModel.state.value
        assertEquals("📍 Strecke und 👟 Schritte werden aufgezeichnet", preview)
        assertNull(state.recordingLabel)
        assertEquals(Track("🏃 Joggen", tracksRoute = true, countsSteps = true), tracks.track.value)
        assertEquals(Track("🏃 Joggen", tracksRoute = true, countsSteps = true), state.track)
        assertEquals(listOf(TimerState("RUNNING", now)), recorder.started)
        assertEquals(RecordingParts(route = true, steps = true), state.parts)
        assertEquals(emptyList<String>(), state.hints)
    }

    @Test
    fun `Sportart ohne Aufzeichnung startet keinen Dienst und löscht einen alten Zwischenspeicher`() {
        tracks.start(Track("🏃 Joggen", tracksRoute = true, countsSteps = true))
        val viewModel = TimerViewModel(recordingApi, FakeTimerStore(), tracks, recorder, clock)

        viewModel.onSportChange("YOGA")
        val preview = viewModel.state.value.recordingLabel
        val permissions = viewModel.permissionsForStart(33)
        viewModel.start()

        val state = viewModel.state.value
        assertNull(preview)
        assertEquals(emptyList<String>(), permissions)
        assertEquals(TimerState("YOGA", now), state.timer)
        assertNull(tracks.track.value)
        assertFalse(File(folder.root, "track.json").exists())
        assertEquals(emptyList<TimerState>(), recorder.started)
        assertNull(state.parts)
        assertEquals(emptyList<String>(), state.hints)
    }

    @Test
    fun `fehlender genauer Standort und fehlender Schrittzähler erscheinen als Hinweise`() {
        recorder.granted = RecordingAccess(notifications = true)
        val viewModel = TimerViewModel(recordingApi, FakeTimerStore(), tracks, recorder, clock)

        viewModel.onSportChange("RUNNING")
        val permissions = viewModel.permissionsForStart(33)
        viewModel.start()

        val state = viewModel.state.value
        assertEquals(
            listOf("android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION", "android.permission.POST_NOTIFICATIONS"),
            permissions,
        )
        assertEquals(TimerState("RUNNING", now), state.timer)
        assertEquals(RecordingParts(route = false, steps = false), state.parts)
        assertEquals(listOf(NO_FINE_LOCATION, NO_STEP_COUNTER), state.hints)

        recorder.granted = recorder.granted.copy(fineLocation = true)
        viewModel.refreshAccess()
        assertEquals(RecordingParts(route = true, steps = false), viewModel.state.value.parts)
        assertEquals(listOf(NO_STEP_COUNTER), viewModel.state.value.hints)
    }

    @Test
    fun `Energiesparmodus öffnet ein Popup, das beim Ausschalten verschwindet und beim Einschalten wiederkommt`() {
        recorder.granted = recorder.granted.copy(batterySaver = true)
        val viewModel = TimerViewModel(recordingApi, FakeTimerStore(), tracks, recorder, clock)

        viewModel.onSportChange("RUNNING")
        assertFalse(viewModel.state.value.batterySaverWarning)
        viewModel.start()
        assertTrue(viewModel.state.value.batterySaverWarning)

        recorder.granted = recorder.granted.copy(batterySaver = false)
        viewModel.refreshAccess()
        assertFalse(viewModel.state.value.batterySaverWarning)

        recorder.granted = recorder.granted.copy(batterySaver = true)
        viewModel.refreshAccess()
        assertTrue(viewModel.state.value.batterySaverWarning)
    }

    @Test
    fun `ein bestätigtes Popup bleibt weg, bis der Energiesparmodus neu eingeschaltet wird`() {
        recorder.granted = recorder.granted.copy(batterySaver = true)
        val viewModel = TimerViewModel(recordingApi, FakeTimerStore(), tracks, recorder, clock)
        viewModel.onSportChange("RUNNING")
        viewModel.start()

        viewModel.onBatterySaverSeen()
        assertFalse(viewModel.state.value.batterySaverWarning)
        viewModel.refreshAccess()
        viewModel.pause()
        viewModel.resume()
        assertFalse(viewModel.state.value.batterySaverWarning)

        recorder.granted = recorder.granted.copy(batterySaver = false)
        viewModel.refreshAccess()
        recorder.granted = recorder.granted.copy(batterySaver = true)
        viewModel.refreshAccess()
        assertTrue(viewModel.state.value.batterySaverWarning)
    }

    @Test
    fun `die nächste Aufzeichnung zeigt das bestätigte Popup wieder`() {
        recorder.granted = recorder.granted.copy(batterySaver = true)
        val store = FakeTimerStore()
        val viewModel = TimerViewModel(recordingApi, store, tracks, recorder, clock)
        viewModel.onSportChange("RUNNING")
        viewModel.start()
        viewModel.onBatterySaverSeen()

        store.current.value = null
        tracks.clear()
        viewModel.start()

        assertTrue(viewModel.state.value.batterySaverWarning)
    }

    @Test
    fun `ohne aufgezeichnete Strecke kein Popup zum Energiesparmodus`() {
        recorder.granted = recorder.granted.copy(batterySaver = true, fineLocation = false)
        val viewModel = TimerViewModel(recordingApi, FakeTimerStore(), tracks, recorder, clock)

        viewModel.onSportChange("RUNNING")
        viewModel.start()

        assertFalse(viewModel.state.value.batterySaverWarning)
    }

    @Test
    fun `Pause beendet den Dienst und vergisst den Zählerstand, Weiter hebt die Pause auf und startet ihn neu`() {
        val store = FakeTimerStore()
        val pausedWhenSaved = mutableListOf<Boolean?>()
        val watched = object : TimerStore by store {
            override suspend fun save(state: TimerState) {
                pausedWhenSaved += tracks.track.value?.paused
                store.save(state)
            }
        }
        val viewModel = TimerViewModel(recordingApi, watched, tracks, recorder, clock)
        viewModel.onSportChange("RUNNING")
        viewModel.start()
        tracks.update { it.resume().withStepCounter(1000f).withStepCounter(1100f) }

        viewModel.pause()
        val paused = tracks.track.value
        recorder.granted = RecordingAccess(fineLocation = true, notifications = true)
        viewModel.resume()

        val state = viewModel.state.value
        assertEquals(1, recorder.stops)
        assertEquals(true, paused?.paused)
        assertNull(paused?.lastStepCounter)
        assertEquals(100, paused?.steps)
        assertEquals(false, store.current.value?.isPaused)
        assertEquals(listOf(TimerState("RUNNING", now), TimerState("RUNNING", now)), recorder.started)
        assertEquals(RecordingParts(route = true, steps = false), state.parts)
        assertEquals(listOf(NO_STEP_COUNTER), state.hints)
        assertEquals(false, tracks.track.value?.paused)
        assertEquals(listOf(false, true, false), pausedWhenSaved)
    }

    @Test
    fun `Stopp beendet den Dienst`() {
        val store = FakeTimerStore()
        val viewModel = TimerViewModel(recordingApi, store, tracks, recorder, clock)
        viewModel.onSportChange("CYCLING")
        viewModel.start()
        tracks.update { it.resume().withLocation(48.0, 11.0, 5f).withLocation(48.1, 11.0, 5f) }

        viewModel.stop()

        assertEquals(1, recorder.stops)
        assertEquals(true, tracks.track.value?.paused)
        assertEquals(listOf(listOf(listOf(48.0, 11.0), listOf(48.1, 11.0))), tracks.track.value?.route())
        assertTrue(File(folder.root, "track.json").exists())
        assertEquals(now, store.current.value?.pausedSince)
        assertTrue(viewModel.state.value.openForm)

        viewModel.resume()
        assertEquals(1, recorder.started.size)
        assertEquals(true, tracks.track.value?.paused)
        assertEquals(now, store.current.value?.pausedSince)

        viewModel.onFormOpened()
        viewModel.resume()
        assertEquals(2, recorder.started.size)
        assertEquals(false, tracks.track.value?.paused)
    }

    @Test
    fun `Distanz und Schritte kommen live aus dem Zwischenspeicher`() {
        val viewModel = TimerViewModel(recordingApi, FakeTimerStore(), tracks, recorder, clock)
        viewModel.onSportChange("RUNNING")
        viewModel.start()

        tracks.update { it.resume().withLocation(48.0, 11.0, 5f).withLocation(48.1, 11.0, 5f).withStepCounter(1000f).withStepCounter(4120f) }

        val state = viewModel.state.value
        assertEquals(11119, state.track?.distanceM())
        assertEquals(3120, state.track?.steps)
        assertEquals(RecordingParts(route = true, steps = true), state.parts)
    }
}

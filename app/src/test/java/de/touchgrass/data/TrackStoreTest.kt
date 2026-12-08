package de.touchgrass.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class TrackStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "track.json") }
    private val tmp by lazy { File(folder.root, "track.json.tmp") }

    private val running = Track("🏃 Joggen", tracksRoute = true, countsSteps = true)

    @Test
    fun `Aufzeichnung übersteht einen neuen Speicher auf derselben Datei`() {
        val store = TrackStore(file)
        store.start(running)
        store.update { it.resume().withLocation(48.1642, 11.6056, 5f).withLocation(48.1651, 11.6071, 5f) }
        store.update { it.resume().withStepCounter(12110f).withStepCounter(15230f) }

        val reopened = TrackStore(file)

        assertEquals(store.track.value, reopened.track.value)
        assertEquals(
            """{"sportLabel":"🏃 Joggen","tracksRoute":true,"countsSteps":true,"segments":[[[48.1642,11.6056],[48.1651,11.6071]],[]],"steps":3120,"lastStepCounter":15230.0}""",
            file.readText(),
        )
        assertFalse(tmp.exists())
    }

    @Test
    fun `clear löscht Datei und Zustand`() {
        val store = TrackStore(file)
        store.start(running)
        tmp.writeText("Rest eines abgebrochenen Schreibens")

        store.clear()

        assertNull(store.track.value)
        assertFalse(file.exists())
        assertFalse(tmp.exists())
        assertNull(TrackStore(file).track.value)
    }

    @Test
    fun `ohne Aufzeichnung ändert update nichts`() {
        val store = TrackStore(file)

        store.update { it.resume().withLocation(48.0, 11.0, 5f) }

        assertNull(store.track.value)
        assertFalse(file.exists())

        store.start(running.pause())
        file.delete()
        store.update { it.withLocation(48.0, 11.0, 5f) }

        assertEquals(running.pause(), store.track.value)
        assertFalse(file.exists())
    }

    @Test
    fun `kaputte Datei ergibt keine Aufzeichnung`() {
        val broken = listOf("", """{"sportLabel":"🏃 Joggen","tracksRoute":tr""", """{"segments":[]}""").map { content ->
            file.writeText(content)
            TrackStore(file).track.value
        }
        val store = TrackStore(file)
        store.start(running)

        assertEquals(listOf(null, null, null), broken)
        assertEquals(running, TrackStore(file).track.value)
    }

    @Test
    fun `ein Schreibfehler beendet die Aufzeichnung nicht`() {
        val errors = mutableListOf<IOException>()
        val store = TrackStore(File(folder.root, "fehlt/track.json"), onWriteError = { errors += it })

        store.start(running)

        assertEquals(running, store.track.value)
        assertEquals(1, errors.size)
    }
}

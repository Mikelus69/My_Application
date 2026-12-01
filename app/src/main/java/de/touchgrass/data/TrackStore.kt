package de.touchgrass.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class TrackStore(private val file: File, private val onWriteError: (IOException) -> Unit = {}) {
    private val json = Json { ignoreUnknownKeys = true }
    private val tmp = File(file.path + ".tmp")
    private val _track = MutableStateFlow(read())
    val track: StateFlow<Track?> = _track.asStateFlow()

    @Synchronized
    fun start(track: Track) {
        write(track)
    }

    @Synchronized
    fun update(change: (Track) -> Track) {
        val current = _track.value ?: return
        val changed = change(current)
        if (changed !== current) write(changed)
    }

    @Synchronized
    fun clear() {
        _track.value = null
        file.delete()
        tmp.delete()
    }

    private fun read(): Track? =
        try {
            json.decodeFromString(Track.serializer(), file.readText())
        } catch (e: IOException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }

    private fun write(track: Track) {
        _track.value = track
        try {
            tmp.writeText(json.encodeToString(Track.serializer(), track))
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE)
        } catch (e: IOException) {
            // Ein Schreibfehler, etwa bei vollem Speicher, beendet die Aufzeichnung nicht; sie läuft im Speicher weiter, den Fehler bekommt onWriteError. Nur wenn Android die App vor dem nächsten gelungenen Schreiben beendet, fehlen die neuen Werte.
            onWriteError(e)
        }
    }
}

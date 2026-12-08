package de.touchgrass.data

import de.touchgrass.data.dto.SportDto
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Sportarten ändern sich nur mit einer neuen Migration, also reicht eine Anfrage pro App-Start. Ein Fehler wird nicht gemerkt. */
class CachingSportApi(private val api: SportApi) : SportApi by api {
    private val lock = Mutex()
    private var sports: List<SportDto>? = null

    override suspend fun sports(): List<SportDto> = lock.withLock {
        sports ?: api.sports().also { sports = it }
    }
}

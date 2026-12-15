package de.touchgrass.ui.profile

import de.touchgrass.data.AuthSession
import de.touchgrass.data.AuthState
import de.touchgrass.data.dto.ChangePasswordRequest
import de.touchgrass.data.dto.GoalType
import de.touchgrass.data.dto.UpdateMeRequest
import de.touchgrass.data.dto.UserDto
import de.touchgrass.testing.FakeSportApi
import de.touchgrass.testing.FakeTokenStore
import de.touchgrass.testing.MainDispatcherRule
import de.touchgrass.testing.httpError
import de.touchgrass.testing.testUser
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class SettingsViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule()

    private val session = AuthSession(FakeTokenStore("token-123"), CoroutineScope(mainRule.dispatcher))

    private open inner class Api(private val user: UserDto = testUser) : FakeSportApi() {
        var sentUpdate: UpdateMeRequest? = null
        override suspend fun me() = user
        override suspend fun updateMe(body: UpdateMeRequest): UserDto {
            sentUpdate = body
            return user.copy(weightKg = body.weightKg ?: user.weightKg, goalType = body.goalType ?: user.goalType, goalTarget = body.goalTarget ?: user.goalTarget)
        }
    }

    @Test
    fun `lädt das Profil in die Felder`() {
        val viewModel = SettingsViewModel(Api(testUser.copy(weightKg = 78.5, goalType = GoalType.ACTIVITIES, goalTarget = 4)), session)

        val state = viewModel.state.value
        assertFalse(state.loading)
        assertEquals("78,5", state.weight)
        assertEquals(78.5, state.saved?.weightKg)
        assertEquals(GoalType.ACTIVITIES, state.goalType)
        assertEquals("4", state.goalTarget)
    }

    @Test
    fun `Buchstaben im Gewicht ergeben einen Feldfehler ohne Serveraufruf`() {
        val api = Api()
        val viewModel = SettingsViewModel(api, session)

        viewModel.onWeightChange("viel")
        viewModel.saveWeight()

        assertEquals("Bitte eine Zahl eingeben, z. B. 78,5.", viewModel.state.value.fieldErrors["weightKg"])
        assertNull(api.sentUpdate)
        assertFalse(viewModel.state.value.done)
    }

    @Test
    fun `falsches altes Passwort erscheint am Feld`() {
        val api = object : Api() {
            override suspend fun changePassword(body: ChangePasswordRequest): Unit = throw httpError(
                400,
                """{"error":"VALIDATION_ERROR","message":"Das bisherige Passwort ist falsch.","field":"oldPassword"}""",
            )
        }
        val viewModel = SettingsViewModel(api, session)

        viewModel.changePassword()

        assertEquals("Das bisherige Passwort ist falsch.", viewModel.state.value.fieldErrors["oldPassword"])
        assertFalse(viewModel.state.value.done)
    }

    @Test
    fun `Konto löschen meldet ab`() {
        val api = object : Api() {
            override suspend fun deleteMe() = Unit
        }
        val viewModel = SettingsViewModel(api, session)

        viewModel.deleteAccount()

        assertEquals(AuthState.LoggedOut, session.state.value)
    }

    @Test
    fun `nach einem Ladefehler zeigt Erneut versuchen das Profil`() {
        var calls = 0
        val failingOnce = object : Api() {
            override suspend fun me(): UserDto = if (calls++ == 0) throw IOException("offline") else testUser.copy(goalTarget = 200)
        }
        val viewModel = SettingsViewModel(failingOnce, session)
        assertEquals("Server nicht erreichbar", viewModel.state.value.loadError)

        viewModel.load()

        assertNull(viewModel.state.value.loadError)
        assertEquals("200", viewModel.state.value.goalTarget)
    }

    @Test
    fun `Gewicht speichern schickt nur das Gewicht mit Punkt statt Komma`() {
        val api = Api()
        val viewModel = SettingsViewModel(api, session)

        viewModel.onWeightChange("80,5")
        viewModel.saveWeight()

        assertEquals(UpdateMeRequest(weightKg = 80.5), api.sentUpdate)
        val state = viewModel.state.value
        assertEquals(80.5, state.saved?.weightKg)
        assertEquals("Gespeichert.", state.message)
        assertTrue(state.done)
    }

    @Test
    fun `Wochenziel speichern schickt nur Zielart und Zahl`() {
        val api = Api()
        val viewModel = SettingsViewModel(api, session)

        viewModel.onGoalTypeChange(GoalType.ACTIVITIES)
        viewModel.onGoalTargetChange("4")
        viewModel.saveGoal()

        assertEquals(UpdateMeRequest(goalType = GoalType.ACTIVITIES, goalTarget = 4), api.sentUpdate)
        val state = viewModel.state.value
        assertEquals(4, state.saved?.goalTarget)
        assertEquals("Gespeichert.", state.message)
        assertTrue(state.done)
    }

    @Test
    fun `leeres Gewicht schickt nichts und schließt die Unterseite`() {
        val api = Api()
        val viewModel = SettingsViewModel(api, session)

        viewModel.saveWeight()

        assertNull(api.sentUpdate)
        assertNull(viewModel.state.value.message)
        assertTrue(viewModel.state.value.done)
    }

    @Test
    fun `Wochenziel ohne ganze Zahl ergibt einen Feldfehler ohne Serveraufruf`() {
        val api = Api()
        val viewModel = SettingsViewModel(api, session)

        viewModel.onGoalTargetChange("viel")
        viewModel.saveGoal()

        assertEquals("Bitte eine ganze Zahl eingeben.", viewModel.state.value.fieldErrors["goalTarget"])
        assertNull(api.sentUpdate)
        assertFalse(viewModel.state.value.done)
    }

    @Test
    fun `Fehler beim Speichern lässt die Unterseite offen`() {
        val offline = object : Api() {
            override suspend fun updateMe(body: UpdateMeRequest): UserDto = throw IOException("offline")
        }
        val viewModel = SettingsViewModel(offline, session)

        viewModel.onGoalTargetChange("200")
        viewModel.saveGoal()

        assertEquals("Server nicht erreichbar", viewModel.state.value.error)
        assertFalse(viewModel.state.value.done)
    }

    @Test
    fun `Öffnen einer Unterseite verwirft nicht gespeicherte Eingaben`() {
        val viewModel = SettingsViewModel(Api(testUser.copy(weightKg = 78.5)), session)
        viewModel.onWeightChange("")
        viewModel.saveWeight()
        assertTrue(viewModel.state.value.done)
        viewModel.onWeightChange("viel")
        viewModel.saveWeight()
        viewModel.onGoalTargetChange("300")
        viewModel.onOldPasswordChange("geheim123")
        viewModel.onNewPasswordChange("nochgeheimer456")

        viewModel.startEditing()

        val state = viewModel.state.value
        assertEquals("78,5", state.weight)
        assertEquals("150", state.goalTarget)
        assertEquals("", state.oldPassword)
        assertEquals("", state.newPassword)
        assertEquals(emptyMap<String, String>(), state.fieldErrors)
        assertNull(state.message)
        assertNull(state.error)
        assertFalse(state.done)
    }

    @Test
    fun `geändertes Passwort leert die Felder und schließt die Unterseite`() {
        val api = object : Api() {
            override suspend fun changePassword(body: ChangePasswordRequest) = Unit
        }
        val viewModel = SettingsViewModel(api, session)
        viewModel.onOldPasswordChange("geheim123")
        viewModel.onNewPasswordChange("nochgeheimer456")

        viewModel.changePassword()

        val state = viewModel.state.value
        assertEquals("", state.oldPassword)
        assertEquals("", state.newPassword)
        assertEquals("Passwort geändert.", state.message)
        assertTrue(state.done)
    }

    @Test
    fun `das Signal zum Schließen gilt nur einmal`() {
        val viewModel = SettingsViewModel(Api(), session)
        viewModel.saveWeight()

        viewModel.onDoneHandled()

        assertFalse(viewModel.state.value.done)
    }

    @Test
    fun `Wochenziel in der Übersicht`() {
        assertEquals("150 Minuten pro Woche", goalSummary(GoalType.MINUTES, 150))
        assertEquals("4 Aktivitäten pro Woche", goalSummary(GoalType.ACTIVITIES, 4))
        assertEquals("2000 kcal pro Woche", goalSummary(GoalType.KCAL, 2000))
    }

    @Test
    fun `Gewicht in der Übersicht`() {
        assertEquals("78,5 kg", weightSummary(78.5))
        assertEquals("Nicht angegeben", weightSummary(null))
    }

    @Test
    fun `zweites Speichern während einer laufenden Anfrage schickt nichts`() {
        val release = CompletableDeferred<Unit>()
        var calls = 0
        val api = object : Api() {
            override suspend fun updateMe(body: UpdateMeRequest): UserDto {
                calls++
                release.await()
                return super.updateMe(body)
            }
        }
        val viewModel = SettingsViewModel(api, session)

        viewModel.onGoalTargetChange("200")
        viewModel.saveGoal()
        viewModel.saveGoal()

        assertEquals(1, calls)

        release.complete(Unit)

        assertTrue(viewModel.state.value.done)
        assertEquals(1, calls)
    }
}

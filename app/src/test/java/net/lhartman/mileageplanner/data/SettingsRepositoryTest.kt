package net.lhartman.mileageplanner.data

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class SettingsRepositoryTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(
            SharedPreferencesSettingsRepository.PREFS_NAME,
            Context.MODE_PRIVATE,
        ).edit().clear().commit()
    }

    @Test
    fun showWeeklyChangeVisualization_defaultsToTrueWhenUnset() {
        val prefs = context.getSharedPreferences(
            SharedPreferencesSettingsRepository.PREFS_NAME,
            Context.MODE_PRIVATE,
        )
        val repository = SharedPreferencesSettingsRepository(prefs)

        assertTrue(repository.showWeeklyChangeVisualization.value)
    }

    @Test
    fun setShowWeeklyChangeVisualization_updatesStateFlowAndPersistsPreference() {
        val prefs = context.getSharedPreferences(
            SharedPreferencesSettingsRepository.PREFS_NAME,
            Context.MODE_PRIVATE,
        )
        val repository = SharedPreferencesSettingsRepository(prefs)

        repository.setShowWeeklyChangeVisualization(false)
        assertFalse(repository.showWeeklyChangeVisualization.value)

        val reloadedRepository = SharedPreferencesSettingsRepository(prefs)
        assertFalse(reloadedRepository.showWeeklyChangeVisualization.value)

        reloadedRepository.setShowWeeklyChangeVisualization(true)
        assertTrue(reloadedRepository.showWeeklyChangeVisualization.value)

        val reloadedAgain = SharedPreferencesSettingsRepository(prefs)
        assertTrue(reloadedAgain.showWeeklyChangeVisualization.value)
    }
}

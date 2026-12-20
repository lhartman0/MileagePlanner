package net.lhartman.mileageplanner.data

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface SettingsRepository {
    val showWeeklyChangeVisualization: StateFlow<Boolean>

    fun setShowWeeklyChangeVisualization(enabled: Boolean)
}

class SharedPreferencesSettingsRepository(
    private val sharedPreferences: SharedPreferences,
) : SettingsRepository {

    private val _showWeeklyChangeVisualization = MutableStateFlow(
        sharedPreferences.getBoolean(
            KEY_SHOW_WEEKLY_CHANGE_VISUALIZATION,
            DEFAULT_SHOW_WEEKLY_CHANGE_VISUALIZATION,
        ),
    )
    override val showWeeklyChangeVisualization: StateFlow<Boolean> =
        _showWeeklyChangeVisualization.asStateFlow()

    override fun setShowWeeklyChangeVisualization(enabled: Boolean) {
        sharedPreferences.edit {
            putBoolean(KEY_SHOW_WEEKLY_CHANGE_VISUALIZATION, enabled)
        }
        _showWeeklyChangeVisualization.value = enabled
    }

    companion object {
        const val PREFS_NAME = "mileage_planner_settings"
        const val KEY_SHOW_WEEKLY_CHANGE_VISUALIZATION = "show_weekly_change_visualization"
        const val DEFAULT_SHOW_WEEKLY_CHANGE_VISUALIZATION = true
    }
}

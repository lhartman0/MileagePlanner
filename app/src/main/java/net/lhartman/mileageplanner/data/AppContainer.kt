package net.lhartman.mileageplanner.data

import android.content.Context

interface AppContainer {
    val mileageRepository: MileageRepository
    val settingsRepository: SettingsRepository
}

class AppDataContainer(private val context: Context) : AppContainer {

    override val mileageRepository: MileageRepository by lazy {
        OfflineMileageRepository(MileageDatabase.getDatabase(context).dayMileageDao())
    }

    override val settingsRepository: SettingsRepository by lazy {
        SharedPreferencesSettingsRepository(
            context.getSharedPreferences(
                SharedPreferencesSettingsRepository.PREFS_NAME,
                Context.MODE_PRIVATE,
            ),
        )
    }
}

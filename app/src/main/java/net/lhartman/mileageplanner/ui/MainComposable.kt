package net.lhartman.mileageplanner.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import net.lhartman.mileageplanner.R
import net.lhartman.mileageplanner.ui.theme.MileagePlannerTheme

private const val PLANNER_STATE_KEY = "planner"

@OptIn(PreviewOnly::class)
@Preview
@Composable
private fun MainComposablePreview() {
    MileagePlannerTheme {
        MainComposable(viewModel = MileageViewModelPreviewImpl())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainComposable(
    viewModel: MileageViewModel = viewModel(
        modelClass = MileageViewModelImpl::class,
        factory = AppViewModelProvider.Factory
    ),
) {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val showWeeklyChangeVisualization by viewModel.showWeeklyChangeVisualization.collectAsState()
    val saveableStateHolder = rememberSaveableStateHolder()

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    if (showSettings) {
        SettingsScreen(
            showWeeklyChangeVisualization = showWeeklyChangeVisualization,
            onShowWeeklyChangeVisualizationChange = viewModel::setShowWeeklyChangeVisualization,
            onNavigateBack = { showSettings = false },
        )
    } else {
        saveableStateHolder.SaveableStateProvider(key = PLANNER_STATE_KEY) {
            ComposeLocalWrapper {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        TopAppBar(
                            title = {},
                            actions = {
                                IconButton(onClick = { showSettings = true }) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = stringResource(R.string.settings),
                                    )
                                }
                            },
                        )
                    },
                    snackbarHost = { SnackbarHost(LocalSnackbarHostState.current) },
                ) { innerPadding ->
                    MileageSliderPager(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}


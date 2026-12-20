package net.lhartman.mileageplanner.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import net.lhartman.mileageplanner.ui.theme.MileagePlannerTheme

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    MileagePlannerTheme {
        SettingsScreen(
            showWeeklyChangeVisualization = true,
            onShowWeeklyChangeVisualizationChange = {},
            onNavigateBack = {},
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    showWeeklyChangeVisualization: Boolean,
    onShowWeeklyChangeVisualizationChange: (Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            ListItem(
                headlineContent = { Text("Weekly change visualization") },
                supportingContent = {
                    Text("Show the weekly trend chart and week-over-week change indicator")
                },
                trailingContent = {
                    Switch(
                        checked = showWeeklyChangeVisualization,
                        onCheckedChange = null,
                    )
                },
                modifier = Modifier.toggleable(
                    value = showWeeklyChangeVisualization,
                    role = Role.Switch,
                    onValueChange = onShowWeeklyChangeVisualizationChange,
                ),
            )
        }
    }
}

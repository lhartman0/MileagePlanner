package net.lhartman.mileageplanner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.lhartman.mileageplanner.R
import net.lhartman.mileageplanner.data.DayMileage
import net.lhartman.mileageplanner.data.WeekChange
import net.lhartman.mileageplanner.data.WeekChangeType
import net.lhartman.mileageplanner.data.calculateWeekChange
import net.lhartman.mileageplanner.data.toCleanPlainString
import net.lhartman.mileageplanner.ui.theme.DeltaDecreaseDark
import net.lhartman.mileageplanner.ui.theme.DeltaDecreaseLight
import net.lhartman.mileageplanner.ui.theme.DeltaIncreaseDark
import net.lhartman.mileageplanner.ui.theme.DeltaIncreaseLight
import net.lhartman.mileageplanner.ui.theme.DeltaLargeJumpDark
import net.lhartman.mileageplanner.ui.theme.DeltaLargeJumpLight
import net.lhartman.mileageplanner.utils.getMonday
import net.lhartman.mileageplanner.utils.getSunday
import net.lhartman.mileageplanner.utils.getWeek
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private const val SLIDER_DEFAULT_MAX = 26
private const val LARGE_JUMP_BADGE_ALPHA = 0.16f

val dateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")

@OptIn(PreviewOnly::class)
@Preview(showBackground = true)
@Composable
private fun MileageSliderGroupPreview() {
    ComposeLocalWrapper {
        MileageSliderGroup(LocalDate.now(), MileageViewModelPreviewImpl())
    }
}

@Composable
fun MileageSliderGroup(
    dayInWeek: LocalDate,
    viewModel: MileageViewModel,
    modifier: Modifier = Modifier,
    previousWeekTotal: BigDecimal = BigDecimal.ZERO,
    showWeekChangeIndicator: Boolean = true,
) {
    val mileageList = viewModel.getMileageValues(dayInWeek)
        .collectAsState(initial = emptyList()).value

    Column(
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp))
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val monday = dayInWeek.getMonday()
        val isCurrentWeek = monday == LocalDate.now().getMonday()
        val mondayStr = monday.format(dateTimeFormatter)
        val sundayStr = dayInWeek.getSunday().format(dateTimeFormatter)
        Text(
            text = "$mondayStr to $sundayStr",
            style = MaterialTheme.typography.headlineSmall.copy(
                color = if (isCurrentWeek) MaterialTheme.colorScheme.primary else Color.Unspecified
            ),
        )

        TotalMileageAndCopyPasteRow(
            dayInWeek = dayInWeek,
            mileageList = mileageList,
            previousWeekTotal = previousWeekTotal,
            showWeekChangeIndicator = showWeekChangeIndicator,
            viewModel = viewModel,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            mileageList.forEach { dayMileage ->
                MileageSlider(dayMileage = dayMileage, sliderMax = SLIDER_DEFAULT_MAX) {
                    val newDayMileage = dayMileage.copy(mileage = it.toBigDecimal())
                    viewModel.updateMileage(newDayMileage)
                }
            }
        }
    }
}

@Composable
private fun TotalMileageAndCopyPasteRow(
    dayInWeek: LocalDate,
    mileageList: List<DayMileage>,
    previousWeekTotal: BigDecimal,
    showWeekChangeIndicator: Boolean,
    viewModel: MileageViewModel,
    modifier: Modifier = Modifier,
) {
    val currentTotal = mileageList.fold(BigDecimal.ZERO) { acc, dayMileage ->
        acc + dayMileage.mileage
    }
    val totalMileage = currentTotal.toCleanPlainString()
    val weekChange = calculateWeekChange(currentTotal, previousWeekTotal)
    val snackbarHostState = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()

    Row(
        modifier = modifier
            .padding(top = 12.dp, bottom = 20.dp)
            .padding(horizontal = 16.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = {
                viewModel.copyWeek(mileageList)
                scope.launch {
                    showCopySnackbar(snackbarHostState)
                }
            },
        ) {
            Icon(
                painter = painterResource(id = R.drawable.baseline_content_copy_24),
                contentDescription = "Copy week",
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Total: $totalMileage",
                style = MaterialTheme.typography.headlineMedium,
            )
            if (showWeekChangeIndicator) {
                WeekChangeIndicator(weekChange = weekChange)
            }
        }
        IconButton(
            onClick = {
                viewModel.pasteWeek(dayInWeek.getWeek())
                scope.launch {
                    showPasteSnackbar(dayInWeek, mileageList, viewModel, snackbarHostState)
                }
            },
            enabled = viewModel.copiedWeekStateFlow.collectAsState().value.isNotEmpty(),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.baseline_content_paste_24),
                contentDescription = "Pastes copied week",
            )
        }
    }
}

@Composable
private fun WeekChangeIndicator(
    weekChange: WeekChange,
    modifier: Modifier = Modifier,
) {
    val label = weekChange.formatLabel()
    val isDark = isSystemInDarkTheme()
    val textColor = when (weekChange.type) {
        WeekChangeType.INCREASE_MODERATE -> if (isDark) DeltaIncreaseDark else DeltaIncreaseLight
        WeekChangeType.INCREASE_LARGE -> if (isDark) DeltaLargeJumpDark else DeltaLargeJumpLight
        WeekChangeType.DECREASE -> if (isDark) DeltaDecreaseDark else DeltaDecreaseLight
        WeekChangeType.FLAT, WeekChangeType.HIDDEN -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val backgroundColor = if (weekChange.type == WeekChangeType.INCREASE_LARGE) {
        textColor.copy(alpha = LARGE_JUMP_BADGE_ALPHA)
    } else {
        Color.Transparent
    }
    val badgeModifier = modifier
        .padding(top = 4.dp)
        .background(
            color = backgroundColor,
            shape = RoundedCornerShape(8.dp),
        )
        .padding(horizontal = 8.dp, vertical = 2.dp)
        .then(if (label == null) Modifier.clearAndSetSemantics {} else Modifier)

    Text(
        text = label.orEmpty(),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (weekChange.type == WeekChangeType.INCREASE_LARGE) {
            FontWeight.SemiBold
        } else {
            FontWeight.Medium
        },
        color = if (label == null) Color.Transparent else textColor,
        modifier = badgeModifier,
    )
}

private suspend fun showCopySnackbar(snackbarHostState: SnackbarHostState) {
    snackbarHostState.currentSnackbarData?.dismiss()
    snackbarHostState.showSnackbar("Week copied!")
}

private suspend fun showPasteSnackbar(
    dayInWeek: LocalDate,
    mileageList: List<DayMileage>,
    viewModel: MileageViewModel,
    snackbarHostState: SnackbarHostState,
) {
    snackbarHostState.currentSnackbarData?.dismiss()
    snackbarHostState.showSnackbar(
        message = "Week pasted!",
        actionLabel = "Undo",
        withDismissAction = true,
    ).also { result ->
        when (result) {
            SnackbarResult.ActionPerformed -> {
                viewModel.copyWeek(mileageList)
                viewModel.pasteWeek(dayInWeek.getWeek())
                viewModel.clearCopiedWeek()
            }
            SnackbarResult.Dismissed -> Unit
        }
    }
}

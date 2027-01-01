package com.emm.mybest.features.home.presentation.pastoutings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.mybest.core.money.Money
import com.emm.mybest.domain.models.DailyCheckType
import com.emm.mybest.domain.usecase.home.PastEvening
import com.emm.mybest.features.home.presentation.checks.ChecksTitle
import com.emm.mybest.features.home.presentation.checks.DayChecks
import com.emm.mybest.features.home.presentation.checks.WaitingCheckIn
import com.emm.mybest.features.home.presentation.checks.previewCheckWeeks
import com.emm.mybest.ui.components.pastouting.PastOutingsEmptyState
import com.emm.mybest.ui.theme.WristbandColor
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

private val ROOM_TO_PIN_CHECKS = 600.dp
private val LIST_TOP_PADDING = 20.dp
private val GUTTER = 24.dp
private val HEADER_BOTTOM_PADDING = 26.dp
private val RISE_TRAVEL = 26.dp
private const val SAMPLE_WRISTBAND_ORDER = 2

@Composable
internal fun PastOutingsContent(
    state: PastOutingsState,
    onOpenResult: (Long) -> Unit,
    onOpenOuting: () -> Unit,
    onOpenCheckIn: () -> Unit,
    onOpenMore: () -> Unit,
    onToggleCheck: (DailyCheckType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = WristbandColor.ofOuting(state.outingNumber)
    val density = LocalDensity.current
    var dockHeight by remember { mutableIntStateOf(0) }
    BoxWithConstraints(modifier.fillMaxSize().background(color.ground)) {
        val areChecksPinned = maxHeight / density.fontScale >= ROOM_TO_PIN_CHECKS
        val checks = @Composable { checksModifier: Modifier ->
            DayChecks(
                weeks = state.checkWeeks,
                today = state.today,
                title = state.checksTitle,
                waitingCheckIn = state.waitingCheckIn,
                ground = color.ground,
                onToggle = onToggleCheck,
                onOpenCheckIn = onOpenCheckIn,
                modifier = checksModifier,
            )
        }
        PastEvenings(
            state = state,
            color = color,
            roomBelow = with(density) { dockHeight.toDp() },
            onOpenResult = onOpenResult,
            checksAboveBands = checks.takeUnless { areChecksPinned },
        )
        Dock(
            mainAction = state.mainAction,
            color = color,
            onOpenOuting = onOpenOuting,
            onOpenMore = onOpenMore,
            modifier = Modifier.align(Alignment.BottomCenter).onSizeChanged { dockHeight = it.height },
            checks = if (areChecksPinned) ({ checks(Modifier) }) else null,
        )
    }
}

@Composable
private fun PastEvenings(
    state: PastOutingsState,
    color: WristbandColor,
    roomBelow: Dp,
    onOpenResult: (Long) -> Unit,
    checksAboveBands: (@Composable (Modifier) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val isOpening = rememberIsOpening()
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = statusBar + LIST_TOP_PADDING, bottom = roomBelow),
    ) {
        item(key = "top") {
            if (state.evenings.isEmpty()) {
                EmptyState(state.outingNumber, isOpening)
            } else {
                MonthHeader(
                    month = state.month,
                    goal = state.goal,
                    goalColor = color.fill,
                    modifier = Modifier.padding(start = GUTTER, end = GUTTER, bottom = HEADER_BOTTOM_PADDING),
                )
            }
        }
        if (checksAboveBands != null) {
            item(key = "checks") {
                checksAboveBands(Modifier.padding(horizontal = GUTTER).padding(bottom = HEADER_BOTTOM_PADDING))
            }
        }
        itemsIndexed(
            items = state.evenings,
            key = { _, evening -> evening.key },
            contentType = { _, evening -> evening::class },
        ) { index, evening ->
            EveningBand(evening, order = index, isOpening, state.highestSpent, onOpenResult)
        }
    }
}

private val PastEvening.key: Any
    get() = when (this) {
        is PastEvening.ClosedOuting -> outingId
        is PastEvening.StayedIn -> appDay.toString()
    }

@Composable
private fun rememberIsOpening(): Boolean {
    var isOpening by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        withFrameNanos {}
        isOpening = false
    }
    return isOpening
}

@Composable
private fun EmptyState(nextOutingNumber: Long, isOpening: Boolean, modifier: Modifier = Modifier) {
    val entrance by rememberEntrance(SAMPLE_WRISTBAND_ORDER, isOpening)
    PastOutingsEmptyState(
        nextOutingNumber = nextOutingNumber,
        modifier = modifier.padding(bottom = HEADER_BOTTOM_PADDING),
        wristbandModifier = Modifier.graphicsLayer {
            alpha = entrance.coerceIn(0f, 1f)
            translationY = (1 - entrance) * RISE_TRAVEL.toPx()
        },
    )
}

private val monthWithOutings = PastOutingsState(
    today = DayOfWeek.THURSDAY,
    outingNumber = 8,
    mainAction = MainAction.GO_OUT,
    month = MonthState("Diciembre", "S/ 510", outingCount = 4, cleanCount = 3),
    goal = GoalState("Viaje a Cusco", "S/ 210", "S/ 900", share = 0.23f),
    evenings = listOf(
        PastEvening.ClosedOuting(LocalDate.parse("2026-12-26"), outingId = 7, Money(210_00), isRelapse = true),
        PastEvening.ClosedOuting(LocalDate.parse("2026-12-19"), outingId = 6, Money(95_00), isRelapse = false),
        PastEvening.StayedIn(LocalDate.parse("2026-12-18")),
        PastEvening.ClosedOuting(LocalDate.parse("2026-12-12"), outingId = 4, Money(65_00), isRelapse = false),
    ),
    highestSpent = Money(210_00),
    waitingCheckIn = null,
    checksTitle = ChecksTitle.SinceRelapse(days = 5),
    checkWeeks = previewCheckWeeks().take(3),
)

@Composable
private fun PastOutingsSample(state: PastOutingsState) {
    PastOutingsContent(
        state = state,
        onOpenResult = {},
        onOpenOuting = {},
        onOpenCheckIn = {},
        onOpenMore = {},
        onToggleCheck = {},
    )
}

@Preview
@Preview(fontScale = 2f)
@Composable
private fun PastOutingsContentPreview() {
    PastOutingsSample(monthWithOutings)
}

@Preview
@Composable
private fun PastOutingsContentEmptyPreview() {
    PastOutingsSample(
        monthWithOutings.copy(
            outingNumber = 1,
            goal = null,
            evenings = emptyList(),
            checksTitle = ChecksTitle.OtherDays,
        ),
    )
}

@Preview
@Composable
private fun PastOutingsContentWithACheckInWaitingPreview() {
    PastOutingsSample(
        monthWithOutings.copy(
            mainAction = MainAction.LIVE_OUTING,
            waitingCheckIn = WaitingCheckIn.OPEN_WRISTBAND,
            checksTitle = ChecksTitle.Today(DayOfWeek.THURSDAY),
        ),
    )
}

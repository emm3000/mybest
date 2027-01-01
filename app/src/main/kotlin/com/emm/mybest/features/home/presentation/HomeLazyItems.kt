package com.emm.mybest.features.home.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.emm.mybest.features.home.presentation.checks.CheckTickets

private val CHECKS_PADDING_VERTICAL = 20.dp

internal fun LazyListScope.checksItem(state: HomeState, onIntent: (HomeIntent) -> Unit) {
    if (state.checkWeeks.isEmpty()) return
    item(contentType = HomeContentType.Checks) {
        CheckTickets(
            weeks = state.checkWeeks,
            today = state.dayOfWeek,
            ground = MaterialTheme.colorScheme.background,
            onToggle = { onIntent(HomeIntent.ToggleDailyCheck(it)) },
            modifier = Modifier.padding(
                horizontal = HOME_SECTION_PADDING_HORIZONTAL,
                vertical = CHECKS_PADDING_VERTICAL,
            ),
        )
    }
}

internal fun LazyListScope.installmentItem(state: HomeState, callbacks: HomeCallbacks) {
    val installment = state.nextInstallment ?: return
    item(contentType = HomeContentType.Installment) {
        HomeInstallmentRow(installment = installment, onClick = callbacks.onInstallmentClick)
    }
}

internal fun LazyListScope.shortcutsItem(state: HomeState, callbacks: HomeCallbacks) {
    item(contentType = HomeContentType.Shortcuts) {
        HomeShortcutsSection(shortcuts = state.shortcuts, onShortcutClick = callbacks.onShortcutClick)
    }
}

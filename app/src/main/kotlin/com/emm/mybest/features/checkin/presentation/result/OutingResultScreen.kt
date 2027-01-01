package com.emm.mybest.features.checkin.presentation.result

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.mybest.ui.components.wristband.wristbandMaterial
import com.emm.mybest.ui.theme.WristbandColor

@Composable
fun OutingResultScreen(
    viewModel: OutingResultViewModel,
    outingNumber: Long,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val result by viewModel.state.collectAsStateWithLifecycle()
    Box(modifier.fillMaxSize().wristbandMaterial(WristbandColor.ofOuting(outingNumber).fill)) {
        result?.let { OutingResultContent(it, onDone) }
    }
}

package com.emm.mybest.core.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel

class EntryProbeViewModel(
    val ids: List<String>,
    val instanceNumber: Int,
    val savedState: SavedStateHandle,
) : ViewModel()

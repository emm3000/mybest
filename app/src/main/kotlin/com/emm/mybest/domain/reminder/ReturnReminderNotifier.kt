package com.emm.mybest.domain.reminder

import com.emm.mybest.domain.outing.LiveOuting

interface ReturnReminderNotifier {
    fun show(outing: LiveOuting)

    fun remove()
}

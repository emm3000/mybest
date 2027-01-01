package com.emm.mybest.domain.usecase.relapse

import com.emm.mybest.domain.models.Relapse
import com.emm.mybest.domain.repository.OutingRepository
import com.emm.mybest.domain.repository.SetupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveRelapsesUseCase(
    private val outingRepository: OutingRepository,
    private val setupRepository: SetupRepository,
) {

    /**
     * Emits the outings that are relapses with their reasons, oldest app day first. A planned outing pending its
     * check-in has not broken a limit yet. Outings are counted per month by app day, and only those past the monthly
     * outing limit are over it; without a limit none is.
     */
    operator fun invoke(): Flow<List<Relapse>> = combine(
        outingRepository.observeAll(),
        setupRepository.observe(),
    ) { outings, setup -> relapsesAmong(outings, setup.monthlyOutingLimit) }
}

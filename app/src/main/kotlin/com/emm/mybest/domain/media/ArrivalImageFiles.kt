package com.emm.mybest.domain.media

interface ArrivalImageFiles {
    suspend fun save(image: PngImage): String
}

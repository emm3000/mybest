package com.emm.mybest.domain.media

import java.io.OutputStream

fun interface PngImage {
    fun writeTo(output: OutputStream)
}

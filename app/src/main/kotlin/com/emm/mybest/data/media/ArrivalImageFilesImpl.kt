package com.emm.mybest.data.media

import android.content.Context
import androidx.core.content.FileProvider
import com.emm.mybest.core.coroutines.CoroutineDispatchers
import com.emm.mybest.domain.media.ArrivalImageFiles
import com.emm.mybest.domain.media.PngImage
import kotlinx.coroutines.withContext
import java.io.File

private const val DIRECTORY = "arrival"
private const val FILE_NAME = "llegue.png"

class ArrivalImageFilesImpl(
    private val context: Context,
    private val dispatchers: CoroutineDispatchers,
) : ArrivalImageFiles {

    override suspend fun save(image: PngImage): String = withContext(dispatchers.io) {
        val directory = File(context.cacheDir, DIRECTORY).apply { mkdirs() }
        val file = File(directory, FILE_NAME)
        file.outputStream().use(image::writeTo)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file).toString()
    }
}

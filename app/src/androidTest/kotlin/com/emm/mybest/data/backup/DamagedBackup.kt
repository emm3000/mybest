package com.emm.mybest.data.backup

import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.RandomAccessFile

private const val ROOT_PAGE_QUERY = "SELECT rootpage FROM sqlite_master WHERE name = ?"
private const val DAMAGED_BYTE = 0xFF.toByte()

internal fun File.overwriteRootPageOf(table: String) =
    editRootPageOf(table) { page -> ByteArray(page.size) { DAMAGED_BYTE } }

internal fun File.alterIndexKey(index: String, key: String) = editRootPageOf(index) { page ->
    val content = page.toString(Charsets.ISO_8859_1)
    check(key in content) { "$index does not hold $key" }
    content.replace(key, key.reversed()).toByteArray(Charsets.ISO_8859_1)
}

private fun File.editRootPageOf(name: String, edit: (ByteArray) -> ByteArray) {
    val (rootPage, pageSize) = SQLiteDatabase.openDatabase(path, null, SQLiteDatabase.OPEN_READWRITE).use { database ->
        DatabaseUtils.longForQuery(database, ROOT_PAGE_QUERY, arrayOf(name)) to database.pageSize
    }
    RandomAccessFile(this, "rw").use { file ->
        val page = ByteArray(pageSize.toInt())
        file.seek((rootPage - 1) * pageSize)
        file.readFully(page)
        file.seek((rootPage - 1) * pageSize)
        file.write(edit(page))
    }
}

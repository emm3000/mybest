package com.emm.mybest.data.backup

import androidx.sqlite.db.SupportSQLiteDatabase
import com.emm.mybest.data.snapshotOf

internal typealias TableRows = Map<String, List<Map<String, String?>>>

internal fun insertOneRowPerTable(database: SupportSQLiteDatabase) {
    snapshotOf(database).keys.forEach { table ->
        val columns = columnTypesOf(database, table)
        val values = columns.map { (name, type) -> sampleValueOf(name, type) }
        database.execSQL("INSERT INTO `$table` (${columns.keys.joinToString()}) VALUES (${values.joinToString()})")
    }
}

internal fun tableRowsOf(database: SupportSQLiteDatabase): TableRows =
    snapshotOf(database).mapValues { (table, rows) ->
        val columns = columnTypesOf(database, table).keys
        rows.map { row -> columns.zip(row).toMap() }
    }

internal fun TableRows.onlyColumnsOf(other: TableRows): TableRows =
    other.mapValues { (table, rows) ->
        val columns = rows.flatMap { it.keys }.toSet()
        get(table).orEmpty().map { row -> row.filterKeys(columns::contains) }
    }

private fun columnTypesOf(database: SupportSQLiteDatabase, table: String): Map<String, String> =
    database.query("PRAGMA table_info(`$table`)").use { cursor ->
        buildMap {
            while (cursor.moveToNext()) {
                put(
                    cursor.getString(cursor.getColumnIndexOrThrow("name")),
                    cursor.getString(cursor.getColumnIndexOrThrow("type")),
                )
            }
        }
    }

private fun sampleValueOf(column: String, type: String): String = when (type) {
    "INTEGER" -> "1"
    "REAL" -> "1.5"
    else -> "'$column'"
}

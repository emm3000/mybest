package com.emm.mybest.data

import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private const val FIRST_SCHEMA_VERSION = 1

internal val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE captured_notification ADD COLUMN notification_key TEXT")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_captured_notification_notification_key " +
                "ON captured_notification (notification_key)",
        )
    }
}

internal val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `note` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`app_day` TEXT NOT NULL, `created_at_epoch_ms` INTEGER NOT NULL, `text` TEXT NOT NULL)",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_app_day` ON `note` (`app_day`)")
    }
}

internal val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `outing_expense` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`outing_id` INTEGER NOT NULL, `logged_at_epoch_ms` INTEGER NOT NULL, " +
                "`amount_cents` INTEGER NOT NULL, `is_drink` INTEGER NOT NULL, " +
                "FOREIGN KEY(`outing_id`) REFERENCES `outing`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_outing_expense_outing_id` ON `outing_expense` (`outing_id`)")
    }
}

internal val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE goal_contribution ADD COLUMN outing_id INTEGER")
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_goal_contribution_outing_id` " +
                "ON `goal_contribution` (`outing_id`)",
        )
    }
}

/** Every migration from [AppDatabase.V1_SCHEMA_VERSION] up to [AppDatabase.SCHEMA_VERSION], in order. */
val ALL_MIGRATIONS: List<Migration> = listOf(MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14)

private val PRE_V1_SCHEMA_VERSIONS = FIRST_SCHEMA_VERSION until AppDatabase.V1_SCHEMA_VERSION

/**
 * Applies the app's migration policy: [ALL_MIGRATIONS] for every version since the v1 baseline,
 * and a recreate only for databases still on a pre-v1 schema.
 */
fun RoomDatabase.Builder<AppDatabase>.withAppMigrations(): RoomDatabase.Builder<AppDatabase> {
    val migrated = ALL_MIGRATIONS.fold(this) { builder, migration -> builder.addMigrations(migration) }
    return PRE_V1_SCHEMA_VERSIONS.fold(migrated) { builder, version ->
        builder.fallbackToDestructiveMigrationFrom(true, version)
    }
}

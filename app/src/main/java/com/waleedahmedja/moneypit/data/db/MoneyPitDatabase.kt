package com.waleedahmedja.moneypit.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        CharityMonthEntity::class,
        CharityDonationEntity::class,
        CharityMonthReviewEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class MoneyPitDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun charityDao(): CharityDao
    abstract fun backupDao(): BackupDao

    companion object {
        const val NAME = "moneypit.db"

        /**
         * Every future schema change adds a real [Migration] here. We never use destructive
         * migrations: user financial data must survive app updates.
         */
        val MIGRATIONS: Array<Migration> = emptyArray()

        /** For tests only: same schema and seeding, but nothing is written to disk. */
        fun buildInMemory(context: Context): MoneyPitDatabase =
            Room.inMemoryDatabaseBuilder(context.applicationContext, MoneyPitDatabase::class.java)
                .addCallback(SeedCallback)
                .build()

        fun build(context: Context): MoneyPitDatabase =
            Room.databaseBuilder(context.applicationContext, MoneyPitDatabase::class.java, NAME)
                .addCallback(SeedCallback)
                .addMigrations(*MIGRATIONS)
                .build()
    }

    /** Inserts the predefined categories once, when the database file is first created. */
    private object SeedCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            val now = System.currentTimeMillis()
            DefaultCategories.all.forEach { seed ->
                val values = ContentValues().apply {
                    put("id", seed.id)
                    put("name", seed.name)
                    put("type", seed.type.name)
                    put("iconId", seed.iconId)
                    put("isPredefined", 1)
                    put("createdAt", now)
                }
                db.insert("categories", SQLiteDatabase.CONFLICT_ABORT, values)
            }
        }
    }
}

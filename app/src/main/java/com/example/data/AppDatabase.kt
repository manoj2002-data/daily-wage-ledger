package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [WorkEntryEntity::class, TonEntryEntity::class, SlabEntryEntity::class],
    version = 4,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workEntryDao(): WorkEntryDao
    abstract fun tonEntryDao(): TonEntryDao
    abstract fun slabEntryDao(): SlabEntryDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ton_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `date` TEXT NOT NULL,
                        `driverName` TEXT NOT NULL,
                        `weightTons` REAL NOT NULL,
                        `ratePerTon` REAL NOT NULL,
                        `loadingPlace` TEXT NOT NULL,
                        `shopName` TEXT NOT NULL,
                        `unloadingPlace` TEXT NOT NULL,
                        `totalAmount` REAL NOT NULL,
                        `numberOfPeople` INTEGER NOT NULL,
                        `perPersonWage` REAL NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `slab_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `date` TEXT NOT NULL,
                        `driverName` TEXT NOT NULL,
                        `materialName` TEXT NOT NULL,
                        `dimensionUnit` TEXT NOT NULL,
                        `width` REAL NOT NULL,
                        `height` REAL NOT NULL,
                        `slabCount` INTEGER NOT NULL,
                        `areaPerSlabSqft` REAL NOT NULL,
                        `totalSqft` REAL NOT NULL,
                        `rateMode` TEXT NOT NULL,
                        `manualRate` REAL NOT NULL,
                        `loadingPlace` TEXT NOT NULL,
                        `shopName` TEXT NOT NULL,
                        `unloadingPlace` TEXT NOT NULL,
                        `totalAmount` REAL NOT NULL,
                        `numberOfPeople` INTEGER NOT NULL,
                        `perPersonWage` REAL NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `work_entries` ADD COLUMN `vehicleNumber` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `ton_entries` ADD COLUMN `vehicleNumber` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `slab_entries` ADD COLUMN `vehicleNumber` TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "loadwage_ledger.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

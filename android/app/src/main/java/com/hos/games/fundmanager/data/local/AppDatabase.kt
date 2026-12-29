package com.hos.games.fundmanager.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        JobOfferEntity::class,
        ObjectiveEntity::class,
        GameSaveEntity::class,
        ResumeExperienceEntity::class
    ],
    version = 10,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun jobOfferDao(): JobOfferDao
    abstract fun objectiveDao(): ObjectiveDao
    abstract fun gameSaveDao(): GameSaveDao
    abstract fun resumeDao(): ResumeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `game_saves` (
                        `userId` TEXT NOT NULL,
                        `offerId` TEXT NOT NULL,
                        `gameName` TEXT NOT NULL,
                        `currentWeekIndex` INTEGER NOT NULL,
                        `dateLabel` TEXT NOT NULL,
                        `boardConfidence` INTEGER NOT NULL,
                        `fundValueUsd` REAL NOT NULL,
                        `salaryEarnedUsd` REAL NOT NULL,
                        `bonusEarnedUsd` REAL NOT NULL,
                        `stateJson` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`userId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `user_profiles` ADD COLUMN `careerEarningsUsd` REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `user_profiles` ADD COLUMN `stars` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `user_profiles` ADD COLUMN `careerWeekIndex` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `user_profiles` ADD COLUMN `careerHistoryJson` TEXT NOT NULL DEFAULT '[]'"
                )
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `resume_experiences` (
                        `id` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `offerId` TEXT NOT NULL,
                        `officeName` TEXT NOT NULL,
                        `city` TEXT NOT NULL,
                        `jobStartWeekIndex` INTEGER NOT NULL,
                        `lastUpdatedWeekIndex` INTEGER NOT NULL,
                        `startMonthYear` TEXT NOT NULL,
                        `endMonthYear` TEXT NOT NULL,
                        `durationWeeks` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `capitalManagedUsd` REAL NOT NULL,
                        `finalFundValueUsd` REAL NOT NULL,
                        `targetReturnPct` REAL NOT NULL,
                        `annualReturnPct` REAL NOT NULL,
                        `worstFall6mPct` REAL NOT NULL,
                        `maxFallLimitPct` REAL NOT NULL,
                        `objectivesMet` INTEGER NOT NULL,
                        `objectivesTotal` INTEGER NOT NULL,
                        `boardMeetingsSurvived` INTEGER NOT NULL,
                        `assetClassesTradedJson` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_resume_experiences_userId` ON `resume_experiences` (`userId`)"
                )
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `job_offers` ADD COLUMN `difficulty` TEXT NOT NULL DEFAULT 'EASY'"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "fund_manager_simulator.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

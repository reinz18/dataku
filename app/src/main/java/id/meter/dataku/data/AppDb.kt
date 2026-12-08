package id.meter.dataku.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UsageBucket::class, QuotaPlan::class, Threshold::class, ThresholdFired::class,
        AppPolicy::class, UsageMode::class, ManualAdjust::class
    ],
    version = 3,
    exportSchema = true
)
abstract class AppDb : RoomDatabase() {
    abstract fun usage(): UsageDao
    abstract fun plan(): PlanDao
    abstract fun appPolicy(): AppPolicyDao
    abstract fun mode(): ModeDao
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `threshold_fired` (
                `planId` INTEGER NOT NULL,
                `level` INTEGER NOT NULL,
                `resetAt` INTEGER NOT NULL,
                `firedAt` INTEGER NOT NULL,
                PRIMARY KEY(`planId`, `level`, `resetAt`)
            )
            """.trimIndent()
        )
        db.execSQL("ALTER TABLE `app_policy` ADD COLUMN `blockSource` TEXT")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE quota_plan ADD COLUMN resetDay INTEGER")
        db.execSQL("ALTER TABLE manual_adjust ADD COLUMN usedBaseline INTEGER")
    }
}

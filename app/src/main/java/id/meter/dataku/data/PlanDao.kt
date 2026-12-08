package id.meter.dataku.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PlanDao {

    @Query("SELECT * FROM quota_plan WHERE id = 1 AND active = 1")
    suspend fun get(): QuotaPlan?

    @Query("SELECT * FROM quota_plan WHERE id = 1 AND active = 1")
    fun observe(): Flow<QuotaPlan?>

    /** Termasuk paket yang limitnya dinonaktifkan. */
    @Query("SELECT * FROM quota_plan WHERE id = 1")
    fun observeAny(): Flow<QuotaPlan?>

    @Query("SELECT * FROM quota_plan WHERE id = 1")
    suspend fun getAny(): QuotaPlan?

    @Upsert
    suspend fun upsert(plan: QuotaPlan)

    @Query("UPDATE quota_plan SET active = 0")
    suspend fun deactivate()

    @Query("SELECT * FROM threshold WHERE planId = :planId ORDER BY percent")
    suspend fun thresholds(planId: Int): List<Threshold>

    @Query("SELECT * FROM threshold WHERE planId = :planId ORDER BY percent")
    fun observeThresholds(planId: Int): Flow<List<Threshold>>

    @Upsert
    suspend fun upsertThresholds(items: List<Threshold>)

    @Query("SELECT EXISTS(SELECT 1 FROM threshold_fired WHERE planId = :planId AND level = :level AND resetAt = :resetAt)")
    suspend fun alreadyFired(planId: Int, level: Int, resetAt: Long): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun markFired(row: ThresholdFired): Long

    @Query("SELECT COUNT(*) FROM threshold_fired WHERE planId = :planId")
    suspend fun firedCount(planId: Int): Int

    @Query("DELETE FROM threshold_fired WHERE resetAt < :before")
    suspend fun pruneFiredBefore(before: Long)

    @Query("SELECT * FROM manual_adjust ORDER BY at DESC LIMIT 1")
    suspend fun lastAdjust(): ManualAdjust?

    @Insert
    suspend fun insertAdjust(adjust: ManualAdjust)

    @Query("DELETE FROM manual_adjust WHERE at < :before")
    suspend fun pruneAdjustBefore(before: Long)
}

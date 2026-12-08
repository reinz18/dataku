package id.meter.dataku.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class AppTotal(
    val packageName: String,
    val label: String?,
    val total: Long,
    val blocked: Boolean
)

data class Point(val at: Long, val total: Long)

@Dao
interface UsageDao {

    @Query("""
        SELECT u.packageName AS packageName, p.label AS label,
               SUM(u.rxBytes + u.txBytes) AS total,
               COALESCE(p.blockedOnMobile, 0) AS blocked
        FROM usage_bucket u LEFT JOIN app_policy p ON p.packageName = u.packageName
        WHERE u.networkType = 0 AND u.bucketStart BETWEEN :from AND :to
        GROUP BY u.packageName ORDER BY total DESC LIMIT :limit
    """)
    suspend fun topConsumers(from: Long, to: Long, limit: Int = 20): List<AppTotal>

    @Query("""
        SELECT u.packageName AS packageName, p.label AS label,
               SUM(u.rxBytes + u.txBytes) AS total,
               COALESCE(p.blockedOnMobile, 0) AS blocked
        FROM usage_bucket u LEFT JOIN app_policy p ON p.packageName = u.packageName
        WHERE u.networkType = 0 AND u.bucketStart BETWEEN :from AND :to
        GROUP BY u.packageName ORDER BY total DESC LIMIT :limit
    """)
    fun observeTopConsumers(from: Long, to: Long, limit: Int = 20): Flow<List<AppTotal>>

    @Query("SELECT COALESCE(SUM(rxBytes + txBytes), 0) FROM usage_bucket WHERE networkType = 0 AND bucketStart >= :since")
    suspend fun mobileUsedSince(since: Long): Long

    @Query("SELECT COALESCE(SUM(rxBytes + txBytes), 0) FROM usage_bucket WHERE networkType = 0 AND bucketStart BETWEEN :from AND :to")
    suspend fun mobileUsedBetween(from: Long, to: Long): Long

    @Query("SELECT COALESCE(SUM(rxBytes + txBytes), 0) FROM usage_bucket WHERE networkType = 1 AND bucketStart BETWEEN :from AND :to")
    suspend fun wifiUsedBetween(from: Long, to: Long): Long

    @Query("""
        SELECT (bucketStart / :step) * :step AS at, SUM(rxBytes + txBytes) AS total
        FROM usage_bucket WHERE networkType = 0 AND bucketStart BETWEEN :from AND :to
        GROUP BY at ORDER BY at
    """)
    fun bucketedBetween(from: Long, to: Long, step: Long): Flow<List<Point>>

    @Query("SELECT bucketStart AS at, SUM(rxBytes + txBytes) AS total FROM usage_bucket WHERE networkType = 0 AND bucketStart >= :from AND bucketStart < :until GROUP BY bucketStart")
    fun observeMobilePoints(from: Long, until: Long): Flow<List<Point>>

    @Query("SELECT * FROM usage_bucket WHERE bucketStart >= :from AND bucketStart < :until")
    suspend fun rowsBetween(from: Long, until: Long): List<UsageBucket>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rows: List<UsageBucket>)

    @Query("DELETE FROM usage_bucket WHERE bucketStart < :before")
    suspend fun pruneOlderThan(before: Long)

    @Query("SELECT COALESCE(MAX(bucketStart), 0) FROM usage_bucket WHERE networkType = 0")
    suspend fun lastMobileBucket(): Long
}

package id.meter.dataku.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "usage_bucket", indices = [Index("packageName"), Index("bucketStart")])
data class UsageBucket(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val uid: Int,
    val rxBytes: Long,
    val txBytes: Long,
    val bucketStart: Long,
    val networkType: Int,
    val isTethered: Boolean = false,
    val sampledAt: Long
)

@Entity(tableName = "quota_plan")
data class QuotaPlan(
    @PrimaryKey val id: Int = 1,
    val totalBytes: Long,
    val resetAt: Long,
    val operatorName: String? = null,
    val isSharedPlan: Boolean = false,
    val sharedNote: String? = null,
    val active: Boolean = true,
    val resetDay: Int? = null
)

@Entity(tableName = "threshold", primaryKeys = ["planId", "level"])
data class Threshold(
    val planId: Int,
    val level: Int,
    val percent: Int,
    val action: String
)

@Entity(tableName = "threshold_fired", primaryKeys = ["planId", "level", "resetAt"])
data class ThresholdFired(
    val planId: Int,
    val level: Int,
    val resetAt: Long,
    val firedAt: Long
)

@Entity(tableName = "app_policy")
data class AppPolicy(
    @PrimaryKey val packageName: String,
    val blockedOnMobile: Boolean = false,
    val blockSource: String? = null,
    val bypassThrottle: Boolean = false,
    val label: String? = null
)

@Entity(tableName = "usage_mode")
data class UsageMode(
    @PrimaryKey val id: Int = 1,
    val mode: String = "NORMAL",
    val protectionEnabled: Boolean = false,
    val autoApplied: Boolean = false
)

@Entity(tableName = "manual_adjust")
data class ManualAdjust(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val at: Long,
    val remainingBytes: Long,
    val sourceNote: String? = null,
    val usedBaseline: Long? = null
)

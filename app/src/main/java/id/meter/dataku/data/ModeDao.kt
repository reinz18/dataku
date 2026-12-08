package id.meter.dataku.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ModeDao {

    @Query("SELECT * FROM usage_mode WHERE id = 1")
    suspend fun get(): UsageMode?

    @Query("SELECT mode FROM usage_mode WHERE id = 1")
    fun observeMode(): Flow<String?>

    @Upsert
    suspend fun upsert(mode: UsageMode)

    @Query("UPDATE usage_mode SET mode = :mode WHERE id = 1")
    suspend fun setMode(mode: String)

    @Query("UPDATE usage_mode SET protectionEnabled = :on WHERE id = 1")
    suspend fun setProtection(on: Boolean)
}

package id.meter.dataku.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppPolicyDao {

    @Query("SELECT packageName FROM app_policy WHERE packageName IN (:pkgs)")
    suspend fun existing(pkgs: List<String>): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(rows: List<AppPolicy>)

    @Query("SELECT * FROM app_policy WHERE packageName = :pkg")
    suspend fun get(pkg: String): AppPolicy?

    /** DIPERBAIKI: dulu juga mensyaratkan blockedOnMobile = 1, sehingga daftar pengecualian hampir selalu kosong. */
    @Query("SELECT packageName FROM app_policy WHERE bypassThrottle = 1")
    suspend fun bypassList(): List<String>

    /** BARU: daftar aplikasi yang harus diputus saat memakai data seluler (dipakai BlockVpnService). */
    @Query("SELECT packageName FROM app_policy WHERE blockedOnMobile = 1 ORDER BY packageName")
    fun observeBlocked(): Flow<List<String>>

    /** Blokir manual dari pengguna: berlaku di semua jaringan (Wi-Fi maupun seluler). */
    @Query("SELECT packageName FROM app_policy WHERE blockedOnMobile = 1 AND blockSource = 'USER' ORDER BY packageName")
    fun observeManual(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM app_policy WHERE blockedOnMobile = 1)")
    suspend fun hasBlocked(): Boolean

    @Query("SELECT packageName FROM app_policy")
    suspend fun allPackages(): List<String>

    @Query("UPDATE app_policy SET blockedOnMobile = 1, blockSource = :source WHERE packageName NOT IN (:bypass) AND (blockSource IS NULL OR blockSource != 'USER')")
    suspend fun blockAllExcept(bypass: List<String>, source: String)

    @Query("UPDATE app_policy SET blockedOnMobile = 1, blockSource = 'USER' WHERE packageName = :pkg")
    suspend fun blockManual(pkg: String)

    @Query("UPDATE app_policy SET blockedOnMobile = 0, blockSource = NULL WHERE packageName = :pkg")
    suspend fun unblock(pkg: String)

    @Query("UPDATE app_policy SET blockedOnMobile = 0, blockSource = NULL WHERE blockSource = 'AUTO_THRESHOLD'")
    suspend fun releaseAuto()
}

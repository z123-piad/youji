package com.youji.fuellog.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FuelDao {
    @Query(
        "SELECT * FROM fuel_records WHERE vehicleId = :vehicleId AND deletedAt IS NULL " +
            "ORDER BY fueledAt ASC, odometer ASC, createdAt ASC"
    )
    fun observeByVehicle(vehicleId: String): Flow<List<RecordEntity>>

    @Query(
        "SELECT * FROM fuel_records WHERE vehicleId = :vehicleId AND deletedAt IS NULL " +
            "ORDER BY fueledAt ASC, odometer ASC, createdAt ASC"
    )
    suspend fun getByVehicle(vehicleId: String): List<RecordEntity>

    @Query("SELECT * FROM fuel_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RecordEntity?

    @Query("SELECT * FROM fuel_records")
    suspend fun getAllRaw(): List<RecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<RecordEntity>)

    @Query("DELETE FROM fuel_records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM fuel_records WHERE vehicleId = :vehicleId")
    suspend fun deleteByVehicle(vehicleId: String)

    @Query("DELETE FROM fuel_records")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM fuel_records WHERE deletedAt IS NULL")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(*) FROM fuel_records WHERE vehicleId = :vehicleId AND deletedAt IS NULL")
    suspend fun countByVehicle(vehicleId: String): Int
}

package com.youji.fuellog.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.youji.fuellog.domain.Vehicle
import com.youji.fuellog.domain.VehicleType
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/**
 * 车辆实体：单个账号（ownerId）可绑定多辆车，记录通过 vehicleId 挂到具体车辆。
 * ownerId 为 null 表示尚未登录时创建的本地车辆，登录后会被当前账号认领。
 */
@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey val id: String,
    val ownerId: String?,
    val name: String,
    val type: String,
    val createdAt: Long
)

fun VehicleEntity.toDomain(): Vehicle = Vehicle(
    id = id,
    ownerId = ownerId,
    name = name,
    type = VehicleType.fromKey(type),
    createdAt = createdAt
)

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY createdAt ASC, id ASC")
    fun observeAll(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles ORDER BY createdAt ASC, id ASC")
    suspend fun getAllRaw(): List<VehicleEntity>

    @Query("SELECT * FROM vehicles WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VehicleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(vehicle: VehicleEntity)

    @Query("UPDATE vehicles SET name = :name, ownerId = COALESCE(:ownerId, ownerId) WHERE id = :id")
    suspend fun renameAndClaim(id: String, name: String, ownerId: String?)

    @Query("DELETE FROM vehicles WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM vehicles")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM vehicles")
    suspend fun count(): Int
}

fun newVehicleEntity(name: String, type: VehicleType, ownerId: String?, now: Long): VehicleEntity =
    VehicleEntity(
        id = UUID.randomUUID().toString(),
        ownerId = ownerId,
        name = name,
        type = type.name,
        createdAt = now
    )

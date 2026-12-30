package com.youji.fuellog.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [RecordEntity::class, VehicleEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun fuelDao(): FuelDao
    abstract fun vehicleDao(): VehicleDao

    companion object {
        /**
         * v1 -> v2：引入 vehicles 表，记录从 vehicleType 挂到 vehicleId。
         * 已有数据按类型映射到三辆默认车辆。
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS vehicles (" +
                        "id TEXT NOT NULL PRIMARY KEY, " +
                        "ownerId TEXT, " +
                        "name TEXT NOT NULL, " +
                        "type TEXT NOT NULL, " +
                        "createdAt INTEGER NOT NULL)"
                )
                db.execSQL("ALTER TABLE fuel_records ADD COLUMN vehicleId TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "INSERT INTO vehicles(id, ownerId, name, type, createdAt) " +
                        "SELECT 'vehicle-fuel', NULL, '我的纯油车', 'FUEL', 0 " +
                        "WHERE NOT EXISTS(SELECT 1 FROM vehicles WHERE id = 'vehicle-fuel')"
                )
                db.execSQL(
                    "INSERT INTO vehicles(id, ownerId, name, type, createdAt) " +
                        "SELECT 'vehicle-hybrid', NULL, '我的混动车', 'HYBRID', 1 " +
                        "WHERE NOT EXISTS(SELECT 1 FROM vehicles WHERE id = 'vehicle-hybrid')"
                )
                db.execSQL(
                    "INSERT INTO vehicles(id, ownerId, name, type, createdAt) " +
                        "SELECT 'vehicle-ev', NULL, '我的纯电车', 'EV', 2 " +
                        "WHERE NOT EXISTS(SELECT 1 FROM vehicles WHERE id = 'vehicle-ev')"
                )
                db.execSQL(
                    "UPDATE fuel_records SET vehicleId = CASE vehicleType " +
                        "WHEN 'FUEL' THEN 'vehicle-fuel' " +
                        "WHEN 'HYBRID' THEN 'vehicle-hybrid' " +
                        "WHEN 'EV' THEN 'vehicle-ev' " +
                        "ELSE vehicleId END"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_fuel_records_vehicleId ON fuel_records(vehicleId)")
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "youji_fuel.db"
            )
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}

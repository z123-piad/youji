package com.youji.fuellog

import android.app.Application
import android.content.Context
import com.youji.fuellog.data.AccountService
import com.youji.fuellog.data.AppDatabase
import com.youji.fuellog.data.BackupService
import com.youji.fuellog.data.FuelRepository
import com.youji.fuellog.data.InvoiceFileStore
import com.youji.fuellog.data.LocalFuelRepository
import com.youji.fuellog.data.LocationService
import com.youji.fuellog.data.MockAccountService
import com.youji.fuellog.data.UpdateService
import com.youji.fuellog.data.UserPreferences

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.create(context)
    val files: InvoiceFileStore = InvoiceFileStore(context)
    val repository: FuelRepository = LocalFuelRepository(database.fuelDao(), database.vehicleDao(), files)
    val preferences: UserPreferences = UserPreferences(context)
    val updateService: UpdateService = UpdateService()
    val locationService: LocationService = LocationService(context)
    val backupService: BackupService = BackupService(context, database.fuelDao(), database.vehicleDao(), files)
    val accountService: AccountService = MockAccountService(preferences)
}

class YoujiApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

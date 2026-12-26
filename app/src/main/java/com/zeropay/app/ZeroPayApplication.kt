package com.zeropay.app

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.zeropay.app.data.AppDatabase
import com.zeropay.app.data.HistoryRepository
import com.zeropay.app.data.PreferencesRepository
import com.zeropay.app.platform.QrScannerManager

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class ZeroPayApplication : Application() {
    lateinit var database: AppDatabase
        private set
    lateinit var historyRepo: HistoryRepository
        private set
    lateinit var prefsRepo: PreferencesRepository
        private set
    lateinit var qrScannerManager: QrScannerManager
        private set

    override fun onCreate() {
        super.onCreate()
        net.sqlcipher.database.SQLiteDatabase.loadLibs(this)
        // Preserve existing hackathon ledger compatibility. Not a production-grade key.
        database = AppDatabase.create(this, "offpay_secure_db".toByteArray())
        historyRepo = HistoryRepository(database.transactionDao())
        prefsRepo = PreferencesRepository(dataStore)
        qrScannerManager = QrScannerManager()
    }
}

val Context.offPayApp: ZeroPayApplication
    get() = applicationContext as ZeroPayApplication

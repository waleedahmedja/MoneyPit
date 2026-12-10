package com.waleedahmedja.moneypit

import android.content.Context
import com.waleedahmedja.moneypit.data.backup.BackupManager
import com.waleedahmedja.moneypit.data.backup.BackupService
import com.waleedahmedja.moneypit.data.db.MoneyPitDatabase
import com.waleedahmedja.moneypit.data.repository.CategoryRepository
import com.waleedahmedja.moneypit.data.repository.CharityRepository
import com.waleedahmedja.moneypit.data.repository.TransactionRepository
import com.waleedahmedja.moneypit.domain.SelectedMonthStore
import com.waleedahmedja.moneypit.preferences.PreferencesRepository
import java.io.File

/**
 * Manual dependency injection: one place that creates the long-lived objects.
 * ViewModels receive what they need from here through their factories.
 */
class AppContainer(
    context: Context,
    val database: MoneyPitDatabase = MoneyPitDatabase.build(context),
    val preferencesRepository: PreferencesRepository = PreferencesRepository.create(context),
    snapshotDir: File = File(context.filesDir, "restore_snapshots")
) {
    val transactionRepository = TransactionRepository(database.transactionDao())
    val categoryRepository = CategoryRepository(database.categoryDao())
    val charityRepository = CharityRepository(database)

    val backupManager = BackupManager(
        context = context.applicationContext,
        service = BackupService(
            database = database,
            readPreferences = { preferencesRepository.current() },
            applyPreferences = { preferencesRepository.applyBackup(it) },
            snapshotDir = snapshotDir,
            appVersion = BuildConfig.VERSION_NAME
        )
    )

    /**
     * True if the person already has records (for example after updating from an earlier version, or
     * after a restore). Onboarding is only for people starting from nothing.
     */
    suspend fun hasUserData(): Boolean {
        val dao = database.backupDao()
        return dao.countTransactions() > 0 || dao.countCharityMonths() > 0 || dao.countCustomCategories() > 0
    }

    /** Browsing month shared across screens; resets to the current month on a fresh launch. */
    val selectedMonth = SelectedMonthStore()
}

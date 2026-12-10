package com.waleedahmedja.moneypit

import android.app.Application

open class MoneyPitApplication : Application() {
    /** Created on first use, so app start-up stays fast. */
    val container: AppContainer by lazy { createContainer() }

    /** Tests override this to run the real app on an in-memory database. */
    protected open fun createContainer(): AppContainer = AppContainer(this)
}

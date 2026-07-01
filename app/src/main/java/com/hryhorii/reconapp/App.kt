package com.hryhorii.reconapp

import android.app.Application
import com.hryhorii.reconapp.data.AppDatabase
import com.hryhorii.reconapp.data.repository.ReconRepository

class App : Application() {
    // Simple manual DI — no Hilt yet, deliberately, to keep the MVP easy to
    // read end-to-end. Swap for Hilt once the screen count grows past ~10.
    lateinit var repository: ReconRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.getInstance(this)
        repository = ReconRepository(db)
    }
}

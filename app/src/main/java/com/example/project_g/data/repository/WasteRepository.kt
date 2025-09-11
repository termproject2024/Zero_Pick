package com.example.project_g.data.repository

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.database.FirebaseDatabase

class WasteApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        // 오프라인 캐시(선택)
        FirebaseDatabase.getInstance().setPersistenceEnabled(true)
    }
}
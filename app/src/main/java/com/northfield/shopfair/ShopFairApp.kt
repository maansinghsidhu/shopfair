package com.northfield.shopfair

import android.app.Application
import com.google.firebase.FirebaseApp

class ShopFairApp : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { FirebaseApp.initializeApp(this) }
    }
}

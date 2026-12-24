package dev.lescheck.app

import android.app.Application
import dev.lescheck.app.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class LesCheckApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@LesCheckApp)
            modules(appModule)
        }
    }
}

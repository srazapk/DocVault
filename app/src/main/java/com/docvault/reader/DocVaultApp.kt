package com.docvault.reader

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import timber.log.Timber

class DocVaultApp : Application() {

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }

        // Initialize PDFBox for Android
        PDFBoxResourceLoader.init(applicationContext)

        Timber.d("DocVault initialized")
    }
}

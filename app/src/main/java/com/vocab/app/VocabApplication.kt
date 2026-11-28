
package com.vocab.app

import android.app.Application

class VocabApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        ThemeManager.applySavedTheme(this)
    }
}

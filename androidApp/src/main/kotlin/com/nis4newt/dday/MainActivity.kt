package com.nis4newt.dday

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = AndroidAppContainer.get(this)
        // build.gradle.kts의 versionName (예: "1.0.1")
        val version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        setContent {
            App(repository = container.repository, lunarConverter = container.lunarConverter, appVersion = version)
        }
    }
}

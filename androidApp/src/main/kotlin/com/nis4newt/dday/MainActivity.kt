package com.nis4newt.dday

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import com.nis4newt.dday.widget.DDayWidget
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val container = AndroidAppContainer.get(this)
        // build.gradle.kts의 versionName (예: "1.0.1")
        val version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()

        // 앱에서 일정이 추가/수정/삭제되면 홈 화면 위젯도 다시 그린다. (처음 읽어 오는 값은 변경이 아니므로 건너뜀)
        lifecycleScope.launch {
            container.repository.observeEvents().drop(1).collect { DDayWidget().updateAll(applicationContext) }
        }

        setContent {
            App(repository = container.repository, lunarConverter = container.lunarConverter, appVersion = version)
        }
    }
}

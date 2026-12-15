package com.wandoo.dday

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import com.wandoo.dday.widget.DDayWidget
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
        // 태그 아이콘을 바꾸거나 태그를 지우면 위젯의 제목 앞 아이콘도 바뀐다.
        lifecycleScope.launch {
            container.tagRepository.observeTags().drop(1).collect { DDayWidget().updateAll(applicationContext) }
        }
        // 색상 팔레트를 바꿔도 위젯 색을 다시 칠한다.
        lifecycleScope.launch {
            container.settings.palette.drop(1).collect { DDayWidget().updateAll(applicationContext) }
        }

        setContent {
            App(
                repository = container.repository,
                tagRepository = container.tagRepository,
                lunarConverter = container.lunarConverter,
                settings = container.settings,
                appVersion = version,
            )
        }
    }

    // 다크 모드 전환 시 화면을 새로 만들지 않으므로(매니페스트 configChanges="uiMode"),
    // 상태 표시줄 아이콘 색(밝은/어두운)을 여기서 다시 맞춘다.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        enableEdgeToEdge()
    }
}

package com.nis4newt.dday.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColor
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.nis4newt.dday.AndroidAppContainer
import com.nis4newt.dday.MainActivity
import com.nis4newt.dday.R
import com.nis4newt.dday.domain.DDayCalculator
import com.nis4newt.dday.ui.EventRow
import com.nis4newt.dday.ui.buildEventRows
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/**
 * 홈 화면 위젯: 오늘 이후 일정을 가까운 순서로 스크롤 목록에 보여 준다.
 *
 * 위젯은 계속 실행되는 화면이 아니다. 아래 provideGlance가 실행될 때 한 번 그려 두면, 홈 화면 앱이
 * 그 그림을 보관했다가 보여 준다. 다시 그리는 때: 위젯을 놓을 때, 앱에서 일정이 바뀔 때, 자정 예약,
 * 시간/시간대 변경.
 */
class DDayWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val rows = loadUpcomingRows(context)
        WidgetMidnightAlarm.schedule(context) // 다음 자정에 D-숫자를 다시 계산하도록 예약
        provideContent { WidgetContent(rows) }
    }

    private suspend fun loadUpcomingRows(context: Context): List<EventRow> {
        val container = AndroidAppContainer.get(context)
        val calculator = DDayCalculator(container.lunarConverter)
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val events = container.repository.observeEvents().first().filterNot { calculator.shouldRemove(it, today) }
        // 위젯은 처음 위치를 정할 수 없으므로(항상 맨 위에서 시작), 지난 일정은 빼고 가까운 일정부터 보여 준다.
        return buildEventRows(events, today, calculator).filter { it.days >= 0 }.take(MAX_ROWS)
    }

    private companion object {
        const val MAX_ROWS = 50
    }
}

// 위젯 색 (밝은 테마 / 어두운 테마). 배경색은 가장자리 흐림 그라데이션(res/values*/widget_colors.xml)과 같아야 한다.
private val BgColor = DayNightColor(day = Color(0xFFF3EDF7), night = Color(0xFF2B2930))
private val TextColor = DayNightColor(day = Color(0xFF1D1B20), night = Color(0xFFE6E0E9))
private val SubTextColor = DayNightColor(day = Color(0xFF49454F), night = Color(0xFFCAC4D0))

@Composable
private fun WidgetContent(rows: List<EventRow>) {
    val openApp = actionStartActivity<MainActivity>()
    val text = TextColor
    val subText = SubTextColor

    Box(
        GlanceModifier
            .fillMaxSize()
            .background(BgColor)
            .cornerRadius(16.dp)
            .clickable(openApp),
    ) {
        if (rows.isEmpty()) {
            Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("다가오는 일정이 없습니다", style = TextStyle(color = subText, fontSize = 13.sp))
            }
        } else {
            LazyColumn(GlanceModifier.fillMaxSize().padding(horizontal = 14.dp)) {
                // 첫/마지막 줄도 흐린 가장자리에서 벗어나 선명하게 보일 수 있도록 위아래 여백
                item { Spacer(GlanceModifier.height(FADE_HEIGHT)) }
                items(rows, itemId = { it.key.hashCode().toLong() }) { row -> WidgetRow(row, openApp, text, subText) }
                item { Spacer(GlanceModifier.height(FADE_HEIGHT)) }
            }
            // 위아래 가장자리를 배경색으로 점점 덮어, 가운데에서 멀수록 흐려 보이게 한다(목록 위에 고정된 덮개).
            Image(
                provider = ImageProvider(R.drawable.widget_fade_top),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxWidth().height(FADE_HEIGHT),
                contentScale = ContentScale.FillBounds,
            )
            Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
                Image(
                    provider = ImageProvider(R.drawable.widget_fade_bottom),
                    contentDescription = null,
                    modifier = GlanceModifier.fillMaxWidth().height(FADE_HEIGHT),
                    contentScale = ContentScale.FillBounds,
                )
            }
        }
    }
}

@Composable
private fun WidgetRow(row: EventRow, onClick: Action, text: ColorProvider, subText: ColorProvider) {
    Row(
        GlanceModifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(GlanceModifier.defaultWeight()) {
            Text(
                row.event.title,
                style = TextStyle(color = text, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
            Text(row.dateLabel(), style = TextStyle(color = subText, fontSize = 11.sp))
        }
        Text(
            DDayCalculator.label(row.days),
            style = TextStyle(color = text, fontSize = 16.sp, fontWeight = FontWeight.Bold),
        )
    }
}

private val FADE_HEIGHT = 28.dp

private fun EventRow.dateLabel(): String =
    "${date.year}.${date.month.number.toString().padStart(2, '0')}.${date.day.toString().padStart(2, '0')}"

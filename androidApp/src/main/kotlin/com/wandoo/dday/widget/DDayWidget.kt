package com.wandoo.dday.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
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
import com.wandoo.dday.AndroidAppContainer
import com.wandoo.dday.MainActivity
import com.wandoo.dday.R
import com.wandoo.dday.domain.DDayCalculator
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.Tag
import com.wandoo.dday.ui.EventRow
import com.wandoo.dday.ui.ThemePalette
import com.wandoo.dday.ui.widgetColors
import com.wandoo.dday.ui.nearestEventRows
import com.wandoo.dday.ui.titleWithIcon
import kotlinx.coroutines.flow.combine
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
        val container = AndroidAppContainer.get(context)
        val calculator = DDayCalculator(container.lunarConverter)
        // 일정이나 태그가 바뀔 때마다 위젯 줄을 다시 계산하는 흐름
        val rowsFlow = combine(container.repository.observeEvents(), container.tagRepository.observeTags()) { events, tags ->
            upcomingRows(events, tags, calculator)
        }
        val initialRows = rowsFlow.first() // 첫 그림이 빈 목록으로 깜빡이지 않도록 미리 한 번 읽어 둔다
        WidgetMidnightAlarm.schedule(context) // 다음 자정에 D-숫자를 다시 계산하도록 예약
        provideContent {
            // 위젯이 방금 그려져 아직 살아 있는 동안(약 45초)에는 다시 그리라고 해도 provideGlance가 다시 실행되지 않고
            // 이 안쪽만 다시 그려진다. 그래서 일정/태그/팔레트는 미리 읽은 값에 묶어 두지 않고,
            // 여기서 지켜보다가 바뀌면 바로 반영한다. (세션이 끝난 뒤의 변경은 앱의 updateAll이 다시 그린다)
            val rows by rowsFlow.collectAsState(initial = initialRows)
            val palette by container.settings.palette.collectAsState()
            val colors = remember(palette) { WidgetColors.from(palette) }
            WidgetContent(rows, colors)
        }
    }

    private fun upcomingRows(events: List<DDayEvent>, tags: List<Tag>, calculator: DDayCalculator): List<WidgetRowData> {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val alive = events.filterNot { calculator.shouldRemove(it, today) }
        val tagsById = tags.associateBy { it.id }
        // 위젯은 처음 위치를 정할 수 없으므로(항상 맨 위에서 시작), 지난 일정은 빼고 가까운 일정부터 보여 준다.
        // 태그 필터는 앱 목록에만 적용하고, 위젯은 모든 일정을 보여 준다.
        // 일정마다 가장 가까운 날짜 하나만(반복 일정도 다음 회차 하나, #20). MAX_ROWS는 일정이 아주 많을 때의 안전장치.
        return nearestEventRows(alive, today, calculator, MAX_ROWS).map { row ->
            WidgetRowData(row, titleWithIcon(row.event.title, row.event.tagId?.let { tagsById[it] }))
        }
    }

    private companion object {
        const val MAX_ROWS = 50
    }
}

/** 위젯 한 줄: 목록 줄 + 화면에 보일 제목(태그 아이콘 포함). */
private class WidgetRowData(val row: EventRow, val title: String)

/**
 * 위젯 색 (밝은 테마 / 어두운 테마). 앱에서 고른 색상 팔레트에서 가져온다.
 * 배경은 팔레트 색이 은은하게 섞인 색(기본 팔레트: E8DEF8 / 4A4458, res/values, res/values-night 폴더의
 * widget_colors.xml 값과 같음). D-숫자는 팔레트 대표색(accent), 오늘(D-Day)은 빨강(today).
 */
private class WidgetColors(
    val bg: ColorProvider,
    val text: ColorProvider,
    val subText: ColorProvider,
    val accent: ColorProvider,
    val today: ColorProvider,
) {
    companion object {
        fun from(palette: ThemePalette): WidgetColors {
            val day = palette.widgetColors(dark = false)
            val night = palette.widgetColors(dark = true)
            return WidgetColors(
                bg = DayNightColor(day = day.background, night = night.background),
                text = DayNightColor(day = day.text, night = night.text),
                subText = DayNightColor(day = day.subText, night = night.subText),
                accent = DayNightColor(day = day.accent, night = night.accent),
                today = DayNightColor(day = day.today, night = night.today),
            )
        }
    }
}

@Composable
private fun WidgetContent(rows: List<WidgetRowData>, colors: WidgetColors) {
    val openApp = actionStartActivity<MainActivity>()
    // 가장자리 흐림 그림(배경색 → 투명)을 팔레트 배경색으로 물들여 배경과 맞춘다.
    val fadeTint = ColorFilter.tint(colors.bg)

    Box(
        GlanceModifier
            .fillMaxSize()
            .background(colors.bg)
            .cornerRadius(16.dp)
            .clickable(openApp),
    ) {
        if (rows.isEmpty()) {
            Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("다가오는 일정이 없습니다", style = TextStyle(color = colors.subText, fontSize = 13.sp))
            }
        } else {
            // 좌우 여백은 목록이 아니라 각 줄에 준다. Android는 목록 여백 안쪽에 스크롤바를 그리므로,
            // 목록에 여백이 없어야 스크롤바가 글자 옆이 아닌 위젯 오른쪽 끝에 붙는다.
            LazyColumn(GlanceModifier.fillMaxSize()) {
                // 첫/마지막 줄도 흐린 가장자리에서 벗어나 선명하게 보일 수 있도록 위아래 여백
                item { Spacer(GlanceModifier.height(FADE_HEIGHT)) }
                items(rows, itemId = { it.row.key.hashCode().toLong() }) { item -> WidgetRow(item.row, item.title, openApp, colors) }
                item { Spacer(GlanceModifier.height(FADE_HEIGHT)) }
            }
            // 위아래 가장자리를 배경색으로 점점 덮어, 가운데에서 멀수록 흐려 보이게 한다(목록 위에 고정된 덮개).
            Image(
                provider = ImageProvider(R.drawable.widget_fade_top),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxWidth().height(FADE_HEIGHT),
                contentScale = ContentScale.FillBounds,
                colorFilter = fadeTint,
            )
            Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
                Image(
                    provider = ImageProvider(R.drawable.widget_fade_bottom),
                    contentDescription = null,
                    modifier = GlanceModifier.fillMaxWidth().height(FADE_HEIGHT),
                    contentScale = ContentScale.FillBounds,
                    colorFilter = fadeTint,
                )
            }
        }
    }
}

@Composable
private fun WidgetRow(row: EventRow, title: String, onClick: Action, colors: WidgetColors) {
    Row(
        GlanceModifier.fillMaxWidth().padding(horizontal = ROW_SIDE_PADDING, vertical = 6.dp).clickable(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(GlanceModifier.defaultWeight()) {
            Text(
                title, // 태그 아이콘 + 제목
                style = TextStyle(color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
            Text(row.dateLabel(), style = TextStyle(color = colors.subText, fontSize = 11.sp))
        }
        Text(
            DDayCalculator.label(row.days),
            // 오늘(D-Day)인 일정은 빨강으로 눈에 띄게
            style = TextStyle(
                color = if (row.days == 0) colors.today else colors.accent,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

private val FADE_HEIGHT = 28.dp
private val ROW_SIDE_PADDING = 14.dp

private fun EventRow.dateLabel(): String =
    "${date.year}.${date.month.number.toString().padStart(2, '0')}.${date.day.toString().padStart(2, '0')}"

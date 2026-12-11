package com.nis4newt.dday.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/**
 * 시스템이 위젯에 보내는 신호를 받는 곳(AndroidManifest.xml에 등록).
 * 기본 신호(위젯 추가/갱신)는 Glance가 처리하고, 여기서는 자정 예약과 시간 변경 때 다시 그린다.
 */
open class DDayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DDayWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            WidgetMidnightAlarm.ACTION_MIDNIGHT, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> {
                // onReceive는 금방 끝나야 하므로, 다 그릴 때까지 시스템에 잠시 기다려 달라고 한다(goAsync).
                val pending = goAsync()
                CoroutineScope(Dispatchers.Default).launch {
                    try {
                        glanceAppWidget.updateAll(context)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}

/**
 * 2×4(세로로 긴) 위젯용. 위젯 선택 화면에는 위젯 하나당 기본 크기 하나만 보이므로, 크기별로 따로 등록한다.
 * 내용과 갱신 방식은 2×2 위젯과 같다(DDayWidget().updateAll은 두 크기 모두 다시 그린다).
 */
class DDayWidgetTallReceiver : DDayWidgetReceiver()

/** 다음 자정(+1초)에 위젯을 다시 그리도록 알람을 예약한다. 같은 알람을 다시 예약하면 덮어쓴다. */
object WidgetMidnightAlarm {
    const val ACTION_MIDNIGHT = "com.nis4newt.dday.widget.MIDNIGHT"

    fun schedule(context: Context) {
        val tz = TimeZone.currentSystemDefault()
        val nextMidnight = Clock.System.todayIn(tz).plus(1, DateTimeUnit.DAY).atStartOfDayIn(tz)
        val intent = Intent(context, DDayWidgetReceiver::class.java).setAction(ACTION_MIDNIGHT)
        val pending = PendingIntent.getBroadcast(
            context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // RTC(깨우지 않음): 휴대폰이 잠들어 있으면 다음에 깨어날 때 실행된다. 배터리를 아끼고 정확한 알람 권한도 필요 없다.
        context.getSystemService(AlarmManager::class.java)
            .set(AlarmManager.RTC, nextMidnight.toEpochMilliseconds() + 1_000, pending)
    }
}

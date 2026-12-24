package com.wandoo.dday.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.isBirthday

/** "제거"를 눌렀을 때 실수로 지우지 않도록 한 번 더 묻는 창. */
@Composable
fun DeleteConfirmDialog(
    event: DDayEvent,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val kind = if (event.isBirthday) "생일" else "일정"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$kind 제거") },
        text = {
            val detail = if (event.repeat.isRepeating) "\n반복 ${kind}이라 모든 회차가 함께 사라집니다." else ""
            Text("'${event.title}' ${kind}을 제거할까요?$detail")
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("제거", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        },
    )
}

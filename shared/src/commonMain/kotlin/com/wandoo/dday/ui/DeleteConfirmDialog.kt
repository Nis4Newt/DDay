package com.wandoo.dday.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.wandoo.dday.domain.DDayEvent

/** "제거"를 눌렀을 때 실수로 지우지 않도록 한 번 더 묻는 창. */
@Composable
fun DeleteConfirmDialog(
    event: DDayEvent,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("일정 제거") },
        text = {
            val detail = if (event.repeat.isRepeating) "\n반복 일정이라 모든 회차가 함께 사라집니다." else ""
            Text("'${event.title}' 일정을 제거할까요?$detail")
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

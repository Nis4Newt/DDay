package com.wandoo.dday.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wandoo.dday.domain.BIRTHDAY_TAG
import com.wandoo.dday.domain.Tag

/** 태그 아이콘으로 고를 수 있는 이모지. 글자라서 위젯에서도 그대로 보인다. */
val TAG_ICONS = listOf(
    "🎂", "❤️", "🎉", "✈️", "💼", "🏠", "💰", "🎓", "🏥", "📚",
    "⭐", "📌", "🙏", "🍽️", "⚽", "🎵", "💊", "🐶", "👶", "🌸",
)

const val TAG_NAME_MAX = 10

/** 만들 수 있는 태그 최대 개수. */
const val TAG_MAX = 10

/** 태그를 더 만들 수 있는지. */
fun canAddTag(currentCount: Int): Boolean = currentCount < TAG_MAX

/**
 * 태그 이름 검사. 문제가 있으면 보여줄 메시지, 괜찮으면 null. [editingId]는 수정 중인 태그(자기 이름은 중복 아님).
 * 내장 생일 태그와 같은 이름도 막는다. 예전에 "생일"로 만든 태그는 이름을 그대로 둔 채 아이콘을 바꿀 수 있다.
 */
fun validateTagName(name: String, existing: List<Tag>, editingId: Long?): String? {
    val trimmed = name.trim()
    return when {
        trimmed.isEmpty() -> "태그 이름을 입력하세요."
        trimmed.length > TAG_NAME_MAX -> "태그 이름은 ${TAG_NAME_MAX}자까지 입력할 수 있습니다."
        existing.any { it.id == editingId && it.name == trimmed } -> null
        (existing + BIRTHDAY_TAG).any { it.name == trimmed } -> "이미 있는 태그 이름입니다."
        else -> null
    }
}

/** 버튼이나 칩에 보여줄 태그 글자: "🎂 생일" (아이콘 없으면 이름만). */
fun Tag.label(): String = if (icon.isEmpty()) name else "$icon $name"

/**
 * 태그 창: 필터 고르기 + 태그 관리. 줄을 누르면 [onFilter]로 그 태그만 보게 하고 창을 닫는다(null = 전체).
 */
@Composable
fun TagListDialog(
    tags: List<Tag>,
    filterTagId: Long?,
    onFilter: (Long?) -> Unit,
    onEdit: (Tag) -> Unit,
    onAdd: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("태그") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                FilterRow("전체 일정", filterTagId == null, onClick = { onFilter(null) })
                // 내장 생일 태그: 거르기만 할 수 있고 수정/삭제는 없다.
                FilterRow(BIRTHDAY_TAG.label(), filterTagId == BIRTHDAY_TAG.id, onClick = { onFilter(BIRTHDAY_TAG.id) })
                if (tags.isEmpty()) {
                    Text(
                        "아직 만든 태그가 없습니다. \"새 태그\"로 만들어 보세요.",
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                tags.forEach { tag ->
                    FilterRow(tag.label(), filterTagId == tag.id, onClick = { onFilter(tag.id) }, onEdit = { onEdit(tag) })
                }
                if (!canAddTag(tags.size)) {
                    Text(
                        "태그는 ${TAG_MAX}개까지 만들 수 있습니다.",
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("닫기") } },
        // 최대 개수에 닿으면 "새 태그" 버튼을 숨긴다.
        dismissButton = if (canAddTag(tags.size)) {
            { TextButton(onClick = onAdd) { Text("새 태그") } }
        } else null,
    )
}

@Composable
private fun FilterRow(text: String, selected: Boolean, onClick: () -> Unit, onEdit: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (onEdit != null) TextButton(onClick = onEdit) { Text("수정") }
    }
}

/**
 * 태그 추가/수정 창. [editing]이 null이면 추가. 저장하면 [onSave], 삭제(확인 후)하면 [onDelete].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagEditDialog(
    editing: Tag?,
    existing: List<Tag>,
    onSave: (Tag) -> Unit,
    onDelete: (Tag) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var icon by remember { mutableStateOf(editing?.icon ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete && editing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("태그 삭제") },
            text = { Text("\"${editing.label()}\" 태그를 삭제할까요?\n이 태그를 쓰던 일정은 지워지지 않고 태그만 빠집니다.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete(editing) }) {
                    Text("삭제", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("취소") } },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "태그 추가" else "태그 수정") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    name, { name = it.take(TAG_NAME_MAX); error = null },
                    label = { Text("이름") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "아이콘 (선택)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(selected = icon.isEmpty(), onClick = { icon = "" }, label = { Text("없음") })
                    TAG_ICONS.forEach { e ->
                        FilterChip(selected = icon == e, onClick = { icon = e }, label = { Text(e) })
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val problem = validateTagName(name, existing, editing?.id)
                if (problem != null) error = problem
                else onSave(Tag(id = editing?.id ?: 0, name = name.trim(), icon = icon))
            }) { Text("저장") }
        },
        dismissButton = {
            Row {
                if (editing != null) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Text("삭제", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("취소") }
            }
        },
    )
}

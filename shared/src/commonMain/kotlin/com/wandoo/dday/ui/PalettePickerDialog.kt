package com.wandoo.dday.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * 화면 색상(팔레트) 선택 창. 줄을 누르면 [onSelect]로 바로 적용되어, 창 뒤의 목록이 미리보기가 된다.
 * 확인/취소 없이 "닫기"만 있다.
 */
@Composable
fun PalettePickerDialog(
    selected: ThemePalette,
    onSelect: (ThemePalette) -> Unit,
    onDismiss: () -> Unit,
) {
    val dark = isSystemInDarkTheme()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("화면 색상") },
        text = {
            Column {
                ThemePalette.entries.forEach { palette ->
                    PaletteRow(palette, dark, palette == selected) { onSelect(palette) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("닫기") }
        },
    )
}

@Composable
private fun PaletteRow(palette: ThemePalette, dark: Boolean, selected: Boolean, onClick: () -> Unit) {
    // 견본: 대표색, 포커스 줄 색, 강조색, 배경색 (지금 모드 기준)
    val swatches = remember(palette, dark) {
        palette.colorScheme(dark).run { listOf(primary, secondaryContainer, tertiary, surfaceContainer) }
    }
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(palette.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            swatches.forEach { Swatch(it) }
        }
    }
}

@Composable
private fun Swatch(color: Color) = Box(
    Modifier
        .size(20.dp)
        .background(color, CircleShape)
        // 배경과 비슷한 견본도 구분되도록 얇은 테두리
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
)

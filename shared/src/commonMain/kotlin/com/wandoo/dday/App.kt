package com.wandoo.dday

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wandoo.dday.data.EventRepository
import com.wandoo.dday.data.SettingsStore
import com.wandoo.dday.domain.DDayCalculator
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.LunarConverter
import com.wandoo.dday.ui.DDayTheme
import com.wandoo.dday.ui.DeleteConfirmDialog
import com.wandoo.dday.ui.EventEditDialog
import com.wandoo.dday.ui.EventListScreen
import com.wandoo.dday.ui.EventListViewModel
import com.wandoo.dday.ui.PalettePickerDialog
import com.wandoo.dday.ui.newFormInput
import com.wandoo.dday.ui.toFormInput

/** 열려 있는 추가/수정/제거 확인/색상 선택 창. null이면 창이 닫힌 상태. */
private sealed interface DialogState {
    data object Add : DialogState
    data class Edit(val event: DDayEvent) : DialogState
    data class Delete(val event: DDayEvent) : DialogState
    data object Palette : DialogState
}

@Composable
fun App(
    repository: EventRepository,
    lunarConverter: LunarConverter,
    settings: SettingsStore,
    appVersion: String = "",
) {
    val palette by settings.palette.collectAsStateWithLifecycle()

    DDayTheme(palette = palette) {
        val viewModel = viewModel { EventListViewModel(repository, DDayCalculator(lunarConverter)) }
        val state by viewModel.state.collectAsStateWithLifecycle()
        var dialog by remember { mutableStateOf<DialogState?>(null) }

        EventListScreen(
            state = state,
            appVersion = appVersion,
            onAddClick = { dialog = DialogState.Add },
            onEditClick = { dialog = DialogState.Edit(it) },
            onDeleteClick = { dialog = DialogState.Delete(it) },
            onPaletteClick = { dialog = DialogState.Palette },
        )

        when (val d = dialog) {
            null -> Unit
            DialogState.Add -> EventEditDialog(
                editing = null,
                initial = newFormInput(state.today),
                today = state.today,
                converter = lunarConverter,
                onSave = { viewModel.add(it); dialog = null },
                onDismiss = { dialog = null },
            )
            is DialogState.Edit -> EventEditDialog(
                editing = d.event,
                initial = d.event.toFormInput(),
                today = state.today,
                converter = lunarConverter,
                onSave = { viewModel.update(it); dialog = null },
                onDismiss = { dialog = null },
            )
            is DialogState.Delete -> DeleteConfirmDialog(
                event = d.event,
                onConfirm = { viewModel.delete(d.event.id); dialog = null },
                onDismiss = { dialog = null },
            )
            DialogState.Palette -> PalettePickerDialog(
                selected = palette,
                onSelect = settings::setPalette, // 누르면 바로 적용(창은 열어 둠)
                onDismiss = { dialog = null },
            )
        }
    }
}

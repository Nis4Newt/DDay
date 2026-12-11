package com.nis4newt.dday

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nis4newt.dday.data.EventRepository
import com.nis4newt.dday.domain.DDayCalculator
import com.nis4newt.dday.domain.DDayEvent
import com.nis4newt.dday.domain.LunarConverter
import com.nis4newt.dday.ui.EventEditDialog
import com.nis4newt.dday.ui.EventListScreen
import com.nis4newt.dday.ui.EventListViewModel
import com.nis4newt.dday.ui.newFormInput
import com.nis4newt.dday.ui.toFormInput

/** 열려 있는 추가/수정 창. null이면 창이 닫힌 상태. */
private sealed interface DialogState {
    data object Add : DialogState
    data class Edit(val event: DDayEvent) : DialogState
}

@Composable
fun App(repository: EventRepository, lunarConverter: LunarConverter, appVersion: String = "") {
    MaterialTheme {
        val viewModel = viewModel { EventListViewModel(repository, DDayCalculator(lunarConverter)) }
        val state by viewModel.state.collectAsStateWithLifecycle()
        var dialog by remember { mutableStateOf<DialogState?>(null) }

        EventListScreen(
            state = state,
            appVersion = appVersion,
            onAddClick = { dialog = DialogState.Add },
            onEditClick = { dialog = DialogState.Edit(it) },
            onDeleteClick = { viewModel.delete(it.id) },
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
        }
    }
}

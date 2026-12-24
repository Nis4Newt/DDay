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
import com.wandoo.dday.data.TagRepository
import com.wandoo.dday.domain.BIRTHDAY_TAG
import com.wandoo.dday.domain.DDayCalculator
import com.wandoo.dday.domain.DDayEvent
import com.wandoo.dday.domain.LunarConverter
import com.wandoo.dday.domain.Tag
import com.wandoo.dday.domain.isBirthday
import com.wandoo.dday.ui.BirthdayEditDialog
import com.wandoo.dday.ui.DDayTheme
import com.wandoo.dday.ui.DeleteConfirmDialog
import com.wandoo.dday.ui.EventEditDialog
import com.wandoo.dday.ui.EventListScreen
import com.wandoo.dday.ui.EventListViewModel
import com.wandoo.dday.ui.PalettePickerDialog
import com.wandoo.dday.ui.TagEditDialog
import com.wandoo.dday.ui.TagListDialog
import com.wandoo.dday.ui.newBirthdayInput
import com.wandoo.dday.ui.newFormInput
import com.wandoo.dday.ui.toBirthdayInput
import com.wandoo.dday.ui.toFormInput

/** 열려 있는 창. null이면 창이 닫힌 상태. */
private sealed interface DialogState {
    data object Add : DialogState
    data object AddBirthday : DialogState
    /** 일정 또는 생일 수정. 생일이면 생일 창을 연다. */
    data class Edit(val event: DDayEvent) : DialogState
    data class Delete(val event: DDayEvent) : DialogState
    data object Palette : DialogState
    /** 태그 창(필터 + 태그 목록) */
    data object Tags : DialogState
    /** 태그 추가([tag] == null) / 수정. 닫으면 태그 창으로 돌아간다. */
    data class TagEdit(val tag: Tag?) : DialogState
}

@Composable
fun App(
    repository: EventRepository,
    tagRepository: TagRepository,
    lunarConverter: LunarConverter,
    settings: SettingsStore,
    appVersion: String = "",
) {
    val palette by settings.palette.collectAsStateWithLifecycle()

    DDayTheme(palette = palette) {
        val viewModel = viewModel { EventListViewModel(repository, tagRepository, DDayCalculator(lunarConverter)) }
        val state by viewModel.state.collectAsStateWithLifecycle()
        var dialog by remember { mutableStateOf<DialogState?>(null) }

        EventListScreen(
            state = state,
            appVersion = appVersion,
            onAddClick = { dialog = DialogState.Add },
            onAddBirthdayClick = { dialog = DialogState.AddBirthday },
            onEditClick = { dialog = DialogState.Edit(it) },
            onDeleteClick = { dialog = DialogState.Delete(it) },
            onPaletteClick = { dialog = DialogState.Palette },
            onTagClick = { dialog = DialogState.Tags },
            onLoadEarlier = viewModel::loadEarlier,
            onLoadLater = viewModel::loadLater,
            onHome = viewModel::goHome,
        )

        when (val d = dialog) {
            null -> Unit
            DialogState.Add -> EventEditDialog(
                editing = null,
                // 태그로 걸러 보는 중이면 새 일정에 그 태그를 미리 골라 둔다. 생일 태그는 생일에만 붙으므로 제외.
                initial = newFormInput(state.today).copy(tagId = state.filterTag?.id?.takeIf { it != BIRTHDAY_TAG.id }),
                today = state.today,
                converter = lunarConverter,
                tags = state.tags,
                onSave = { viewModel.add(it); dialog = null },
                onDismiss = { dialog = null },
            )
            DialogState.AddBirthday -> BirthdayEditDialog(
                editing = null,
                initial = newBirthdayInput(state.today),
                today = state.today,
                converter = lunarConverter,
                onSave = { viewModel.add(it); dialog = null },
                onDismiss = { dialog = null },
            )
            is DialogState.Edit -> if (d.event.isBirthday) {
                BirthdayEditDialog(
                    editing = d.event,
                    initial = d.event.toBirthdayInput(),
                    today = state.today,
                    converter = lunarConverter,
                    onSave = { viewModel.update(it); dialog = null },
                    onDismiss = { dialog = null },
                )
            } else {
                EventEditDialog(
                    editing = d.event,
                    initial = d.event.toFormInput(),
                    today = state.today,
                    converter = lunarConverter,
                    tags = state.tags,
                    onSave = { viewModel.update(it); dialog = null },
                    onDismiss = { dialog = null },
                )
            }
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
            DialogState.Tags -> TagListDialog(
                tags = state.tags,
                filterTagId = state.filterTag?.id,
                onFilter = { viewModel.setFilter(it); dialog = null },
                onEdit = { dialog = DialogState.TagEdit(it) },
                onAdd = { dialog = DialogState.TagEdit(null) },
                onDismiss = { dialog = null },
            )
            is DialogState.TagEdit -> TagEditDialog(
                editing = d.tag,
                existing = state.tags,
                onSave = {
                    if (d.tag == null) viewModel.addTag(it) else viewModel.updateTag(it)
                    dialog = DialogState.Tags
                },
                onDelete = { viewModel.deleteTag(it.id); dialog = DialogState.Tags },
                onDismiss = { dialog = DialogState.Tags },
            )
        }
    }
}

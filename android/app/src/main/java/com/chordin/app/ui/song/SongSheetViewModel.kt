package com.chordin.app.ui.song

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chordin.app.data.remote.ApiResult
import com.chordin.app.data.remote.AppError
import com.chordin.app.data.repo.SongRepository
import com.chordin.app.data.repo.UserRepository
import com.chordin.app.domain.ChordNameRule
import com.chordin.app.domain.ResolvedChord
import com.chordin.app.domain.SongSheet
import com.chordin.app.ui.common.ErrorMessages
import com.chordin.app.ui.nav.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SheetState {
    data object Loading : SheetState

    /**
     * [isPremium] menentukan apakah ketukan chord membuka ngulik atau Subscribe. [confirmResetAll] menampilkan
     * dialog "Kembalikan semua chord asli"; [resettingAll] dan [resetAllError] adalah status dialog itu.
     */
    data class Content(
        val sheet: SongSheet,
        val isPremium: Boolean,
        val editor: ChordEditor? = null,
        val confirmResetAll: Boolean = false,
        val resettingAll: Boolean = false,
        val resetAllError: String? = null,
    ) : SheetState {
        val hasOverrides: Boolean = sheet.lines.orEmpty().any { line -> line.chords.any { it.chord.isOverridden } }
    }

    data object NoLyrics : SheetState

    data class Error(val error: AppError) : SheetState
}

/** Editor ngulik untuk satu chord asli; [draft] adalah isian nama chord pengganti. */
data class ChordEditor(
    val chord: ResolvedChord,
    val draft: String,
    val canSave: Boolean,
    val saving: Boolean,
    val error: String?,
)

sealed interface SheetEvent {
    data object OpenSubscribe : SheetEvent

    data class OpenLearn(val songId: Long) : SheetEvent
}

/** Lembar lirik lagu (PRD F8). Status premium tetap ditegakkan server; 403 membuka Subscribe. */
@HiltViewModel
class SongSheetViewModel @Inject constructor(
    private val songRepository: SongRepository,
    private val userRepository: UserRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val songId: Long = checkNotNull(savedStateHandle[Routes.ARG_ID])

    private val _state = MutableStateFlow<SheetState>(SheetState.Loading)
    val state: StateFlow<SheetState> = _state.asStateFlow()

    private val _events = Channel<SheetEvent>(Channel.BUFFERED)
    val events: Flow<SheetEvent> = _events.receiveAsFlow()

    init {
        load()
    }

    fun retry() {
        if (_state.value != SheetState.Loading) load()
    }

    /** User Free diarahkan ke Subscribe karena ngulik hanya untuk Premium; user Premium membuka editor. */
    fun onChordTap(originalSlug: String) {
        val content = _state.value as? SheetState.Content ?: return
        if (!content.isPremium) {
            _events.trySend(SheetEvent.OpenSubscribe)
            return
        }
        val chord = content.sheet.lines.orEmpty().asSequence()
            .flatMap { it.chords }.map { it.chord }
            .firstOrNull { it.originalSlug == originalSlug } ?: return
        _state.value = content.copy(editor = ChordEditor(chord, chord.name, canSave = false, saving = false, error = null))
    }

    fun onDraftChange(text: String) {
        updateEditor { it.copy(draft = text, canSave = canSave(it.chord, text), error = null) }
    }

    /** Simpan pengganti; nama sama dengan chord asli berarti reset (aturan server). */
    fun save() {
        val editor = (_state.value as? SheetState.Content)?.editor ?: return
        if (!editor.canSave || editor.saving) return
        runEditorChange(editor) { songRepository.saveOverride(songId, editor.chord.originalSlug, editor.draft.trim()) }
    }

    fun resetChord() {
        val editor = (_state.value as? SheetState.Content)?.editor ?: return
        if (editor.saving || !editor.chord.isOverridden) return
        runEditorChange(editor) { songRepository.resetOverride(songId, editor.chord.originalSlug) }
    }

    fun dismissEditor() {
        _state.update { if (it is SheetState.Content) it.copy(editor = null) else it }
    }

    fun requestResetAll() {
        _state.update { if (it is SheetState.Content && it.isPremium) it.copy(confirmResetAll = true, resetAllError = null) else it }
    }

    fun dismissResetAll() {
        _state.update { if (it is SheetState.Content && !it.resettingAll) it.copy(confirmResetAll = false, resetAllError = null) else it }
    }

    fun confirmResetAll() {
        val content = _state.value as? SheetState.Content ?: return
        if (!content.confirmResetAll || content.resettingAll) return
        _state.value = content.copy(resettingAll = true, resetAllError = null)
        viewModelScope.launch {
            when (val result = songRepository.resetAllOverrides(songId)) {
                is ApiResult.Success -> replaceSheet(result.value)
                is ApiResult.Failure -> onChangeFailed(result.error) { current, message ->
                    current.copy(resettingAll = false, resetAllError = message)
                }
            }
        }
    }

    fun onPractice() {
        _events.trySend(SheetEvent.OpenLearn(songId))
    }

    private fun canSave(chord: ResolvedChord, draft: String): Boolean {
        val name = draft.trim()
        return ChordNameRule.isValid(name) && name != chord.name
    }

    private fun updateEditor(transform: (ChordEditor) -> ChordEditor) {
        _state.update { state ->
            val editor = (state as? SheetState.Content)?.editor
            if (editor == null) state else state.copy(editor = transform(editor))
        }
    }

    private fun runEditorChange(editor: ChordEditor, change: suspend () -> ApiResult<SongSheet>) {
        updateEditor { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            when (val result = change()) {
                is ApiResult.Success -> replaceSheet(result.value)
                is ApiResult.Failure -> onChangeFailed(result.error) { current, message ->
                    current.copy(editor = current.editor?.copy(saving = false, error = message))
                }
            }
        }
    }

    /** Lembar baru dari server menutup editor dan dialog; lagu yang kehilangan lirik jadi NoLyrics. */
    private fun replaceSheet(sheet: SongSheet) {
        val content = _state.value as? SheetState.Content
        _state.value = when {
            sheet.lines == null -> SheetState.NoLyrics
            content != null -> content.copy(sheet = sheet, editor = null, confirmResetAll = false, resettingAll = false, resetAllError = null)
            else -> contentOf(sheet)
        }
    }

    /**
     * 403: langganan berakhir, jadi editor ditutup, status diturunkan ke Free, dan Subscribe dibuka. Error lain
     * ditampilkan di editor atau dialog lewat [show]; 422 memakai pesan server untuk field `replacement`.
     */
    private fun onChangeFailed(error: AppError, show: (SheetState.Content, String) -> SheetState.Content) {
        val content = _state.value as? SheetState.Content ?: return
        if (error == AppError.PremiumRequired) {
            userRepository.onPremiumRequired()
            _state.value = content.copy(isPremium = false, editor = null, confirmResetAll = false, resettingAll = false, resetAllError = null)
            _events.trySend(SheetEvent.OpenSubscribe)
            return
        }
        val message = (error as? AppError.Validation)?.fields?.get(REPLACEMENT_FIELD)?.firstOrNull()
            ?: ErrorMessages.forError(error, debug = false, baseUrl = "")
        _state.value = show(content, message)
    }

    private fun load() {
        _state.value = SheetState.Loading
        viewModelScope.launch {
            _state.value = when (val result = songRepository.sheet(songId)) {
                is ApiResult.Success -> contentOf(result.value)
                is ApiResult.Failure -> failed(result.error)
            }
        }
    }

    private fun contentOf(sheet: SongSheet): SheetState =
        if (sheet.lines == null) SheetState.NoLyrics
        else SheetState.Content(sheet, isPremium = userRepository.current.value?.isPremium == true)

    private fun failed(error: AppError): SheetState {
        if (error == AppError.PremiumRequired) {
            userRepository.onPremiumRequired()
            _events.trySend(SheetEvent.OpenSubscribe)
        }
        return SheetState.Error(error)
    }

    private companion object {
        const val REPLACEMENT_FIELD = "replacement"
    }
}

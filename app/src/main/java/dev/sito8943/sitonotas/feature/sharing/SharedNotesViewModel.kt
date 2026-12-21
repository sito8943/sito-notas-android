package dev.sito8943.sitonotas.feature.sharing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.sito8943.kit.auth.SessionState
import dev.sito8943.sitonotas.core.util.runCatchingNonCancel
import dev.sito8943.sitonotas.feature.sharing.data.SharedNoteDto
import dev.sito8943.sitonotas.feature.sharing.data.SharingEndpoints
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SharedNotesUiState(
    val loading: Boolean = true,
    /** Last edited first, as the server sends them. */
    val notes: List<SharedNoteDto> = emptyList(),
    val error: SharingError? = null,
    val errorId: String? = null,
    /** Guest mode: nobody can share with a user the server does not know. */
    val needsAccount: Boolean = false,
)

/**
 * "Compartidas conmigo" (web `Shared` page). Online only: the list is not
 * kept in Room, so offline it shows an explicit error with a retry.
 * Opening it marks every share as seen (clears the tab badge), like
 * `useMarkSharedSeen`.
 */
class SharedNotesViewModel(
    private val session: StateFlow<SessionState>,
    private val api: SharingEndpoints,
    private val unseen: UnseenShares,
) : ViewModel() {

    private val _state = MutableStateFlow(SharedNotesUiState())
    val state: StateFlow<SharedNotesUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private val streak = FailureStreak()

    init {
        // Follow the session, not a one-shot read: at cold start it is still
        // `Loading` (disk not read), and a sign-in from this screen must load
        // the list too. Only the kind matters; token refreshes don't reload.
        viewModelScope.launch {
            session.map { it::class }.distinctUntilChanged().collect { refresh() }
        }
    }

    fun refresh() {
        when (session.value) {
            SessionState.Loading -> {
                _state.update { it.copy(loading = true, needsAccount = false) }
                return
            }
            SessionState.Guest -> {
                loadJob?.cancel()
                _state.value = SharedNotesUiState(loading = false, needsAccount = true)
                return
            }
            is SessionState.Authenticated -> Unit
        }
        if (loadJob?.isActive == true) return
        _state.update { it.copy(loading = true, error = null, errorId = null, needsAccount = false) }
        loadJob = viewModelScope.launch {
            runCatchingNonCancel { api.listSharedWithMe() }
                .onSuccess { notes ->
                    streak.succeeded()
                    _state.update { it.copy(loading = false, notes = notes) }
                }
                .onFailure { error ->
                    _state.update { it.copy(loading = false, error = SharingError.of(error), errorId = streak.failed(error)) }
                }
            unseen.markSeen()
        }
    }
}

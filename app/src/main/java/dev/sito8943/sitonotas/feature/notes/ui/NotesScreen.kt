package dev.sito8943.sitonotas.feature.notes.ui

import dev.sito8943.kit.ui.states.rememberDelayedVisibility
import dev.sito8943.sitonotas.ui.patterns.NoteCardsSkeleton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sito8943.sitonotas.R
import dev.sito8943.sitonotas.feature.notes.NoteFilters
import dev.sito8943.sitonotas.feature.notes.NotesViewModel
import dev.sito8943.sitonotas.feature.sync.SyncMarker
import dev.sito8943.sitonotas.ui.elements.DashedChip
import dev.sito8943.sitonotas.ui.elements.FaIcon
import dev.sito8943.sitonotas.ui.elements.FilterTab
import dev.sito8943.sitonotas.ui.elements.IconButtonSize
import dev.sito8943.sitonotas.ui.elements.NotesIconButton
import dev.sito8943.sitonotas.ui.elements.NotesSearchField
import dev.sito8943.sitonotas.ui.elements.NotesText
import dev.sito8943.sitonotas.ui.foundations.Radius
import dev.sito8943.sitonotas.ui.foundations.spacing
import dev.sito8943.sitonotas.ui.patterns.NotesFab
import dev.sito8943.sitonotas.ui.templates.EmptyState
import dev.sito8943.sitonotas.ui.templates.Page
import dev.sito8943.sitonotas.ui.theme.NotesTheme

/**
 * Lista de notas, como `Home` en la web: buscador, pestañas de filtro
 * ("Todas", "Favoritas" y una por categoria) con el acceso a gestionarlas, y
 * las tarjetas. La nota nueva sale del FAB, como en Android.
 */
@Composable
fun NotesScreen(
    viewModel: NotesViewModel,
    onOpenNote: (Long) -> Unit,
    onNewNote: () -> Unit,
    onManageCategories: () -> Unit,
    onOpenSyncSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val syncMarker by viewModel.syncMarker.collectAsStateWithLifecycle()
    val filters = state.filters
    val colors = NotesTheme.colors
    val showSkeleton = rememberDelayedVisibility(state.loading)

    Box(modifier = Modifier.fillMaxSize()) {
        Page(
            title = stringResource(R.string.notes_title),
            actions = { syncMarker?.let { SyncMarkerButton(it, onOpenSyncSettings) } },
        ) {
            NotesSearchField(
                value = filters.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = stringResource(R.string.notes_search),
                clearLabel = stringResource(R.string.notes_search_clear),
                modifier = Modifier.padding(horizontal = spacing(4)),
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(end = spacing(4)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing(2)),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .padding(start = spacing(4)),
                    horizontalArrangement = Arrangement.spacedBy(spacing(2)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Pestañas excluyentes, como en la web: se pasa de una a
                    // otra apagando el filtro anterior con la API del ViewModel.
                    // Contadores sobre todas las notas activas, como `CategoryTabs`
                    // en la web; una pestaña sin notas queda deshabilitada.
                    FilterTab(
                        label = stringResource(R.string.notes_filter_all),
                        selected = !filters.favoritesOnly && filters.categoryId == null,
                        onClick = { viewModel.selectTab(filters, favorites = false, categoryId = null) },
                        count = state.counts.all,
                    )
                    FilterTab(
                        label = stringResource(R.string.notes_filter_favorites),
                        selected = filters.favoritesOnly,
                        onClick = { viewModel.selectTab(filters, favorites = true, categoryId = null) },
                        enabled = state.counts.favorites > 0,
                        count = state.counts.favorites,
                    )
                    state.categories.forEach { category ->
                        val count = state.counts.of(category.id)
                        FilterTab(
                            label = category.name,
                            selected = !filters.favoritesOnly && filters.categoryId == category.id,
                            onClick = { viewModel.selectTab(filters, favorites = false, categoryId = category.id) },
                            enabled = count > 0,
                            count = count,
                        )
                    }
                }
                DashedChip(
                    icon = R.drawable.fa_pen,
                    onClick = onManageCategories,
                    contentDescription = stringResource(R.string.notes_manage_categories),
                    modifier = Modifier.size(36.dp),
                )
            }

            when {
                showSkeleton -> NoteCardsSkeleton()
                state.loading -> Unit
                state.notes.isEmpty() && state.totalNotes == 0 -> EmptyState(
                    title = stringResource(R.string.notes_empty),
                    body = stringResource(R.string.notes_empty_body),
                    icon = R.drawable.fa_note_sticky_regular,
                    actionLabel = stringResource(R.string.notes_new),
                    onAction = onNewNote,
                )
                state.notes.isEmpty() -> EmptyState(
                    title = stringResource(R.string.notes_empty_filtered),
                    body = filters.query.trim().takeIf { it.isNotEmpty() }
                        ?.let { stringResource(R.string.notes_empty_filtered_query, it) },
                    icon = R.drawable.fa_magnifying_glass,
                    actionLabel = if (filters.query.isNotBlank()) stringResource(R.string.notes_search_clear) else null,
                    onAction = { viewModel.onQueryChange("") },
                )
                else -> NotesGrid(
                    notes = state.notes,
                    onOpenNote = onOpenNote,
                    onReordered = viewModel::onReordered,
                    actions = { note ->
                        NotesIconButton(
                            icon = if (note.favorite) R.drawable.fa_heart else R.drawable.fa_heart_regular,
                            contentDescription = stringResource(
                                if (note.favorite) R.string.note_unfavorite else R.string.note_favorite,
                            ),
                            onClick = { viewModel.toggleFavorite(note) },
                            tint = colors.accent,
                            size = IconButtonSize.SM,
                        )
                        NotesIconButton(
                            icon = R.drawable.fa_trash,
                            contentDescription = stringResource(R.string.note_trash),
                            onClick = { viewModel.trash(note) },
                            tint = colors.negative,
                            size = IconButtonSize.SM,
                        )
                    },
                )
            }
        }

        NotesFab(
            onClick = onNewNote,
            contentDescription = stringResource(R.string.notes_new),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(spacing(4)),
        )
    }
}

/**
 * Cambia de pestaña con las operaciones que ya expone el ViewModel (alternar
 * favoritas, alternar categoria): apaga el filtro activo y enciende el nuevo.
 */
private fun NotesViewModel.selectTab(current: NoteFilters, favorites: Boolean, categoryId: Long?) {
    if (current.favoritesOnly != favorites) onFavoritesOnlyToggle()
    if (current.categoryId != categoryId) onCategorySelected(categoryId ?: current.categoryId)
}

/**
 * Marcador persistente de la barra de Notas mientras la sincronizacion falla:
 * icono + cuantos cambios (si se sabe), nunca solo color. Abre Ajustes.
 */
@Composable
private fun SyncMarkerButton(marker: SyncMarker, onClick: () -> Unit) {
    val colors = NotesTheme.colors
    val description = when (marker) {
        is SyncMarker.Partial -> pluralStringResource(R.plurals.sync_marker_partial, marker.failed, marker.failed)
        SyncMarker.Failed -> stringResource(R.string.sync_marker_failed)
    }
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(Radius.mdShape)
            .clickable(onClickLabel = stringResource(R.string.sync_marker_open), onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .padding(horizontal = spacing(2)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing(1)),
    ) {
        FaIcon(R.drawable.fa_circle_exclamation, contentDescription = null, tint = colors.negative, size = 18.dp)
        if (marker is SyncMarker.Partial) {
            NotesText(marker.failed.toString(), style = NotesTheme.typography.small, color = colors.negative)
        }
    }
}

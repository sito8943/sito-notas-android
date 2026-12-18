package dev.sito8943.sitonotas.ui.patterns

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.sito8943.kit.ui.states.Skeleton
import dev.sito8943.kit.ui.states.SkeletonCard
import dev.sito8943.kit.ui.states.SkeletonRow
import dev.sito8943.sitonotas.ui.foundations.spacing
import dev.sito8943.sitonotas.ui.theme.NotesKitTheme

/**
 * Esqueletos de la primera carga, del tamaño del contenido real (kit). Se
 * pintan solo cuando `rememberDelayedVisibility(loading)` dice que ya toca
 * (500 ms, al menos 200 ms): una lectura rapida de Room no muestra nada.
 */

/** Tarjetas de nota (Notas, Compartidas). */
@Composable
fun NoteCardsSkeleton(modifier: Modifier = Modifier, count: Int = 4) {
    NotesKitTheme {
        Column(
            modifier = modifier.fillMaxWidth().padding(horizontal = spacing(4)),
            verticalArrangement = Arrangement.spacedBy(spacing(4)),
        ) {
            repeat(count) { SkeletonCard(height = 120.dp) }
        }
    }
}

/** Filas de lista (Categorias, Papelera). */
@Composable
fun RowsSkeleton(modifier: Modifier = Modifier, count: Int = 5) {
    NotesKitTheme {
        Column(
            modifier = modifier.fillMaxWidth().padding(horizontal = spacing(4)),
            verticalArrangement = Arrangement.spacedBy(spacing(3)),
        ) {
            repeat(count) { SkeletonCard(height = 72.dp) }
        }
    }
}

/** Una nota abierta: titulo, fecha y parrafos (nota publica o compartida). */
@Composable
fun NoteBodySkeleton(modifier: Modifier = Modifier) {
    NotesKitTheme {
        Column(
            modifier = modifier.fillMaxWidth().padding(horizontal = spacing(4)).padding(top = spacing(6)),
            verticalArrangement = Arrangement.spacedBy(spacing(3)),
        ) {
            Skeleton(Modifier.fillMaxWidth(0.7f).height(28.dp))
            Skeleton(Modifier.fillMaxWidth(0.3f).height(14.dp))
            SkeletonRow(lines = 4, modifier = Modifier.padding(top = spacing(3)))
            SkeletonRow(lines = 3)
        }
    }
}

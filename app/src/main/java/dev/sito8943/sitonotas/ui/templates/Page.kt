package dev.sito8943.sitonotas.ui.templates

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.sito8943.kit.ui.states.EmptyState as KitEmptyState
import dev.sito8943.sitonotas.ui.elements.FaIcon
import dev.sito8943.sitonotas.ui.elements.NotesText
import dev.sito8943.sitonotas.ui.foundations.spacing
import dev.sito8943.sitonotas.ui.theme.NotesKitTheme
import dev.sito8943.sitonotas.ui.theme.NotesTheme

/**
 * Andamiaje de las pestañas: fondo de pagina, titulo en Poppins (como el
 * `h1` de las paginas de la web: `trash-title`, `tags-title`) con su
 * descripcion opcional debajo, y el contenido.
 *
 * No aplica safeDrawingPadding: de eso se encarga el Scaffold que la contiene,
 * que ya conoce la barra de pestañas.
 */
@Composable
fun Page(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    actions: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NotesTheme.colors.background),
        verticalArrangement = Arrangement.spacedBy(spacing(4)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = spacing(4)).padding(top = spacing(3)),
            verticalArrangement = Arrangement.spacedBy(spacing(1)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NotesText(
                    text = title,
                    style = NotesTheme.typography.display,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                // Al borde final del titulo: son acciones de la pantalla.
                actions()
            }
            if (description != null) {
                NotesText(
                    text = description,
                    style = NotesTheme.typography.small,
                    color = NotesTheme.colors.textMuted,
                )
            }
        }
        content()
    }
}

/**
 * Estado vacio del kit con los iconos de la app: titulo, cuerpo opcional y,
 * si hay, el boton que arregla el vacio (primer uso) o limpia la busqueda.
 */
@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    body: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    NotesKitTheme {
        KitEmptyState(
            title = title,
            modifier = modifier.padding(vertical = spacing(8)),
            icon = icon?.let { { FaIcon(it, contentDescription = null, size = 48.dp) } },
            body = body,
            actionLabel = actionLabel,
            onAction = onAction,
        )
    }
}

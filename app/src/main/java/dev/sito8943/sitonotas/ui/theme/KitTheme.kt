package dev.sito8943.sitonotas.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import dev.sito8943.sitonotas.ui.foundations.Radius

/**
 * Para las pantallas de SitoKit (login, ajustes). Los componentes del kit leen
 * solo `MaterialTheme`, y `NotesTheme` no le da tipografia ni formas: sin esto
 * saldrian en Roboto normal de Material en vez de con los estilos de la web.
 *
 * Solo envuelve esas pantallas; el resto de la app sigue igual.
 *
 * @param textPrimary `primary` pasa a ser `accent` (la marca como texto). Para
 *   pantallas sin botones rellenos de Material (ajustes): en oscuro `primary`
 *   es un relleno demasiado oscuro para radios, botones de texto y foco.
 */
@Composable
fun NotesKitTheme(textPrimary: Boolean = false, content: @Composable () -> Unit) {
    val colors = NotesTheme.colors
    val type = NotesTheme.typography
    val scheme = MaterialTheme.colorScheme
    MaterialTheme(
        colorScheme = if (textPrimary) scheme.copy(primary = colors.accent) else scheme,
        shapes = Shapes(
            extraSmall = Radius.smShape, // 4: iconos pequenos, tooltips
            small = Radius.mdShape, // 8: botones, chips, campos, segmentados
            medium = Radius.lgShape, // 12: tarjetas, menus, avisos
            large = Radius.xlShape, // 16: grupos del kit, tarjeta de login, dialogos del kit
            extraLarge = Radius.xlShape, // 16: dialogos y hojas
        ),
        typography = MaterialTheme.typography.copy(
            headlineLarge = type.display,
            // Titulo de dialogo y de seccion.
            headlineSmall = type.title,
            titleLarge = type.title,
            bodyLarge = type.body,
            bodyMedium = type.body,
            bodySmall = type.caption,
            labelLarge = type.button,
        ),
        content = content,
    )
}

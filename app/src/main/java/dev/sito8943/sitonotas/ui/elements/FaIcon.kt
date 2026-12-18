package dev.sito8943.sitonotas.ui.elements

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sito8943.sitonotas.ui.theme.NotesTheme

/** Delega en el `FaIcon` del kit; solo cambia el tinte por defecto (`textMuted`). */
@Composable
fun FaIcon(
    @DrawableRes icon: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = NotesTheme.colors.textMuted,
    size: Dp = 20.dp,
) = dev.sito8943.kit.ui.elements.FaIcon(icon, contentDescription, modifier, tint, size)

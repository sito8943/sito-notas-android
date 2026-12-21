package dev.sito8943.sitonotas

import android.graphics.Color as AndroidColor
import android.content.Intent
import android.os.Bundle
import dev.sito8943.sitonotas.feature.sharing.ShareLinks
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sito8943.kit.ui.locale.AppLanguage
import dev.sito8943.kit.ui.locale.AppLocaleProvider
import dev.sito8943.kit.ui.sync.AccountSwitchDialog
import dev.sito8943.sitonotas.R
import dev.sito8943.sitonotas.ui.elements.ButtonColor
import dev.sito8943.sitonotas.ui.elements.ButtonVariant
import dev.sito8943.sitonotas.ui.elements.NotesButton
import dev.sito8943.sitonotas.ui.elements.NotesText
import dev.sito8943.sitonotas.ui.patterns.NotesDialog
import dev.sito8943.sitonotas.navigation.NotesNavHost
import dev.sito8943.sitonotas.ui.theme.NotesTheme
import dev.sito8943.kit.ui.theme.ResolvedTheme
import dev.sito8943.kit.ui.theme.ThemePreference

/** Unica Activity: raiz de composicion, tema, idioma y navegacion. */
class MainActivity : ComponentActivity() {

    private val container get() = (application as SitoNotasApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val languageTag by container.preferences.languageTag
                .collectAsStateWithLifecycle(initialValue = null)
            val themeName by container.preferences.themeName
                .collectAsStateWithLifecycle(initialValue = null)

            AppLocaleProvider(language = AppLanguage.fromTag(languageTag)) {
                NotesTheme(preference = ThemePreference.fromName(themeName)) {
                    SyncSystemBarIcons(NotesTheme.resolved)
                    val publicToken by openedPublicToken.collectAsStateWithLifecycle()
                    NotesNavHost(
                        container = container,
                        publicNoteToken = publicToken,
                        onPublicNoteOpened = { openedPublicToken.value = null },
                    )
                    AccountSwitchDialog(container.syncCoordinator) { pending, onUpload, onDiscard ->
                        NotesAccountSwitchDialog(pending, onUpload, onDiscard)
                    }
                }
            }
        }
        if (savedInstanceState == null) readPublicLink(intent)
    }

    /** Token de un enlace publico abierto con la app, hasta que la navegacion lo consume. */
    private val openedPublicToken = MutableStateFlow<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readPublicLink(intent)
    }

    private fun readPublicLink(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val url = intent.dataString ?: return
        ShareLinks.tokenOf(url, BuildConfig.SHARE_BASE_URL)?.let { openedPublicToken.value = it }
    }

    /** Volver a primer plano es un disparador de sincronizacion. */
    override fun onStart() {
        super.onStart()
        container.syncCoordinator.requestSync()
        container.realtimeClient.setForeground(true)
    }

    /** En segundo plano no hay socket: se reconecta al volver. */
    override fun onStop() {
        container.realtimeClient.setForeground(false)
        super.onStop()
    }

    /** Iconos de las barras del sistema segun el tema de la app, no el del telefono. */
    @Composable
    private fun SyncSystemBarIcons(resolved: ResolvedTheme) {
        LaunchedEffect(resolved) {
            val style = SystemBarStyle.auto(
                lightScrim = AndroidColor.TRANSPARENT,
                darkScrim = AndroidColor.TRANSPARENT,
            ) { resolved == ResolvedTheme.DARK }
            enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        }
    }
}

/**
 * Entro otra cuenta con cambios sin subir de la anterior: subirlos a esta o
 * descartarlos. No se cierra tocando fuera: descartar tiene que ser a proposito.
 * Es el dialogo de SitoKit (textos `kit_account_switch_*`) dibujado con
 * `NotesDialog` y `NotesButton`, como los demas dialogos de la app.
 */
@Composable
private fun NotesAccountSwitchDialog(pending: Int, onUpload: () -> Unit, onDiscard: () -> Unit) {
    NotesDialog(
        onDismissRequest = {},
        title = {
            NotesText(text = stringResource(R.string.kit_account_switch_title), style = NotesTheme.typography.title)
        },
        text = {
            NotesText(
                text = pluralStringResource(R.plurals.kit_account_switch_message, pending, pending),
                style = NotesTheme.typography.body,
                color = NotesTheme.colors.textMuted,
            )
        },
        dismissButton = {
            NotesButton(
                text = stringResource(R.string.kit_account_switch_discard),
                onClick = onDiscard,
                variant = ButtonVariant.OUTLINED,
                color = ButtonColor.DANGER,
            )
        },
        confirmButton = {
            NotesButton(text = stringResource(R.string.kit_account_switch_upload), onClick = onUpload)
        },
    )
}

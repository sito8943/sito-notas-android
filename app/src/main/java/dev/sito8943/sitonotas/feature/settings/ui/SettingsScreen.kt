package dev.sito8943.sitonotas.feature.settings.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sito8943.kit.ui.settings.AccountSection
import dev.sito8943.kit.ui.settings.ProvideSettingsStyle
import dev.sito8943.kit.ui.settings.SecuritySection
import dev.sito8943.kit.ui.settings.SettingsChoiceRow
import dev.sito8943.kit.ui.settings.SettingsContent
import dev.sito8943.kit.ui.settings.SettingsDefaults
import dev.sito8943.kit.ui.settings.SettingsDivider
import dev.sito8943.kit.ui.settings.SettingsNote
import dev.sito8943.kit.ui.settings.SettingsSection
import dev.sito8943.kit.ui.settings.SettingsSegmentedRow
import dev.sito8943.kit.ui.settings.SyncSection
import dev.sito8943.sitonotas.BuildConfig
import dev.sito8943.sitonotas.R
import dev.sito8943.sitonotas.core.settings.AppLanguage
import dev.sito8943.sitonotas.feature.settings.BackupStatus
import dev.sito8943.sitonotas.feature.settings.SettingsViewModel
import dev.sito8943.sitonotas.ui.elements.ButtonColor
import dev.sito8943.sitonotas.ui.elements.ButtonVariant
import dev.sito8943.sitonotas.ui.elements.FaIcon
import dev.sito8943.sitonotas.ui.elements.NotesButton
import dev.sito8943.sitonotas.ui.elements.NotesText
import dev.sito8943.sitonotas.ui.foundations.BorderWidth
import dev.sito8943.sitonotas.ui.foundations.Radius
import dev.sito8943.sitonotas.ui.foundations.spacing
import dev.sito8943.sitonotas.ui.templates.Page
import dev.sito8943.sitonotas.ui.theme.NotesKitTheme
import dev.sito8943.sitonotas.ui.theme.NotesTheme
import dev.sito8943.sitonotas.ui.theme.ThemePreference

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, onSignIn: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val password by viewModel.password.state.collectAsStateWithLifecycle()
    val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()
    val analyticsAllowed by viewModel.analyticsAllowed.collectAsStateWithLifecycle()
    val colors = NotesTheme.colors

    // Selector del sistema (SAF): sin permisos de almacenamiento.
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE),
    ) { uri -> uri?.let(viewModel::export) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(viewModel::import) }

    Page(title = stringResource(R.string.settings_title)) {
        // Celdas de SitoKit con el aspecto de Notas: tarjetas `rounded-2xl` con
        // borde, titulos de seccion en Poppins y la marca como texto (`accent`).
        NotesKitTheme(textPrimary = true) {
            ProvideSettingsStyle(notesSettingsStyle()) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = spacing(4))
                        .padding(bottom = spacing(6)),
                    verticalArrangement = Arrangement.spacedBy(spacing(6)),
                ) {
                    AccountSection(
                        email = state.accountEmail,
                        pending = state.pending,
                        onSignIn = onSignIn,
                        onSignOut = viewModel::signOut,
                        signOutIcon = { RowIcon(R.drawable.fa_arrow_right_from_bracket) },
                    )

                    if (state.accountEmail != null) {
                        SecuritySection(
                            form = password,
                            onCurrentChange = viewModel.password::onCurrentChange,
                            onNewChange = viewModel.password::onNewChange,
                            onRepeatChange = viewModel.password::onRepeatChange,
                            onSubmit = viewModel.password::submit,
                        )

                        SyncSection(
                            status = state.syncStatus,
                            lastSyncAt = state.lastSyncAt,
                            pending = state.pending,
                            onSyncNow = viewModel::syncNow,
                            onRetry = viewModel::syncNow,
                            syncIcon = { RowIcon(R.drawable.fa_rotate) },
                        )
                    }

                    SettingsSection(stringResource(R.string.settings_backup)) {
                        SettingsContent {
                            NotesText(
                                stringResource(R.string.settings_backup_helper),
                                style = NotesTheme.typography.caption,
                                color = colors.textMuted,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(spacing(2))) {
                                NotesButton(
                                    text = stringResource(R.string.settings_export),
                                    onClick = { exportLauncher.launch(backupFileName()) },
                                    loading = (backupStatus as? BackupStatus.Working)?.importing == false,
                                    enabled = backupStatus !is BackupStatus.Working,
                                )
                                NotesButton(
                                    text = stringResource(R.string.settings_import),
                                    onClick = {
                                        importLauncher.launch(arrayOf(BACKUP_MIME_TYPE, "text/plain", "application/octet-stream"))
                                    },
                                    variant = ButtonVariant.OUTLINED,
                                    color = ButtonColor.PRIMARY,
                                    enabled = backupStatus !is BackupStatus.Working,
                                )
                            }
                            backupStatusText(backupStatus)?.let { (text, failed) ->
                                NotesText(
                                    text,
                                    style = NotesTheme.typography.caption,
                                    color = if (failed) colors.negative else colors.positive,
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                )
                            }
                        }
                    }

                    // Same rule in every Sito app: 2–3 short options are segmented, longer lists use radios.
                    SettingsSection(stringResource(R.string.settings_preferences)) {
                        SettingsSegmentedRow(
                            title = stringResource(R.string.settings_theme),
                            options = ThemePreference.entries,
                            selected = state.theme,
                            label = {
                                stringResource(
                                    when (it) {
                                        ThemePreference.LIGHT -> R.string.settings_theme_light
                                        ThemePreference.DARK -> R.string.settings_theme_dark
                                        ThemePreference.SYSTEM -> R.string.settings_system_short
                                    },
                                )
                            },
                            onSelect = viewModel::setTheme,
                        )
                        SettingsDivider()
                        SettingsSegmentedRow(
                            title = stringResource(R.string.settings_language),
                            options = listOf(null, AppLanguage.SPANISH, AppLanguage.ENGLISH),
                            selected = state.language,
                            label = {
                                stringResource(
                                    when (it) {
                                        null -> R.string.settings_system_short
                                        AppLanguage.SPANISH -> R.string.settings_language_es
                                        AppLanguage.ENGLISH -> R.string.settings_language_en
                                    },
                                )
                            },
                            onSelect = viewModel::setLanguage,
                        )
                    }

                    // `PrivacySettings` de la web: indecisa se muestra como "No permitidas".
                    SettingsSection(stringResource(R.string.settings_privacy)) {
                        SettingsNote(stringResource(R.string.settings_privacy_label), color = colors.textStrong)
                        SettingsDivider()
                        SettingsChoiceRow(
                            title = stringResource(R.string.settings_privacy_allowed),
                            selected = analyticsAllowed,
                            onClick = { viewModel.setAnalytics(true) },
                        )
                        SettingsDivider()
                        SettingsChoiceRow(
                            title = stringResource(R.string.settings_privacy_denied),
                            selected = !analyticsAllowed,
                            onClick = { viewModel.setAnalytics(false) },
                        )
                        SettingsDivider()
                        SettingsNote(
                            stringResource(R.string.settings_privacy_helper),
                            style = NotesTheme.typography.caption,
                        )
                    }

                    SettingsNote(
                        stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                        style = NotesTheme.typography.caption,
                        color = colors.textSubtle,
                    )
                }
            }
        }
    }
}

/**
 * Las secciones de la web (`rounded-2xl border bg-base-light`, titulo
 * `text-xl` en Poppins) aplicadas a las celdas del kit.
 */
@Composable
private fun notesSettingsStyle() = SettingsDefaults.style(
    shape = Radius.xlShape,
    containerColor = NotesTheme.colors.surface,
    border = BorderStroke(BorderWidth.thin, NotesTheme.colors.border),
    headerStyle = NotesTheme.typography.title,
    headerColor = NotesTheme.colors.textStrong,
    headerUppercase = false,
    dividerColor = NotesTheme.colors.border,
    // En oscuro `primary` es un relleno demasiado oscuro como texto.
    actionColor = NotesTheme.colors.accent,
    successColor = NotesTheme.colors.positive,
)

/** Icono de una celda de accion: toma el color de la celda (marca o error). */
@Composable
private fun RowIcon(@DrawableRes icon: Int) {
    FaIcon(icon, contentDescription = null, tint = LocalContentColor.current, size = 18.dp)
}

/** "Exportando 12 de 80 notas" (plural por el total); sin total, solo la accion. */
@Composable
private fun backupWorkingText(status: BackupStatus.Working): String = when {
    status.total == 0 -> stringResource(if (status.importing) R.string.settings_import_working else R.string.settings_export_working)
    status.importing -> pluralStringResource(R.plurals.settings_import_progress, status.total, status.done, status.total)
    else -> pluralStringResource(R.plurals.settings_export_progress, status.total, status.done, status.total)
}

/** Texto del resultado y si es un fallo. */
@Composable
private fun backupStatusText(status: BackupStatus?): Pair<String, Boolean>? = when (status) {
    null -> null
    is BackupStatus.Working -> backupWorkingText(status) to false
    is BackupStatus.Exported ->
        stringResource(R.string.settings_export_done, status.summary.notes, status.summary.categories) to false
    is BackupStatus.Imported -> stringResource(
        R.string.settings_import_done,
        status.summary.notesCreated,
        status.summary.categoriesCreated,
        status.summary.notesSkipped,
    ) to false
    BackupStatus.Invalid -> stringResource(R.string.settings_import_invalid) to true
    is BackupStatus.Failed -> stringResource(R.string.settings_backup_failed, status.message) to true
}

private const val BACKUP_MIME_TYPE = "application/json"

/** `sito-notas-AAAA-MM-DD.json`. */
private fun backupFileName(): String = "sito-notas-${java.time.LocalDate.now()}.json"

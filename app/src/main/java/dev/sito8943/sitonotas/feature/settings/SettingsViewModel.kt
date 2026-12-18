package dev.sito8943.sitonotas.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.sito8943.kit.auth.SessionRepository
import dev.sito8943.kit.auth.SessionState
import dev.sito8943.sitonotas.core.data.entity.PendingStats
import dev.sito8943.sitonotas.core.settings.AppLanguage
import dev.sito8943.sitonotas.core.settings.AppPreferences
import dev.sito8943.kit.sync.SyncCoordinator
import dev.sito8943.kit.sync.SyncStatus
import dev.sito8943.kit.auth.AuthApi
import dev.sito8943.kit.auth.PasswordChange
import dev.sito8943.sitonotas.feature.backup.ExportSummary
import dev.sito8943.sitonotas.feature.backup.ImportSummary
import dev.sito8943.sitonotas.feature.backup.InvalidBackupException
import dev.sito8943.sitonotas.feature.backup.NotesBackup
import dev.sito8943.sitonotas.ui.theme.ThemePreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    /** Correo de la cuenta, o nulo sin sesion. */
    val accountEmail: String? = null,
    val syncStatus: SyncStatus = SyncStatus.Idle,
    val lastSyncAt: Long? = null,
    val pending: Int = 0,
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val language: AppLanguage? = null,
)

/** Leer y escribir el archivo elegido con el selector del sistema (SAF). */
interface BackupFiles {
    suspend fun read(uri: Uri): String
    suspend fun write(uri: Uri, text: String)
}

sealed interface BackupStatus {
    /** [total] is 0 until the file is read; [done] of [total] notes afterwards. */
    data class Working(val importing: Boolean, val done: Int = 0, val total: Int = 0) : BackupStatus
    data class Exported(val summary: ExportSummary) : BackupStatus
    data class Imported(val summary: ImportSummary) : BackupStatus
    data object Invalid : BackupStatus
    data class Failed(val message: String) : BackupStatus
}

class SettingsViewModel(
    private val session: SessionRepository,
    private val preferences: AppPreferences,
    private val syncCoordinator: SyncCoordinator<*>,
    pendingCount: Flow<PendingStats>,
    authApi: AuthApi,
    private val backup: NotesBackup,
    private val files: BackupFiles,
) : ViewModel() {

    /** Cambiar contraseña (seccion Seguridad): el formulario y su envio son del kit. */
    val password = PasswordChange(authApi, session, viewModelScope)

    private val _backupStatus = MutableStateFlow<BackupStatus?>(null)
    val backupStatus: StateFlow<BackupStatus?> = _backupStatus.asStateFlow()

    /** Sin decidir cuenta como "no", como en la web. */
    val analyticsAllowed: StateFlow<Boolean> = preferences.analyticsConsent
        .map { it == true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val state: StateFlow<SettingsUiState> = combine(
        session.state,
        syncCoordinator.status,
        preferences.lastSyncAt,
        pendingCount,
        combine(preferences.themeName, preferences.languageTag) { theme, language -> theme to language },
    ) { sessionState, status, lastSync, pending, (theme, language) ->
        SettingsUiState(
            accountEmail = (sessionState as? SessionState.Authenticated)?.session?.let {
                it.email.ifBlank { it.username }
            },
            syncStatus = status,
            lastSyncAt = lastSync,
            pending = pending.count,
            theme = ThemePreference.fromName(theme),
            language = AppLanguage.fromTag(language),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun syncNow() {
        viewModelScope.launch { syncCoordinator.syncNow() }
    }

    /** Cierra la sesion; las notas locales se quedan en el telefono. */
    fun signOut() {
        viewModelScope.launch { session.signOut() }
    }

    fun setTheme(theme: ThemePreference) {
        viewModelScope.launch { preferences.setThemeName(theme.name) }
    }

    fun setLanguage(language: AppLanguage?) {
        viewModelScope.launch { preferences.setLanguageTag(language?.tag) }
    }

    /** Solo se guarda: la app no envia analitica. */
    fun setAnalytics(allowed: Boolean) {
        viewModelScope.launch { preferences.setAnalyticsConsent(allowed) }
    }

    fun export(uri: Uri) = runBackup(importing = false) {
        val (text, summary) = backup.export { done, total -> progress(importing = false, done, total) }
        files.write(uri, text)
        BackupStatus.Exported(summary)
    }

    fun import(uri: Uri) = runBackup(importing = true) {
        BackupStatus.Imported(backup.import(files.read(uri)) { done, total -> progress(importing = true, done, total) })
    }

    private fun progress(importing: Boolean, done: Int, total: Int) {
        _backupStatus.value = BackupStatus.Working(importing, done, total)
    }

    private fun runBackup(importing: Boolean, block: suspend () -> BackupStatus) {
        _backupStatus.value = BackupStatus.Working(importing)
        viewModelScope.launch {
            _backupStatus.value = try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (_: InvalidBackupException) {
                BackupStatus.Invalid
            } catch (error: Exception) {
                BackupStatus.Failed(error.message ?: error.javaClass.simpleName)
            }
        }
    }
}

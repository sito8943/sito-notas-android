package dev.sito8943.sitonotas.core.di

import android.content.Context
import android.net.Uri
import dev.sito8943.sitonotas.BuildConfig
import dev.sito8943.kit.auth.AndroidKeystoreSessionStore
import dev.sito8943.kit.auth.SessionRepository
import dev.sito8943.kit.auth.SessionState
import dev.sito8943.kit.auth.SessionStore
import dev.sito8943.sitonotas.core.data.NotesDatabase
import dev.sito8943.kit.sync.VersionClock
import dev.sito8943.sitonotas.core.network.ImageLoader
import dev.sito8943.kit.network.RestClient
import dev.sito8943.sitonotas.core.settings.AppPreferences
import dev.sito8943.sitonotas.core.sync.SyncResult
import dev.sito8943.sitonotas.core.sync.notesAccountGuard
import dev.sito8943.sitonotas.core.sync.pendingChanges
import dev.sito8943.sitonotas.core.sync.NotesApi
import dev.sito8943.sitonotas.core.sync.ReorderApi
import dev.sito8943.sitonotas.core.sync.ReorderSync
import dev.sito8943.sitonotas.core.sync.RealtimeClient
import dev.sito8943.kit.sync.SyncCoordinator
import dev.sito8943.sitonotas.core.sync.SyncEngine
import dev.sito8943.sitonotas.core.sync.SyncPull
import dev.sito8943.sitonotas.core.sync.SyncPush
import dev.sito8943.kit.auth.AuthViewModel
import dev.sito8943.kit.auth.AuthApi
import dev.sito8943.sitonotas.feature.categories.CategoriesViewModel
import dev.sito8943.sitonotas.feature.categories.CategoryRepository
import dev.sito8943.sitonotas.feature.notes.NoteEditorViewModel
import dev.sito8943.sitonotas.feature.notes.NoteRepository
import dev.sito8943.sitonotas.feature.notes.NotesViewModel
import dev.sito8943.sitonotas.feature.backup.NotesBackup
import dev.sito8943.sitonotas.feature.settings.BackupFiles
import dev.sito8943.sitonotas.feature.notes.images.NoteImagePreparer
import dev.sito8943.sitonotas.feature.notes.images.NoteImageSupport
import dev.sito8943.sitonotas.feature.notes.images.NoteImagesApi
import dev.sito8943.sitonotas.feature.settings.SettingsViewModel
import dev.sito8943.sitonotas.feature.sharing.PublicNoteViewModel
import dev.sito8943.sitonotas.feature.sharing.ShareNoteViewModel
import dev.sito8943.sitonotas.feature.sharing.SharedNoteViewModel
import dev.sito8943.sitonotas.feature.sharing.SharedNotesViewModel
import dev.sito8943.sitonotas.feature.sharing.UnseenShares
import dev.sito8943.sitonotas.feature.sharing.data.SharingApi
import dev.sito8943.sitonotas.feature.trash.TrashViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException

/**
 * Unica raiz de construccion de dependencias, perezosa. Sin Hilt, igual que
 * SitoWallet.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    /** Vive lo que el proceso: refresco de sesion, sync y autoguardado final. */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val json = Json {
        // Un campo nuevo del backend no debe romper una version que no lo conoce.
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    val database: NotesDatabase by lazy { NotesDatabase.build(appContext) }

    private val versionClock = VersionClock()

    val preferences: AppPreferences by lazy { AppPreferences(appContext) }

    /**
     * Nombres de siempre: otro archivo o alias se leeria como "sin sesion" y
     * echaria a quien actualiza la app.
     */
    private val sessionStore: SessionStore by lazy {
        AndroidKeystoreSessionStore(
            appContext,
            json,
            preferencesName = "sitonotas.encrypted_session",
            keyAlias = "sitonotas.session",
        )
    }

    /**
     * Dos clientes, una sesion: sito-auth y la API de notas son hosts
     * distintos, pero los dos leen el token y refrescan por `SessionRepository`.
     * El ciclo cliente <-> sesion se rompe con thunks, como en SitoWallet.
     */
    private val authClient: RestClient by lazy {
        RestClient(
            baseUrl = BuildConfig.AUTH_BASE_URL,
            json = json,
            tokens = { sessionRepository },
            requestTimeoutSeconds = REQUEST_TIMEOUT_SECONDS,
        )
    }

    private val notesClient: RestClient by lazy {
        RestClient(
            baseUrl = BuildConfig.API_BASE_URL,
            json = json,
            tokens = { sessionRepository },
            requestTimeoutSeconds = REQUEST_TIMEOUT_SECONDS,
        )
    }

    /** El enlace del correo de recuperacion lo completa la web de notas (`AppRoute.UpdatePassword`). */
    val authApi: AuthApi by lazy {
        AuthApi(authClient, passwordResetRedirectTo = "https://notas.sito8943.com/auth/update-password")
    }

    val sessionRepository: SessionRepository by lazy {
        SessionRepository(store = sessionStore, api = { authApi }, scope = applicationScope)
    }

    val noteRepository: NoteRepository by lazy { NoteRepository(database, versionClock) }

    val categoryRepository: CategoryRepository by lazy { CategoryRepository(database, versionClock) }

    private val notesApi by lazy { NotesApi(notesClient) }

    /** Orden manual: se aplica en local y sube como paso extra de la sync. */
    val reorderSync: ReorderSync by lazy {
        ReorderSync(
            database = database,
            store = preferences,
            api = ReorderApi(notesClient),
            requestSync = { syncCoordinator.requestSync() },
        )
    }

    val syncCoordinator: SyncCoordinator<SyncResult> by lazy {
        val engine = SyncEngine(
            push = SyncPush(database, notesApi),
            pull = SyncPull(database, notesApi, preferences),
            state = preferences,
            extraSteps = listOf(reorderSync),
        )
        SyncCoordinator(
            syncWithProgress = engine::sync,
            pendingChanges = database.pendingChanges(),
            userId = sessionRepository.userId,
            scope = applicationScope,
            accountGuard = notesAccountGuard(database, preferences),
        )
    }

    /** Eventos del servidor -> sincronizacion. Arranca con la app; conecta solo en primer plano. */
    val realtimeClient: RealtimeClient by lazy {
        RealtimeClient(
            socketUrl = RealtimeClient.socketUrlOf(BuildConfig.API_BASE_URL),
            tokens = sessionRepository,
            sessionState = sessionRepository.state,
            scope = applicationScope,
            onRemoteChange = { syncCoordinator.requestSync() },
        )
    }

    /** Imagenes de las notas (publicas): cache HTTP en disco + memoria. */
    val imageLoader: ImageLoader by lazy { ImageLoader(appContext.cacheDir) }

    private val noteImageSupport: NoteImageSupport by lazy {
        val preparer = NoteImagePreparer(appContext.contentResolver)
        NoteImageSupport(
            uploader = NoteImagesApi(notesClient, BuildConfig.API_BASE_URL),
            prepare = preparer::prepare,
            isSignedIn = { sessionRepository.state.value is SessionState.Authenticated },
            requestSync = { syncCoordinator.requestSync() },
        )
    }

    /** Sharing is online only (no Room): shares, public links, "shared with me". */
    private val sharingApi by lazy { SharingApi(notesClient) }

    val unseenShares: UnseenShares by lazy {
        UnseenShares(sessionRepository.state, sharingApi, applicationScope)
    }

    fun createShareNoteViewModel(noteId: Long?) =
        ShareNoteViewModel(noteId, noteRepository, sessionRepository.state, sharingApi)

    fun createSharedNotesViewModel() = SharedNotesViewModel(sessionRepository.state, sharingApi, unseenShares)

    fun createSharedNoteViewModel(remoteId: Long) =
        SharedNoteViewModel(remoteId, sharingApi, noteRepository, applicationScope)

    fun createPublicNoteViewModel(token: String) = PublicNoteViewModel(token, sharingApi, noteRepository)

    fun createAuthViewModel() = AuthViewModel(authApi, sessionRepository)

    fun createNotesViewModel() = NotesViewModel(
        notes = noteRepository,
        categories = categoryRepository,
        reorder = reorderSync::reorder,
        syncStatus = syncCoordinator.status,
    )

    fun createNoteEditorViewModel(noteId: Long?) = NoteEditorViewModel(
        noteId = noteId,
        notes = noteRepository,
        categories = categoryRepository,
        saveScope = applicationScope,
        images = noteImageSupport,
    )

    fun createCategoriesViewModel() = CategoriesViewModel(categoryRepository)

    fun createTrashViewModel() = TrashViewModel(noteRepository)

    val notesBackup: NotesBackup by lazy { NotesBackup(database, versionClock, json) }

    private val backupFiles = object : BackupFiles {
        override suspend fun read(uri: Uri): String = withContext(Dispatchers.IO) {
            appContext.contentResolver.openInputStream(uri)?.use { it.reader().readText() }
                ?: throw IOException("No se pudo abrir el archivo")
        }

        override suspend fun write(uri: Uri, text: String) = withContext(Dispatchers.IO) {
            // "wt": trunca si el usuario eligio un archivo existente.
            appContext.contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) }
                ?: throw IOException("No se pudo escribir el archivo")
        }
    }

    fun createSettingsViewModel() = SettingsViewModel(
        session = sessionRepository,
        preferences = preferences,
        syncCoordinator = syncCoordinator,
        pendingCount = database.sync().observePendingStats(),
        authApi = authApi,
        backup = notesBackup,
        files = backupFiles,
    )

    private companion object {
        /** SitoNotas always used 15 s (the kit's default is 20). */
        const val REQUEST_TIMEOUT_SECONDS = 15L
    }
}

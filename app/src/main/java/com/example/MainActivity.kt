package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.AudioPrefs
import com.example.audio.AudioSettings
import com.example.audio.ChiptuneSoundEngine
import com.example.audio.LocalSoundEngine
import com.example.data.CloudSaveRepository
import com.example.data.JsonContentRepository
import com.example.data.LocalCareerBackupStore
import com.example.data.performSignOut
import com.example.i18n.AppLanguage
import com.example.i18n.LanguagePrefs
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor
import com.example.ui.AuthScreen
import com.example.ui.CareerSlotHubScreen
import com.example.ui.MainGameScreen
import com.example.ui.theme.LocalStudioHaptics
import com.example.ui.theme.PixelForgeTheme
import com.example.ui.theme.rememberStudioHaptics
import com.example.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        JsonContentRepository.initialize(applicationContext)
        enableEdgeToEdge()
        setContent {
            PixelForgeTheme {
                PixelForgeAppRoot()
            }
        }
    }
}

@Composable
private fun PixelForgeAppRoot() {
    val context = LocalContext.current
    var currentLanguage by remember { mutableStateOf(LanguagePrefs.loadLanguage(context)) }
    val onSelectLanguage: (AppLanguage) -> Unit = { lang ->
        currentLanguage = lang
        LanguagePrefs.saveLanguage(context, lang)
    }

    var audioSettings by remember { mutableStateOf(AudioPrefs.load(context)) }
    val appCtx = remember(context) { context.applicationContext }
    val soundEngine = remember(appCtx) { ChiptuneSoundEngine(appCtx, audioSettings) }
    val onUpdateAudioSettings: (AudioSettings) -> Unit = { updated ->
        audioSettings = updated
        soundEngine.settings = updated
        AudioPrefs.save(context, updated)
    }

    LaunchedEffect(soundEngine) {
        soundEngine.syncMusicState()
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, soundEngine) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> soundEngine.resumeMusicForLifecycle()
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> soundEngine.pauseMusicForLifecycle()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            soundEngine.release()
        }
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val hapticsController = rememberStudioHaptics()

    CompositionLocalProvider(
        LocalAppLanguage provides currentLanguage,
        LocalAppStrings provides stringsFor(currentLanguage),
        LocalSoundEngine provides soundEngine,
        LocalStudioHaptics provides hapticsController
    ) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onSelectLanguage = onSelectLanguage
            )
        } else {
            val uid = user.uid
            val fallbackFounder = if (currentLanguage == AppLanguage.TR) "Stüdyo Kurucusu" else "Studio Founder"
            val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: user.email ?: fallbackFounder
            key(uid) {
                AuthenticatedStudioFlow(
                    currentUserId = uid,
                    userDisplayName = displayName,
                    currentLanguage = currentLanguage,
                    onSelectLanguage = onSelectLanguage,
                    audioSettings = audioSettings,
                    onUpdateAudioSettings = onUpdateAudioSettings
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedStudioFlow(
    currentUserId: String,
    userDisplayName: String,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    audioSettings: AudioSettings,
    onUpdateAudioSettings: (AudioSettings) -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: StudioViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                StudioViewModel(
                    repository = CloudSaveRepository(appContext),
                    localBackupStore = LocalCareerBackupStore(appContext),
                    currentUserId = currentUserId
                )
            }
        }
    )

    LaunchedEffect(currentLanguage) {
        viewModel.setLanguage(currentLanguage)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val onSignOut: () -> Unit = {
        performSignOut(
            credentialManager = credentialManager,
            scope = scope
        )
    }

    if (uiState.career == null) {
        // Scope Hub Firestore listeners strictly to the Career Hub so active gameplay avoids redundant Hub reads
        val saveSlotsState by viewModel.saveSlotsState.collectAsStateWithLifecycle()
        val hallOfFameUiState by viewModel.hallOfFameUiState.collectAsStateWithLifecycle()
        val pendingSyncSlots by viewModel.pendingLocalSyncSlotIndices.collectAsStateWithLifecycle()
        val isOfflineMode by viewModel.isOfflineBackupMode.collectAsStateWithLifecycle()
        val loadingSlotIndex by viewModel.loadingSlotIndex.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            viewModel.loadHallOfFameIfNeeded()
        }

        CareerSlotHubScreen(
            userDisplayName = userDisplayName,
            saveSlotsState = saveSlotsState,
            hallOfFameUiState = hallOfFameUiState,
            loadingSlotIndex = loadingSlotIndex,
            pendingSyncSlotIndices = pendingSyncSlots,
            isOfflineMode = isOfflineMode,
            onLoadSlot = viewModel::loadCareerFromSlot,
            onCreateCareer = { slotIdx, studioName, founderName, specialty, overwrite ->
                viewModel.startNewCareerInSlot(slotIdx, studioName, founderName, specialty, overwrite)
            },
            onDeleteSlot = viewModel::deleteCloudSlot,
            onRetryCloud = viewModel::retryCloudSync,
            onSelectHallOfFameGenre = viewModel::selectHallOfFameGenre,
            onLoadMoreHallOfFame = { viewModel.loadHallOfFame(reset = false) },
            onSignOut = onSignOut,
            onSelectLanguage = onSelectLanguage
        )
    } else {
        MainGameScreen(
            uiState = uiState,
            viewModel = viewModel,
            audioSettings = audioSettings,
            onUpdateAudioSettings = onUpdateAudioSettings,
            onSignOut = onSignOut,
            onSelectLanguage = onSelectLanguage
        )
    }
}

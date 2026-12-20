package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Redeem
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.createCredentialManagerOrNull
import com.example.auth.isFirebaseAvailable
import com.example.auth.signOutUser
import com.example.data.LocalGuestAtelierDataSource
import com.example.data.OfflineArtworkManager
import com.example.data.OfflineInterfaceCache
import com.example.data.OfflinePackState
import com.example.data.SessionPersistenceManager
import com.example.data.artworks.ArtworkCatalog
import com.example.data.firebase.PintaNumRepository
import com.example.model.Artwork
import com.example.ui.auth.AuthScreen
import com.example.ui.canvas.ColoringScreen
import com.example.ui.gallery.ExploreScreen
import com.example.ui.gallery.MyWorksScreen
import com.example.ui.rewards.RewardsScreen
import com.example.ui.theme.LocalAtelierColors
import com.example.ui.update.SigningConflictDialog
import com.example.ui.update.UpdateAvailableDialog
import com.example.ui.update.UpdateSettingsDialog
import com.example.ui.update.UpdateTopBanner
import com.example.update.AppUpdateManager
import com.example.update.UpdateUiState
import com.example.viewmodel.AtelierUiState
import com.example.viewmodel.AtelierViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.launch

private enum class AtelierTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    EXPLORE("Explorar", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore"),
    MY_WORKS("Minhas Obras", Icons.Rounded.Collections, Icons.Outlined.Collections, "nav_my_works"),
    REWARDS("Recompensas", Icons.Rounded.Redeem, Icons.Outlined.Redeem, "nav_rewards")
}

@Composable
fun PintaNumAppRoot(
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sessionPersistence = remember(context) { SessionPersistenceManager(context) }
    val offlineInterfaceCache = remember(context) { OfflineInterfaceCache(context) }
    val offlineArtworkManager = remember(context) { OfflineArtworkManager(context) }
    val isOnline by OfflineInterfaceCache.observeIsOnline(context).collectAsStateWithLifecycle(
        initialValue = OfflineInterfaceCache.isCurrentlyOnline(context)
    )
    val updateManager = remember(context) { AppUpdateManager(context) }
    val updateState by updateManager.state.collectAsStateWithLifecycle()

    val firebaseReady = remember(context) { isFirebaseAvailable(context) }
    var showUpdateSettings by remember { mutableStateOf(false) }
    var dismissedConflictTag by remember { mutableStateOf<String?>(null) }
    var showConflictDialogManual by remember { mutableStateOf(false) }
    var skipAutoSignIn by remember { mutableStateOf(false) }
    var currentUser by remember {
        mutableStateOf(if (firebaseReady) Firebase.auth.currentUser else null)
    }
    var isGuestTestMode by remember {
        mutableStateOf(currentUser == null && sessionPersistence.isGuestModeSaved())
    }

    // Lifecycle-driven 5-second silent update sensor (active only while app is in foreground)
    DisposableEffect(lifecycleOwner, updateManager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> updateManager.startUpdateSensor()
                Lifecycle.Event.ON_RESUME -> updateManager.refreshInstallPermissionState()
                Lifecycle.Event.ON_STOP -> updateManager.stopUpdateSensor()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            updateManager.startUpdateSensor()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            updateManager.stopUpdateSensor()
        }
    }

    if (firebaseReady) {
        DisposableEffect(Unit) {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
                if (auth.currentUser != null) {
                    skipAutoSignIn = false
                    isGuestTestMode = false
                    sessionPersistence.setGuestModeSaved(false)
                }
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }
    }

    val hasTopUpdateBanner = updateState is UpdateUiState.Downloading ||
        updateState is UpdateUiState.ReadyToInstall ||
        updateState is UpdateUiState.Error ||
        updateState is UpdateUiState.UpToDate

    val hasUpdateBadge = updateState is UpdateUiState.Available ||
        updateState is UpdateUiState.ReadyToInstall

    Column(modifier = Modifier.fillMaxSize()) {
        // Slim top progress bar during background download / ready-to-install prompt
        UpdateTopBanner(
            state = updateState,
            onCancelDownload = { updateManager.cancelDownload() },
            onInstallNow = { updateManager.triggerInstall(context) },
            onResolveSigningConflict = { showConflictDialogManual = true },
            onRetryDownload = { release -> updateManager.startBackgroundDownload(release) },
            onDismissMessage = { updateManager.clearStatusMessage() }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val user = currentUser
            when {
                user != null -> {
                    val uid = user.uid
                    val displayName = user.displayName ?: "Artista"
                    key(uid) {
                        AuthenticatedAtelierShell(
                            currentUserId = uid,
                            displayName = displayName,
                            isGuestMode = false,
                            isDarkTheme = isDarkTheme,
                            isOnline = isOnline,
                            configuredRepo = updateManager.getConfiguredRepo(),
                            onToggleTheme = onToggleTheme,
                            sessionPersistence = sessionPersistence,
                            offlineInterfaceCache = offlineInterfaceCache,
                            offlineArtworkManager = offlineArtworkManager,
                            hasExternalTopBanner = hasTopUpdateBanner,
                            hasUpdateBadge = hasUpdateBadge,
                            onOpenUpdateSettings = { showUpdateSettings = true },
                            onSwitchToGuestMode = {
                                sessionPersistence.setGuestModeSaved(true)
                                isGuestTestMode = true
                                currentUser = null
                            },
                            onSignedOut = {
                                skipAutoSignIn = true
                                currentUser = null
                            }
                        )
                    }
                }

                isGuestTestMode -> {
                    key(LocalGuestAtelierDataSource.GUEST_USER_ID) {
                        AuthenticatedAtelierShell(
                            currentUserId = LocalGuestAtelierDataSource.GUEST_USER_ID,
                            displayName = "Visitante",
                            isGuestMode = true,
                            isDarkTheme = isDarkTheme,
                            isOnline = isOnline,
                            configuredRepo = updateManager.getConfiguredRepo(),
                            onToggleTheme = onToggleTheme,
                            sessionPersistence = sessionPersistence,
                            offlineInterfaceCache = offlineInterfaceCache,
                            offlineArtworkManager = offlineArtworkManager,
                            hasExternalTopBanner = hasTopUpdateBanner,
                            hasUpdateBadge = hasUpdateBadge,
                            onOpenUpdateSettings = { showUpdateSettings = true },
                            onSwitchToGuestMode = {},
                            onSignedOut = {
                                skipAutoSignIn = true
                                sessionPersistence.setGuestModeSaved(false)
                                isGuestTestMode = false
                            }
                        )
                    }
                }

                else -> {
                    AuthScreen(
                        skipAutoSignIn = skipAutoSignIn,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme,
                        onAuthSuccess = {
                            skipAutoSignIn = false
                            isGuestTestMode = false
                            sessionPersistence.setGuestModeSaved(false)
                            currentUser = if (firebaseReady) Firebase.auth.currentUser else null
                        },
                        onEnterGuestMode = {
                            skipAutoSignIn = false
                            sessionPersistence.setGuestModeSaved(true)
                            isGuestTestMode = true
                        }
                    )
                }
            }
        }
    }

    // Update notification dialog: user chooses to download in background or decline
    val availableState = updateState as? UpdateUiState.Available
    if (availableState != null) {
        UpdateAvailableDialog(
            release = availableState.release,
            hasSigningConflict = availableState.hasSigningConflict,
            onAcceptDownload = { updateManager.startBackgroundDownload(availableState.release) },
            onDecline = { updateManager.dismissUpdatePrompt() }
        )
    }

    // Signing conflict resolution dialog (if installed APK signature differs from downloaded release)
    val readyState = updateState as? UpdateUiState.ReadyToInstall
    if (readyState != null &&
        readyState.hasSigningConflict &&
        (showConflictDialogManual || dismissedConflictTag != readyState.release.tagName)
    ) {
        SigningConflictDialog(
            state = readyState,
            onOpenInBrowser = { updateManager.openReleaseApkInBrowser(context, readyState.release) },
            onUninstallOldApp = { updateManager.requestUninstallCurrentApp(context) },
            onTryInstallAnyway = {
                showConflictDialogManual = false
                dismissedConflictTag = readyState.release.tagName
                updateManager.triggerInstall(context)
            },
            onDismiss = {
                showConflictDialogManual = false
                dismissedConflictTag = readyState.release.tagName
            }
        )
    }

    // Manual update check & GitHub repository configuration dialog
    if (showUpdateSettings) {
        UpdateSettingsDialog(
            currentVersionLabel = updateManager.currentVersionLabel(),
            configuredRepo = updateManager.getConfiguredRepo(),
            isChecking = updateState is UpdateUiState.Checking,
            onSaveAndCheck = { repo ->
                updateManager.setConfiguredRepo(repo)
                showUpdateSettings = false
                updateManager.checkForUpdates(manual = true)
            },
            onDismiss = { showUpdateSettings = false }
        )
    }
}

@Composable
private fun AuthenticatedAtelierShell(
    currentUserId: String,
    displayName: String,
    isGuestMode: Boolean,
    isDarkTheme: Boolean,
    isOnline: Boolean,
    configuredRepo: String,
    onToggleTheme: () -> Unit,
    sessionPersistence: SessionPersistenceManager,
    offlineInterfaceCache: OfflineInterfaceCache,
    offlineArtworkManager: OfflineArtworkManager,
    hasExternalTopBanner: Boolean,
    hasUpdateBadge: Boolean,
    onOpenUpdateSettings: () -> Unit,
    onSwitchToGuestMode: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { createCredentialManagerOrNull(context) }

    val viewModel: AtelierViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dataSource = if (isGuestMode) {
                    LocalGuestAtelierDataSource(app)
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    runCatching {
                        db.firestoreSettings = FirebaseFirestoreSettings.Builder()
                            .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                            .build()
                    }
                    PintaNumRepository(db)
                }
                AtelierViewModel(
                    repository = dataSource,
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    sessionPersistence = sessionPersistence,
                    offlineInterfaceCache = offlineInterfaceCache
                )
            }
        }
    )

    // Flush any pending debounced saves immediately whenever app moves to background
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.flushPendingSaves()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.flushPendingSaves()
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val optimisticFills by viewModel.optimisticFills.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val completionEvent by viewModel.completionEvent.collectAsStateWithLifecycle()
    val packStates by offlineArtworkManager.packStates.collectAsStateWithLifecycle()
    val interfaceConfig by viewModel.interfaceConfig.collectAsStateWithLifecycle()
    val isUsingOfflineSnapshot by viewModel.isUsingOfflineSnapshot.collectAsStateWithLifecycle()

    val exploreGridState = rememberLazyGridState()
    var downloadingArtwork by remember { mutableStateOf<Artwork?>(null) }

    // Scan downloaded offline packs & sync fresh interface snapshot whenever internet returns
    LaunchedEffect(currentUserId, isOnline, configuredRepo) {
        offlineArtworkManager.scanExistingOfflinePacks(optimisticFills.keys)
        if (isOnline) {
            viewModel.refreshOfflineInterfaceWhenOnline(configuredRepo)
        }
    }

    // Restore last active tab & exact last opened artwork on reopen!
    var activeTab by remember(currentUserId) {
        val savedTabName = sessionPersistence.getLastActiveTab(currentUserId)
        val restored = AtelierTab.entries.firstOrNull { it.name == savedTabName } ?: AtelierTab.EXPLORE
        mutableStateOf(restored)
    }
    var activeArtworkId by remember(currentUserId) {
        val savedId = sessionPersistence.getLastActiveArtworkId(currentUserId)
        val validId = savedId?.takeIf { ArtworkCatalog.getById(it) != null }
        mutableStateOf(validId)
    }

    LaunchedEffect(activeArtworkId) {
        val art = activeArtworkId?.let { ArtworkCatalog.getById(it) } ?: return@LaunchedEffect
        offlineArtworkManager.ensureDownloadedAndPrewarmed(art)
    }

    fun selectTab(tab: AtelierTab) {
        activeTab = tab
        sessionPersistence.setLastActiveTab(currentUserId, tab.name)
    }

    fun openArtwork(artworkId: String) {
        activeArtworkId = artworkId
        sessionPersistence.setLastActiveArtworkId(currentUserId, artworkId)
    }

    val snackbarHostState = remember { SnackbarHostState() }

    fun requestOpenArtwork(artwork: Artwork) {
        if (downloadingArtwork != null) return
        if (offlineArtworkManager.isDownloaded(artwork.id)) {
            openArtwork(artwork.id)
            return
        }
        downloadingArtwork = artwork
        scope.launch {
            val result = offlineArtworkManager.ensureDownloadedAndPrewarmed(artwork)
            downloadingArtwork = null
            result.onSuccess {
                openArtwork(artwork.id)
            }.onFailure { err ->
                snackbarHostState.showSnackbar(
                    err.localizedMessage ?: "Não foi possível salvar o desenho para jogar offline."
                )
            }
        }
    }

    fun closeArtwork() {
        viewModel.clearCompletionEvent()
        viewModel.flushPendingSaves()
        activeArtworkId = null
        sessionPersistence.setLastActiveArtworkId(currentUserId, null)
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val openArtwork = activeArtworkId?.let { ArtworkCatalog.getById(it) }
    if (openArtwork != null) {
        if (uiState is AtelierUiState.Ready) {
            val ready = uiState as AtelierUiState.Ready
            val filled = viewModel.getFilledRegions(openArtwork.id, ready.progressMap)
            val initialResumeState = remember(currentUserId, openArtwork.id) {
                sessionPersistence.getCanvasResumeState(currentUserId, openArtwork.id)
            }
            ColoringScreen(
                artwork = openArtwork,
                filledRegions = filled,
                hintsAvailable = ready.profile.hints.toInt(),
                completionEvent = completionEvent,
                onPaintRegion = { regionId -> viewModel.paintRegion(openArtwork, regionId) },
                onConsumeHint = { onGranted -> viewModel.consumeHint(onGranted) },
                onResetArtwork = {
                    sessionPersistence.clearCanvasResumeState(currentUserId, openArtwork.id)
                    viewModel.resetArtwork(openArtwork.id)
                },
                onDismissCompletionEvent = { viewModel.clearCompletionEvent() },
                onNavigateBack = { closeArtwork() },
                initialResumeState = initialResumeState,
                onSaveResumeState = { resumeState ->
                    sessionPersistence.saveCanvasResumeState(currentUserId, openArtwork.id, resumeState)
                },
                hasExternalTopBanner = hasExternalTopBanner,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme
            )
            return
        } else if (uiState is AtelierUiState.Loading) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            return
        }
    }

    val scaffoldInsets = if (hasExternalTopBanner) {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    } else {
        WindowInsets.safeDrawing
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTabletWidth = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = scaffoldInsets,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                AtelierTopHeader(
                    uiState = uiState,
                    isGuestMode = isGuestMode,
                    isDarkTheme = isDarkTheme,
                    isOnline = isOnline && !isUsingOfflineSnapshot,
                    isTabletWidth = isTabletWidth,
                    hasExternalTopBanner = hasExternalTopBanner,
                    hasUpdateBadge = hasUpdateBadge,
                    onToggleTheme = onToggleTheme,
                    onOpenUpdateSettings = onOpenUpdateSettings,
                    onSignOut = {
                        viewModel.flushPendingSaves()
                        if (isGuestMode) {
                            onSignedOut()
                        } else {
                            signOutUser(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!isTabletWidth) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            AtelierTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag(tab.tag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTabletWidth) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        AtelierTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (val state = uiState) {
                        is AtelierUiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        is AtelierUiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.widthIn(max = 460.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Ops, erro ao carregar sua conta",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(16.dp))
                                        Button(
                                            onClick = { viewModel.retrySync() },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("retry_sync_button")
                                        ) {
                                            Text("Tentar novamente")
                                        }
                                        if (!isGuestMode) {
                                            Spacer(Modifier.height(8.dp))
                                            OutlinedButton(
                                                onClick = {
                                                    signOutUser(
                                                        context = context,
                                                        credentialManager = credentialManager,
                                                        scope = scope,
                                                        onSignOutComplete = onSwitchToGuestMode
                                                    )
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("error_switch_guest_button")
                                            ) {
                                                Text(
                                                    text = "Usar Modo Teste (offline)",
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            TextButton(
                                                onClick = {
                                                    signOutUser(
                                                        context = context,
                                                        credentialManager = credentialManager,
                                                        scope = scope,
                                                        onSignOutComplete = onSignedOut
                                                    )
                                                },
                                                modifier = Modifier.testTag("error_sign_out_button")
                                            ) {
                                                Text(
                                                    text = "Voltar para a tela de login",
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        is AtelierUiState.Ready -> {
                            val canClaimDaily = state.profile.dailyRewardDate != viewModel.todayDateKey()
                            when (activeTab) {
                                AtelierTab.EXPLORE -> {
                                    val filtered = remember(filterState) {
                                        viewModel.filteredArtworks(filterState)
                                    }
                                    ExploreScreen(
                                        profile = state.profile,
                                        artworks = filtered,
                                        filterState = filterState,
                                        progressMap = state.progressMap,
                                        optimisticFills = optimisticFills,
                                        canClaimDaily = canClaimDaily,
                                        packStates = packStates,
                                        interfaceConfig = interfaceConfig,
                                        onSelectCategory = viewModel::selectCategory,
                                        onSelectDifficulty = viewModel::selectDifficulty,
                                        onSelectSubTheme = viewModel::selectSubTheme,
                                        onOpenArtwork = ::requestOpenArtwork,
                                        onUnlockArtwork = { artwork ->
                                            viewModel.unlockArtwork(artwork) {
                                                requestOpenArtwork(artwork)
                                            }
                                        },
                                        onOpenRewards = { selectTab(AtelierTab.REWARDS) },
                                        gridState = exploreGridState
                                    )
                                }

                                AtelierTab.MY_WORKS -> {
                                    MyWorksScreen(
                                        progressMap = state.progressMap,
                                        optimisticFills = optimisticFills,
                                        packStates = packStates,
                                        onOpenArtwork = ::requestOpenArtwork,
                                        onGoExplore = { selectTab(AtelierTab.EXPLORE) }
                                    )
                                }

                                AtelierTab.REWARDS -> {
                                    RewardsScreen(
                                        profile = state.profile,
                                        canClaimDaily = canClaimDaily,
                                        onClaimDailyReward = viewModel::claimDailyReward,
                                        onBuyHintPack = viewModel::buyHintPack,
                                        onUnlockArtwork = { artwork ->
                                            viewModel.unlockArtwork(artwork) {
                                                requestOpenArtwork(artwork)
                                            }
                                        },
                                        onOpenArtwork = ::requestOpenArtwork
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    downloadingArtwork?.let { art ->
        val dlState = packStates[art.id] as? OfflinePackState.Downloading
        val progressFraction = (dlState?.progress ?: 0.25f).coerceIn(0f, 1f)
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CloudDownload,
                    contentDescription = "Baixando desenho offline",
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Preparando para uso offline") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Baixando \"${art.title}\" para abrir instantaneamente e jogar sem internet...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .testTag("offline_download_progress")
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${(progressFraction * 100).toInt()}% concluído",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
private fun AtelierTopHeader(
    uiState: AtelierUiState,
    isGuestMode: Boolean,
    isDarkTheme: Boolean,
    isOnline: Boolean,
    isTabletWidth: Boolean,
    hasExternalTopBanner: Boolean,
    hasUpdateBadge: Boolean,
    onToggleTheme: () -> Unit,
    onOpenUpdateSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    val extraColors = LocalAtelierColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (!hasExternalTopBanner) Modifier.statusBarsPadding() else Modifier)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (isTabletWidth) 24.dp else 14.dp,
                        end = if (isTabletWidth) 12.dp else 4.dp,
                        top = 8.dp,
                        bottom = 8.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Color by Number",
                            style = if (isTabletWidth) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isGuestMode) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "Teste",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (!isOnline) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.testTag("offline_mode_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = "Modo Offline",
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                    if (uiState is AtelierUiState.Ready) {
                        Text(
                            text = when {
                                isGuestMode && !isOnline -> "Offline • Salvo no aparelho"
                                isGuestMode -> "Salvo no aparelho"
                                !isOnline -> "Offline • Interface salva"
                                else -> "Olá, ${uiState.profile.displayName.substringBefore(" ")}!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                if (uiState is AtelierUiState.Ready) {
                    // Coins balance pill
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = extraColors.coinChipBg
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isTabletWidth) 11.dp else 8.dp,
                                vertical = 5.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = "Moedas",
                                tint = extraColors.coinAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = uiState.profile.coins.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = extraColors.coinChipText,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(Modifier.width(5.dp))
                    // Hints balance pill
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isTabletWidth) 10.dp else 8.dp,
                                vertical = 5.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TipsAndUpdates,
                                contentDescription = "Dicas",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = uiState.profile.hints.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (isDarkTheme) "Alternar para modo dia" else "Alternar para modo noite",
                        tint = if (isDarkTheme) extraColors.coinAccent else MaterialTheme.colorScheme.secondary
                    )
                }

                IconButton(
                    onClick = onOpenUpdateSettings,
                    modifier = Modifier.testTag("check_updates_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (hasUpdateBadge) {
                                Badge(containerColor = extraColors.successBadgeBg)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = "Verificar atualizações",
                            tint = if (hasUpdateBadge) extraColors.successAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Sair da conta",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CareerSerializer
import com.example.data.CloudSaveRepository
import com.example.data.LocalBackupEntry
import com.example.data.LocalCareerBackupStore
import com.example.engine.EcosystemRdEngine
import com.example.engine.LiveOpsDecisionEngine
import com.example.engine.SecurityGuardEngine
import com.example.engine.SimulationEngine
import com.example.engine.StudioGrowthEngine
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import com.example.model.*
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class HallOfFameUiState(
    val entries: List<HallOfFameEntry> = emptyList(),
    val selectedGenre: GameGenre? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val errorMessage: String? = null
)

enum class TutorialHighlightTarget {
    NONE,
    SPEED_CONTROLS,
    QUICK_NEW_GAME,
    SHIP_GAME,
    QUICK_HIRE_STAFF,
    TEAM_HIRE_CTA,
    MARKET_TAB,
    QUICK_OFFICE_GRANTS,
    TURCORN_BUTTON,
    TOOLS_BUTTON
}

data class StudioUiState(
    val activeSlotIndex: Int? = null,
    val existingSlotInCloud: Boolean = false,
    val needsLegacyMigration: Boolean = false,
    val career: StudioCareerState? = null,
    val speed: GameSpeed = GameSpeed.NORMAL,
    val selectedTab: MainTab = MainTab.STUDIO,
    val teamSubTabIndex: Int = 0, // 0 = Roster, 1 = Hiring Pool
    val techSubTabIndex: Int = 0, // 0 = Tech Tree, 1 = Topics, 2 = Engines, 3 = Consoles
    val selectedRoomForSheet: RoomType? = null,
    val showCreateGameWizard: Boolean = false,
    val showFullDevScreen: Boolean = false,
    val showPreLaunchPackaging: Boolean = false,
    val showToolsHubSheet: Boolean = false,
    val showOfficeGrantsModal: Boolean = false,
    val tutorialCardExpanded: Boolean = true,
    val tutorialChecklistExpanded: Boolean = false,
    val visitedMarketInTutorial: Boolean = false,
    val visitedOfficeGrantsInTutorial: Boolean = false,
    val activeTutorialHighlight: TutorialHighlightTarget = TutorialHighlightTarget.NONE,
    val latestDevBurst: DevPointBurst? = null,
    val sequelSourceGame: ReleasedGame? = null,
    val floorOrbs: List<FloorOrb> = emptyList(),
    val cloudSyncing: Boolean = false,
    val hasPendingLocalSync: Boolean = false,
    val lastCloudSyncLabel: String = "Hazır",
    val toastMessage: String? = null,
    val recentMilestoneUnlockStage: Int? = null
)

class StudioViewModel(
    private val repository: CloudSaveRepository,
    private val localBackupStore: LocalCareerBackupStore? = null,
    private val currentUserId: String = ""
) : ViewModel() {

    private var activeLanguage: AppLanguage = AppLanguage.TR
    private val s get() = stringsFor(activeLanguage)

    fun setLanguage(language: AppLanguage) {
        activeLanguage = language
    }

    private val cloudRetryTrigger = MutableStateFlow(0)

    private val _pendingLocalSyncSlotIndices = MutableStateFlow<Set<Int>>(emptySet())
    val pendingLocalSyncSlotIndices: StateFlow<Set<Int>> = _pendingLocalSyncSlotIndices.asStateFlow()

    private val _isOfflineBackupMode = MutableStateFlow(false)
    val isOfflineBackupMode: StateFlow<Boolean> = _isOfflineBackupMode.asStateFlow()

    private var reconcilingLocalBackups = false
    private var lastReconcileAttemptMs = 0L
    private val lastSyncedFingerprints = mutableMapOf<Int, String>()
    private val cloudSyncMutex = Mutex()
    private val trustedClock = SecurityGuardEngine.ServerAnchoredClock()

    private var dialogOpenPaused: Boolean = false

    fun setDialogOpen(isOpen: Boolean) {
        dialogOpenPaused = isOpen
    }

    private val _loadingSlotIndex = MutableStateFlow<Int?>(null)
    val loadingSlotIndex: StateFlow<Int?> = _loadingSlotIndex.asStateFlow()

    private val _hallOfFameUiState = MutableStateFlow(HallOfFameUiState())
    val hallOfFameUiState: StateFlow<HallOfFameUiState> = _hallOfFameUiState.asStateFlow()
    private var hallOfFameCursor: DocumentSnapshot? = null
    private var hallOfFameFetchJob: Job? = null
    private var hallOfFameLoadedOnce: Boolean = false
    private var hallOfFameDirty: Boolean = true

    fun retryCloudSync() {
        lastReconcileAttemptMs = 0L
        hallOfFameDirty = true
        cloudRetryTrigger.value += 1
        loadHallOfFame(reset = true)
    }

    fun loadHallOfFameIfNeeded() {
        val current = _hallOfFameUiState.value
        if (current.isLoading) return
        if (!hallOfFameLoadedOnce || hallOfFameDirty || current.errorMessage != null) {
            loadHallOfFame(reset = true)
        }
    }

    fun selectHallOfFameGenre(genre: GameGenre?) {
        val current = _hallOfFameUiState.value
        if (current.selectedGenre == genre && !current.isLoading && current.errorMessage == null) return
        hallOfFameDirty = true
        _hallOfFameUiState.value = current.copy(
            selectedGenre = genre,
            entries = emptyList(),
            hasMore = false,
            errorMessage = null
        )
        loadHallOfFame(reset = true)
    }

    fun loadHallOfFame(reset: Boolean = true) {
        val current = _hallOfFameUiState.value
        if (!reset && (current.isLoading || current.isLoadingMore || !current.hasMore || current.entries.size >= MAX_HOF_ENTRIES)) {
            return
        }
        if (reset) {
            hallOfFameFetchJob?.cancel()
            hallOfFameCursor = null
            _hallOfFameUiState.value = current.copy(
                isLoading = true,
                isLoadingMore = false,
                errorMessage = null
            )
        } else {
            _hallOfFameUiState.value = current.copy(
                isLoadingMore = true,
                errorMessage = null
            )
        }

        val genreFilter = _hallOfFameUiState.value.selectedGenre
        val alreadyLoaded = if (reset) 0 else _hallOfFameUiState.value.entries.size
        val pageSize = (MAX_HOF_ENTRIES - alreadyLoaded).coerceAtMost(HOF_PAGE_SIZE)
        if (pageSize <= 0) {
            _hallOfFameUiState.value = _hallOfFameUiState.value.copy(
                isLoading = false,
                isLoadingMore = false,
                hasMore = false
            )
            return
        }

        hallOfFameFetchJob = viewModelScope.launch {
            val res = repository.fetchHallOfFamePage(
                genreFilter = genreFilter,
                pageSize = pageSize,
                startAfter = if (reset) null else hallOfFameCursor
            )
            res.onSuccess { page ->
                hallOfFameCursor = page.lastDocument
                val baseEntries = if (reset) emptyList() else _hallOfFameUiState.value.entries
                val seenIds = baseEntries.map { it.id }.toMutableSet()
                val merged = (baseEntries + page.entries.filter { it.id.isBlank() || seenIds.add(it.id) })
                    .take(MAX_HOF_ENTRIES)
                hallOfFameLoadedOnce = true
                hallOfFameDirty = false
                _hallOfFameUiState.value = _hallOfFameUiState.value.copy(
                    entries = merged,
                    isLoading = false,
                    isLoadingMore = false,
                    hasMore = page.hasMore && merged.size < MAX_HOF_ENTRIES,
                    errorMessage = null
                )
            }.onFailure { err ->
                _hallOfFameUiState.value = _hallOfFameUiState.value.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    errorMessage = err.message ?: "Failed to load Hall of Fame."
                )
            }
        }
    }

    private fun refreshPendingLocalSyncSet() {
        val local = localBackupStore?.loadLocalBackups(currentUserId).orEmpty()
        _pendingLocalSyncSlotIndices.value = local.filter { it.pendingCloudSync }.map { it.slot.slotIndex }.toSet()
    }

    private fun reconcilePendingLocalBackups(
        cloudSlots: List<CloudSaveSlot>,
        localBackups: List<LocalBackupEntry>
    ) {
        val store = localBackupStore ?: return
        if (reconcilingLocalBackups || currentUserId.isBlank()) return
        val pending = localBackups.filter { it.pendingCloudSync }
        if (pending.isEmpty()) return
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastReconcileAttemptMs < MIN_RECONCILE_INTERVAL_MS) return
        lastReconcileAttemptMs = nowMs
        reconcilingLocalBackups = true
        viewModelScope.launch {
            try {
                val cloudByIdx = cloudSlots.associateBy { it.slotIndex }
                var anyPushed = false
                for (entry in pending) {
                    val remote = cloudByIdx[entry.slot.slotIndex]
                    if (remote != null &&
                        entry.stateFingerprint.isNotEmpty() &&
                        lastSyncedFingerprints[entry.slot.slotIndex] == entry.stateFingerprint
                    ) {
                        store.markCloudSynced(currentUserId, entry.slot.slotIndex, entry.stateFingerprint)
                        continue
                    }
                    if (LocalCareerBackupStore.isLocalAheadOfCloud(entry, remote)) {
                        val restored = CareerSerializer.fromCloudSaveSlot(entry.slot)
                        val fingerprint = entry.stateFingerprint.ifBlank {
                            LocalCareerBackupStore.computeCareerStateFingerprint(restored)
                        }
                        val res = repository.saveCareerToSlot(
                            slotIndex = entry.slot.slotIndex,
                            career = restored,
                            isExistingSlot = remote != null
                        )
                        if (res.isSuccess) {
                            lastSyncedFingerprints[entry.slot.slotIndex] = fingerprint
                            store.markCloudSynced(currentUserId, entry.slot.slotIndex, fingerprint)
                            anyPushed = true
                        }
                    } else {
                        store.markCloudSynced(currentUserId, entry.slot.slotIndex)
                    }
                }
                refreshPendingLocalSyncSet()
                if (anyPushed && _uiState.value.career != null) {
                    _uiState.value = _uiState.value.copy(
                        hasPendingLocalSync = false,
                        toastMessage = s.statusLoadedCloud
                    )
                }
            } finally {
                reconcilingLocalBackups = false
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val saveSlotsState: StateFlow<UiState<List<CloudSaveSlot>>> = cloudRetryTrigger
        .flatMapLatest {
            repository.observeSaveSlots()
                .map<List<CloudSaveSlot>, UiState<List<CloudSaveSlot>>> { cloudSlots ->
                    // Anchor monotonic clock to latest Firestore server timestamp (zero extra reads)
                    cloudSlots.mapNotNull { it.updatedAt?.seconds }.maxOrNull()?.let { serverSec ->
                        trustedClock.updateServerAnchor(serverSec)
                    }
                    val localBackups = localBackupStore?.loadLocalBackups(currentUserId).orEmpty()
                    _isOfflineBackupMode.value = false
                    _pendingLocalSyncSlotIndices.value = localBackups
                        .filter { it.pendingCloudSync }
                        .map { it.slot.slotIndex }
                        .toSet()
                    reconcilePendingLocalBackups(cloudSlots, localBackups)
                    UiState.Success(LocalCareerBackupStore.mergeCloudAndLocal(cloudSlots, localBackups))
                }
                .onStart { emit(UiState.Loading) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val localBackups = localBackupStore?.loadLocalBackups(currentUserId).orEmpty()
                    if (localBackups.isNotEmpty()) {
                        _isOfflineBackupMode.value = true
                        _pendingLocalSyncSlotIndices.value = localBackups
                            .filter { it.pendingCloudSync }
                            .map { it.slot.slotIndex }
                            .toSet()
                        emit(UiState.Success(localBackups.map { it.slot }))
                    } else {
                        val rootError = firestoreError ?: error
                        emit(UiState.Error(rootError.message ?: "Failed to load cloud save slots."))
                    }
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private var simLoopJob: Job? = null

    fun startNewCareerInSlot(
        slotIndex: Int,
        studioName: String,
        founderName: String,
        specialty: FounderSpecialty,
        overwriteExisting: Boolean
    ) {
        val cleanStudio = SecurityGuardEngine.sanitizeUserText(studioName, "Amber Forge Games", 40)
        val cleanFounder = SecurityGuardEngine.sanitizeUserText(founderName, "Alex Pixel", 40)
        val freshCareer = SimulationEngine.createNewCareer(cleanStudio, cleanFounder, specialty, activeLanguage)
        _uiState.value = StudioUiState(
            activeSlotIndex = slotIndex,
            existingSlotInCloud = overwriteExisting,
            needsLegacyMigration = overwriteExisting,
            career = freshCareer,
            speed = GameSpeed.PAUSED, // Pause immediately so the interactive tutorial greets the player calmly
            selectedTab = MainTab.STUDIO,
            lastCloudSyncLabel = s.statusSyncing
        )
        startSimulationLoop()
        syncCareerToCloud(showToast = false)
    }

    fun loadCareerFromSlot(slot: CloudSaveSlot) {
        if (_loadingSlotIndex.value != null) return

        // Prefer pending local backup immediately when offline or ahead of cloud
        val hasLocalOverride = _isOfflineBackupMode.value || slot.slotIndex in _pendingLocalSyncSlotIndices.value
        if (hasLocalOverride && slot.careerMap.isNotEmpty()) {
            openRestoredCareer(
                slot = slot,
                needsLegacyMigration = false,
                label = s.offlineBackupBadge,
                fromCloud = false
            )
            return
        }

        _loadingSlotIndex.value = slot.slotIndex
        viewModelScope.launch {
            try {
                val payloadResult = repository.loadSlotPayload(slot.slotIndex)
                val payloadMap = payloadResult.getOrNull().orEmpty()
                when {
                    payloadMap.isNotEmpty() -> {
                        val hydrated = slot.copy(careerMap = payloadMap)
                        openRestoredCareer(
                            slot = hydrated,
                            needsLegacyMigration = slot.careerMap.isNotEmpty(),
                            label = s.statusLoadedCloud,
                            fromCloud = true
                        )
                    }
                    slot.careerMap.isNotEmpty() -> {
                        // Seamless backwards-compatible load for pre-v5 saves with inline careerMap
                        openRestoredCareer(
                            slot = slot,
                            needsLegacyMigration = true,
                            label = s.statusLoadedCloud,
                            fromCloud = true
                        )
                    }
                    else -> {
                        val localFallback = localBackupStore
                            ?.loadLocalBackups(currentUserId)
                            ?.firstOrNull { it.slot.slotIndex == slot.slotIndex }
                            ?.slot
                        if (localFallback != null && localFallback.careerMap.isNotEmpty()) {
                            openRestoredCareer(
                                slot = localFallback,
                                needsLegacyMigration = false,
                                label = s.offlineBackupBadge,
                                fromCloud = false
                            )
                        } else if (payloadResult.isFailure) {
                            showToast(payloadResult.exceptionOrNull()?.localizedMessage ?: s.statusSyncOffline)
                        } else {
                            openRestoredCareer(
                                slot = slot,
                                needsLegacyMigration = false,
                                label = s.statusLoadedCloud,
                                fromCloud = true
                            )
                        }
                    }
                }
            } finally {
                _loadingSlotIndex.value = null
            }
        }
    }

    private fun openRestoredCareer(
        slot: CloudSaveSlot,
        needsLegacyMigration: Boolean,
        label: String,
        fromCloud: Boolean = true
    ) {
        slot.updatedAt?.seconds?.let { trustedClock.updateServerAnchor(it) }
        val trustedTime = trustedClock.currentTrustedTime()
        val loadedCareer = CareerSerializer.fromCloudSaveSlot(slot)
        val safeDateKey = SecurityGuardEngine.resolveMonotonicDateKey(loadedCareer.dailyMissionDateKey, trustedTime)
        val baseRestored = SimulationEngine.syncDailyMissions(loadedCareer, safeDateKey)
        val offlineReport = LiveOpsDecisionEngine.computeOfflineIncome(baseRestored, trustedTime)
        val restored = if (offlineReport != null && baseRestored.pendingEvent == null) {
            baseRestored.copy(pendingEvent = PendingModalEvent.OfflineLiveOpsIncome(offlineReport))
        } else {
            baseRestored.copy(lastActiveEpochSec = maxOf(baseRestored.lastActiveEpochSec, trustedTime.epochSec))
        }
        val clockWarningToast = if (trustedTime.clockTampered) {
            if (activeLanguage == AppLanguage.TR) {
                "Cihaz saati sunucuyla uyuşmuyor; çevrimdışı gelir geçici olarak duraklatıldı."
            } else {
                "Device clock differs from server time; offline income is paused."
            }
        } else {
            null
        }
        if (fromCloud && !needsLegacyMigration) {
            lastSyncedFingerprints[slot.slotIndex] = LocalCareerBackupStore.computeCareerStateFingerprint(restored)
        } else {
            lastSyncedFingerprints.remove(slot.slotIndex)
        }
        _uiState.value = StudioUiState(
            activeSlotIndex = slot.slotIndex,
            existingSlotInCloud = true,
            needsLegacyMigration = needsLegacyMigration,
            career = restored,
            speed = if (offlineReport != null) GameSpeed.PAUSED else GameSpeed.NORMAL,
            selectedTab = MainTab.STUDIO,
            showFullDevScreen = restored.activeProject != null && offlineReport == null,
            hasPendingLocalSync = !fromCloud,
            lastCloudSyncLabel = label,
            toastMessage = clockWarningToast
        )
        startSimulationLoop()
    }

    fun deleteCloudSlot(slotId: String) {
        slotId.removePrefix("slot_").toIntOrNull()?.let { lastSyncedFingerprints.remove(it) }
        localBackupStore?.deleteLocalBackup(currentUserId, slotId)
        refreshPendingLocalSyncSet()
        viewModelScope.launch {
            val res = repository.deleteSaveSlot(slotId)
            res.onSuccess {
                showToast(s.toastSlotCleared)
            }.onFailure {
                showToast(it.localizedMessage ?: "Error")
            }
        }
    }

    fun exitToSlotHub(skipFinalSync: Boolean = false) {
        if (!skipFinalSync) {
            syncCareerToCloud(showToast = false)
        }
        simLoopJob?.cancel()
        simLoopJob = null
        _uiState.value = StudioUiState(lastCloudSyncLabel = s.statusReady)
    }

    private fun startSimulationLoop() {
        simLoopJob?.cancel()
        simLoopJob = viewModelScope.launch {
            while (isActive) {
                val cur = _uiState.value
                val speed = cur.speed
                val career = cur.career
                val hasBlockingEvent = career?.pendingEvent != null &&
                    career.pendingEvent !is PendingModalEvent.RandomEventDilemma
                if (career == null || speed == GameSpeed.PAUSED || dialogOpenPaused || hasBlockingEvent || career.bankruptFlag) {
                    delay(250L)
                    continue
                }
                delay(speed.tickDelayMs)
                val latest = _uiState.value
                val latestCareer = latest.career ?: continue
                val latestBlockingEvent = latestCareer.pendingEvent != null &&
                    latestCareer.pendingEvent !is PendingModalEvent.RandomEventDilemma
                if (latest.speed == GameSpeed.PAUSED || dialogOpenPaused || latestBlockingEvent || latestCareer.bankruptFlag) continue

                val tick = SimulationEngine.advanceWeek(latestCareer, activeLanguage)
                val tutorialTickState = autoAdvanceTutorialIfNeeded(tick.state)
                val (evaluatedState, unlockedStage) = SimulationEngine.evaluateProgressionStage(tutorialTickState, activeLanguage)
                val syncedState = SimulationEngine.syncDailyMissions(evaluatedState)
                val mergedOrbs = (latest.floorOrbs + tick.spawnedOrbs).takeLast(3)
                val nextSpeed = if (tick.qaZeroBugsReached) GameSpeed.PAUSED else latest.speed
                val nextToast = when {
                    tick.qaZeroBugsReached -> s.qaZeroBugsReadyToast
                    tick.bannerMessage != null -> tick.bannerMessage
                    else -> latest.toastMessage
                }
                val tutorialChanged = syncedState.tutorialStep != latestCareer.tutorialStep ||
                    (syncedState.tutorialStep == 2 && syncedState.activeProject?.phase != latestCareer.activeProject?.phase)
                _uiState.value = latest.copy(
                    career = syncedState,
                    speed = nextSpeed,
                    floorOrbs = mergedOrbs,
                    latestDevBurst = tick.devPointBurst ?: latest.latestDevBurst,
                    toastMessage = nextToast,
                    recentMilestoneUnlockStage = unlockedStage ?: latest.recentMilestoneUnlockStage,
                    tutorialCardExpanded = if (tutorialChanged) true else latest.tutorialCardExpanded,
                    activeTutorialHighlight = if (tutorialChanged) defaultTutorialHighlightFor(syncedState) else latest.activeTutorialHighlight
                )
                if (tick.quarterCompleted || unlockedStage != null) {
                    syncCareerToCloud(showToast = false)
                }
            }
        }
    }

    fun setSpeed(speed: GameSpeed) {
        _uiState.value = _uiState.value.copy(speed = speed)
    }

    fun selectTab(tab: MainTab) {
        val current = _uiState.value
        val career = current.career
        // Selective Focus Mode: while developing a game, keep Projects & Tech locked,
        // while keeping Studio, Team (hiring/morale) and Market (campaigns/trends) freely accessible!
        val isFocusLocked = career?.activeProject != null &&
            (tab == MainTab.PROJECTS || tab == MainTab.TECH)
        if (isFocusLocked) {
            _uiState.value = current.copy(
                selectedTab = MainTab.STUDIO,
                toastMessage = s.focusModeLockedToast
            )
            return
        }
        val nextTechSubTab = if (tab == MainTab.TECH && career != null && !career.canUseTechAndEngines) {
            1 // Default to Topics sub-tab while Tech Tree is locked in Stage 0–1
        } else {
            current.techSubTabIndex
        }
        val visitedMarket = current.visitedMarketInTutorial || tab == MainTab.MARKET
        val updatedCareer = if (career != null && !career.tutorialCompleted && career.tutorialStep == 4 && tab == MainTab.MARKET) {
            career.copy(tutorialStep = 5)
        } else {
            career
        }
        val nextHighlight = if (updatedCareer != null && updatedCareer.tutorialStep != career?.tutorialStep) {
            defaultTutorialHighlightFor(updatedCareer)
        } else if (tab == MainTab.TEAM && current.activeTutorialHighlight == TutorialHighlightTarget.QUICK_HIRE_STAFF) {
            TutorialHighlightTarget.TEAM_HIRE_CTA
        } else if (tab == MainTab.MARKET && current.activeTutorialHighlight == TutorialHighlightTarget.MARKET_TAB) {
            TutorialHighlightTarget.NONE
        } else {
            current.activeTutorialHighlight
        }
        _uiState.value = current.copy(
            career = updatedCareer,
            selectedTab = tab,
            techSubTabIndex = nextTechSubTab,
            visitedMarketInTutorial = visitedMarket,
            activeTutorialHighlight = nextHighlight,
            tutorialCardExpanded = if (updatedCareer?.tutorialStep != career?.tutorialStep) true else current.tutorialCardExpanded
        )
    }

    fun selectTeamSubTab(subTabIndex: Int) {
        val current = _uiState.value
        val coerced = subTabIndex.coerceIn(0, 1)
        _uiState.value = current.copy(
            selectedTab = MainTab.TEAM,
            teamSubTabIndex = coerced,
            activeTutorialHighlight = if (coerced == 1 && current.activeTutorialHighlight == TutorialHighlightTarget.TEAM_HIRE_CTA) {
                TutorialHighlightTarget.NONE
            } else {
                current.activeTutorialHighlight
            }
        )
    }

    fun openHireStaffPool() {
        val current = _uiState.value
        _uiState.value = current.copy(
            selectedTab = MainTab.TEAM,
            teamSubTabIndex = 1,
            showToolsHubSheet = false,
            showOfficeGrantsModal = false,
            activeTutorialHighlight = TutorialHighlightTarget.NONE
        )
    }

    fun setToolsHubVisible(visible: Boolean) {
        val current = _uiState.value
        _uiState.value = current.copy(
            showToolsHubSheet = visible,
            activeTutorialHighlight = if (visible && current.activeTutorialHighlight == TutorialHighlightTarget.TOOLS_BUTTON) {
                TutorialHighlightTarget.NONE
            } else {
                current.activeTutorialHighlight
            }
        )
    }

    fun setOfficeGrantsModalVisible(visible: Boolean) {
        val current = _uiState.value
        val career = current.career
        val visitedOffice = current.visitedOfficeGrantsInTutorial || visible
        val updatedCareer = if (visible && career != null && !career.tutorialCompleted && career.tutorialStep == 5) {
            career.copy(tutorialStep = 6)
        } else {
            career
        }
        _uiState.value = current.copy(
            career = updatedCareer,
            showOfficeGrantsModal = visible,
            visitedOfficeGrantsInTutorial = visitedOffice,
            activeTutorialHighlight = if (updatedCareer != null && updatedCareer.tutorialStep != career?.tutorialStep) {
                defaultTutorialHighlightFor(updatedCareer)
            } else if (visible && current.activeTutorialHighlight == TutorialHighlightTarget.QUICK_OFFICE_GRANTS) {
                TutorialHighlightTarget.NONE
            } else {
                current.activeTutorialHighlight
            },
            tutorialCardExpanded = if (updatedCareer?.tutorialStep != career?.tutorialStep) true else current.tutorialCardExpanded
        )
    }

    fun setTutorialCardExpanded(expanded: Boolean) {
        _uiState.value = _uiState.value.copy(tutorialCardExpanded = expanded)
    }

    fun toggleTutorialChecklist() {
        val current = _uiState.value
        _uiState.value = current.copy(
            tutorialChecklistExpanded = !current.tutorialChecklistExpanded,
            tutorialCardExpanded = true
        )
    }

    fun setTutorialHighlight(target: TutorialHighlightTarget) {
        _uiState.value = _uiState.value.copy(activeTutorialHighlight = target)
    }

    fun jumpToTutorialStep(targetStep: Int) {
        val current = _uiState.value
        val career = current.career ?: return
        val clamped = targetStep.coerceIn(0, 6)
        val updatedCareer = career.copy(tutorialStep = clamped, tutorialCompleted = false)
        val highlight = defaultTutorialHighlightFor(updatedCareer)
        _uiState.value = current.copy(
            career = updatedCareer,
            tutorialCardExpanded = true,
            tutorialChecklistExpanded = false,
            activeTutorialHighlight = highlight
        )
    }

    fun selectTechSubTab(subTabIndex: Int) {
        val current = _uiState.value
        if (current.career?.activeProject != null) {
            _uiState.value = current.copy(
                selectedTab = MainTab.STUDIO,
                toastMessage = s.focusModeLockedToast
            )
            return
        }
        _uiState.value = current.copy(
            selectedTab = MainTab.TECH,
            techSubTabIndex = subTabIndex.coerceIn(0, 3)
        )
    }

    fun openRoomInspector(roomType: RoomType?) {
        _uiState.value = _uiState.value.copy(selectedRoomForSheet = roomType)
    }

    fun openCreateGameWizard(sequelOf: ReleasedGame? = null) {
        _uiState.value = _uiState.value.copy(
            showCreateGameWizard = true,
            sequelSourceGame = sequelOf,
            activeTutorialHighlight = TutorialHighlightTarget.NONE
        )
    }

    fun closeCreateGameWizard() {
        _uiState.value = _uiState.value.copy(
            showCreateGameWizard = false,
            sequelSourceGame = null
        )
    }

    fun clearToast() {
        _uiState.value = _uiState.value.copy(toastMessage = null)
    }

    fun dismissMilestoneUnlockBanner() {
        _uiState.value = _uiState.value.copy(recentMilestoneUnlockStage = null)
    }

    private fun showToast(msg: String) {
        _uiState.value = _uiState.value.copy(toastMessage = msg)
    }

    private fun defaultTutorialHighlightFor(career: StudioCareerState): TutorialHighlightTarget {
        if (career.tutorialCompleted) return TutorialHighlightTarget.NONE
        return when (career.tutorialStep) {
            0 -> TutorialHighlightTarget.SPEED_CONTROLS
            1 -> TutorialHighlightTarget.QUICK_NEW_GAME
            2 -> if (career.activeProject?.phase == GamePhase.POLISH) {
                TutorialHighlightTarget.SHIP_GAME
            } else {
                TutorialHighlightTarget.SPEED_CONTROLS
            }
            3 -> TutorialHighlightTarget.QUICK_HIRE_STAFF
            4 -> TutorialHighlightTarget.MARKET_TAB
            5 -> TutorialHighlightTarget.QUICK_OFFICE_GRANTS
            6 -> TutorialHighlightTarget.TURCORN_BUTTON
            else -> TutorialHighlightTarget.NONE
        }
    }

    private fun autoAdvanceTutorialIfNeeded(career: StudioCareerState): StudioCareerState {
        if (career.tutorialCompleted) return career
        val stateSnap = _uiState.value
        val nextStep = when (career.tutorialStep) {
            1 -> if (career.activeProject != null || career.releasedGames.isNotEmpty()) 2 else 1
            2 -> if (career.releasedGames.isNotEmpty() && career.pendingEvent !is PendingModalEvent.ReviewReveal) 3 else 2
            3 -> if (career.staff.size > 1 || career.staff.any { it.unlockedSkillIds.isNotEmpty() || it.level > 2 }) 4 else 3
            4 -> if (stateSnap.visitedMarketInTutorial || career.activeContract != null || career.streamsHostedCount > 0 || career.unlockedTopics.size > GameCatalogs.starterTopics.size) 5 else 4
            5 -> if (stateSnap.visitedOfficeGrantsInTutorial || career.totalGrantsClaimedTryKurus > 0L || career.officeStage.stageIndex > 1 || career.unlockedTopics.size > GameCatalogs.starterTopics.size) 6 else 5
            else -> career.tutorialStep
        }
        return if (nextStep != career.tutorialStep) career.copy(tutorialStep = nextStep) else career
    }

    fun advanceTutorialStep() {
        val current = _uiState.value.career ?: return
        if (current.tutorialCompleted) return
        if (current.tutorialStep >= 6) {
            val graduated = SimulationEngine.awardTutorialGraduation(current, activeLanguage)
            _uiState.value = _uiState.value.copy(
                career = graduated,
                speed = if (_uiState.value.speed == GameSpeed.PAUSED) GameSpeed.NORMAL else _uiState.value.speed,
                activeTutorialHighlight = TutorialHighlightTarget.NONE,
                tutorialChecklistExpanded = false,
                toastMessage = s.toastTutorialGraduated
            )
            syncCareerToCloud(showToast = false)
            return
        }
        val next = (current.tutorialStep + 1).coerceAtMost(6)
        val updated = current.copy(tutorialStep = next)
        val autoResumedSpeed = if (current.tutorialStep == 0 && _uiState.value.speed == GameSpeed.PAUSED) {
            GameSpeed.NORMAL
        } else {
            _uiState.value.speed
        }
        _uiState.value = _uiState.value.copy(
            career = updated,
            speed = autoResumedSpeed,
            tutorialCardExpanded = true,
            activeTutorialHighlight = defaultTutorialHighlightFor(updated)
        )
    }

    fun skipTutorial() {
        val current = _uiState.value.career ?: return
        _uiState.value = _uiState.value.copy(
            career = current.copy(tutorialStep = 7, tutorialCompleted = true),
            activeTutorialHighlight = TutorialHighlightTarget.NONE,
            tutorialChecklistExpanded = false,
            speed = if (_uiState.value.speed == GameSpeed.PAUSED) GameSpeed.NORMAL else _uiState.value.speed
        )
        syncCareerToCloud(showToast = false)
    }

    fun restartTutorial() {
        val current = _uiState.value.career ?: return
        val restarted = current.copy(tutorialStep = 0, tutorialCompleted = false)
        _uiState.value = _uiState.value.copy(
            career = restarted,
            selectedTab = MainTab.STUDIO,
            showToolsHubSheet = false,
            tutorialCardExpanded = true,
            tutorialChecklistExpanded = false,
            visitedMarketInTutorial = false,
            visitedOfficeGrantsInTutorial = false,
            activeTutorialHighlight = defaultTutorialHighlightFor(restarted)
        )
    }

    private fun applyCareerMutation(
        successToast: String? = null,
        saveAfter: Boolean = false,
        block: (StudioCareerState) -> Result<StudioCareerState>
    ) {
        val current = _uiState.value.career ?: return
        block(current).onSuccess { rawUpdated ->
            val tutorialUpdated = autoAdvanceTutorialIfNeeded(rawUpdated)
            val (evaluated, unlockedStage) = SimulationEngine.evaluateProgressionStage(tutorialUpdated, activeLanguage)
            val resumeIfNeeded = if (evaluated.activeProject != null && _uiState.value.speed == GameSpeed.PAUSED) {
                GameSpeed.NORMAL
            } else {
                _uiState.value.speed
            }
            val tutorialStepChanged = evaluated.tutorialStep != current.tutorialStep
            _uiState.value = _uiState.value.copy(
                career = evaluated,
                speed = resumeIfNeeded,
                toastMessage = successToast ?: _uiState.value.toastMessage,
                recentMilestoneUnlockStage = unlockedStage ?: _uiState.value.recentMilestoneUnlockStage,
                tutorialCardExpanded = if (tutorialStepChanged) true else _uiState.value.tutorialCardExpanded,
                activeTutorialHighlight = if (tutorialStepChanged) defaultTutorialHighlightFor(evaluated) else _uiState.value.activeTutorialHighlight
            )
            if (saveAfter || unlockedStage != null) syncCareerToCloud(showToast = false)
        }.onFailure { err ->
            showToast(err.message ?: s.statusSyncOffline)
        }
    }

    fun setFullDevScreenVisible(visible: Boolean) {
        val current = _uiState.value
        val hasProject = current.career?.activeProject != null
        _uiState.value = current.copy(
            showFullDevScreen = visible && hasProject,
            showPreLaunchPackaging = if (!visible) false else current.showPreLaunchPackaging
        )
    }

    fun openPreLaunchPackaging() {
        val current = _uiState.value
        if (current.career?.activeProject == null) return
        _uiState.value = current.copy(showPreLaunchPackaging = true)
    }

    fun closePreLaunchPackaging() {
        _uiState.value = _uiState.value.copy(showPreLaunchPackaging = false)
    }

    fun addFeaturePackToActiveProject(featureId: String) {
        val pack = GameCatalogs.featurePackById(featureId)
        val packLabel = pack?.let { if (activeLanguage == AppLanguage.TR) it.nameTr else it.nameEn } ?: ""
        val toast = if (activeLanguage == AppLanguage.TR) {
            "Özellik Eklendi: $packLabel!"
        } else {
            "Feature Added: $packLabel!"
        }
        applyCareerMutation(toast, saveAfter = true) { state ->
            SimulationEngine.addFeaturePackToActiveProject(state, featureId, activeLanguage)
        }
    }

    fun squashActiveProjectBug() {
        val current = _uiState.value.career ?: return
        val proj = current.activeProject ?: return
        if (proj.phase != GamePhase.POLISH || proj.bugCount <= 0) return
        val updated = SimulationEngine.squashActiveProjectBug(current)
        val afterBugs = updated.activeProject?.bugCount ?: 0
        val reachedZero = proj.bugCount > 0 && afterBugs == 0
        _uiState.value = _uiState.value.copy(
            career = updated,
            speed = if (reachedZero) GameSpeed.PAUSED else _uiState.value.speed,
            toastMessage = if (reachedZero) s.qaZeroBugsReadyToast else _uiState.value.toastMessage
        )
    }

    fun startNewGameProject(
        title: String,
        genre: GameGenre,
        topic: String,
        audience: TargetAudience,
        size: GameSize,
        platformIds: List<String>,
        engineId: String?,
        sliders: PhaseSliders,
        sequelOfGameId: String?,
        secondaryGenre: GameGenre? = null,
        mmoMode: Boolean = false,
        selectedFeatureIds: List<String> = emptyList(),
        monetizationModel: MonetizationModel = MonetizationModel.PREMIUM,
        regionalPricingMode: RegionalPricingMode = RegionalPricingMode.BALANCED,
        turkishSupport: Boolean = true
    ) {
        val cleanTitle = SecurityGuardEngine.sanitizeUserText(title, "Untitled Project", 48)
        applyCareerMutation("$cleanTitle — ${s.toastDevStarted}", saveAfter = true) { state ->
            SimulationEngine.startNewGameProject(
                state = state,
                title = cleanTitle,
                genre = genre,
                topic = topic,
                audience = audience,
                size = size,
                platformIds = platformIds,
                engineId = engineId,
                sliders = sliders,
                sequelOfGameId = sequelOfGameId,
                lang = activeLanguage,
                secondaryGenre = secondaryGenre,
                mmoMode = mmoMode,
                selectedFeatureIds = selectedFeatureIds,
                monetizationModel = monetizationModel,
                regionalPricingMode = regionalPricingMode,
                turkishSupport = turkishSupport
            )
        }
        if (_uiState.value.career?.activeProject != null) {
            _uiState.value = _uiState.value.copy(
                selectedTab = MainTab.STUDIO,
                showCreateGameWizard = false,
                showFullDevScreen = true,
                showPreLaunchPackaging = false,
                latestDevBurst = null,
                sequelSourceGame = null
            )
        }
    }

    fun convertCurrency(tryToUsd: Boolean, amountMinorUnits: Long) {
        val toast = if (activeLanguage == AppLanguage.TR) {
            if (tryToUsd) "TL → USD döviz çevrimi tamamlandı" else "USD → TL döviz çevrimi tamamlandı"
        } else {
            if (tryToUsd) "Converted TRY to USD" else "Converted USD to TRY"
        }
        applyCareerMutation(toast, saveAfter = true) { state ->
            SimulationEngine.exchangeCurrency(state, tryToUsd, amountMinorUnits, activeLanguage)
        }
    }

    fun cancelActiveProject() {
        val current = _uiState.value.career ?: return
        if (current.activeProject == null) return
        val updated = SimulationEngine.cancelActiveProject(current, activeLanguage)
        _uiState.value = _uiState.value.copy(
            career = updated,
            showFullDevScreen = false,
            showPreLaunchPackaging = false,
            latestDevBurst = null,
            toastMessage = s.toastProjectCancelled
        )
        syncCareerToCloud(showToast = false)
    }

    fun updateActiveSliders(sliders: PhaseSliders) {
        val current = _uiState.value.career ?: return
        val proj = current.activeProject ?: return
        _uiState.value = _uiState.value.copy(
            career = current.copy(activeProject = proj.copy(sliders = sliders))
        )
    }

    fun resolvePhaseFocus(sliders: PhaseSliders, assignments: PhaseStaffAssignments? = null) {
        val current = _uiState.value.career ?: return
        if (current.pendingEvent !is PendingModalEvent.PhaseFocusPrompt) return
        val updated = SimulationEngine.resolvePhaseFocus(current, sliders, assignments)
        val resumeSpeed = if (_uiState.value.speed == GameSpeed.PAUSED) GameSpeed.NORMAL else _uiState.value.speed
        _uiState.value = _uiState.value.copy(
            career = updated,
            speed = resumeSpeed
        )
    }

    fun shipActiveGame(packaging: LaunchPackagingConfig? = null) {
        val current = _uiState.value.career ?: return
        SimulationEngine.shipActiveGame(current, activeLanguage, packaging).onSuccess { rawUpdated ->
            val tutorialUpdated = autoAdvanceTutorialIfNeeded(rawUpdated)
            val (updated, unlockedStage) = SimulationEngine.evaluateProgressionStage(tutorialUpdated, activeLanguage)
            _uiState.value = _uiState.value.copy(
                career = updated,
                showFullDevScreen = false,
                showPreLaunchPackaging = false,
                latestDevBurst = null,
                recentMilestoneUnlockStage = unlockedStage ?: _uiState.value.recentMilestoneUnlockStage
            )
            val shipped = updated.releasedGames.firstOrNull()
            val hofCandidate = shipped?.takeIf { it.reviewScore >= 7.5 }
            syncCareerToCloud(
                showToast = false,
                hallOfFameGame = hofCandidate
            )
        }.onFailure { err ->
            showToast(err.message ?: s.statusSyncOffline)
        }
    }

    fun dismissReviewReveal() {
        val current = _uiState.value.career ?: return
        if (current.pendingEvent is PendingModalEvent.ReviewReveal) {
            val cleared = current.copy(pendingEvent = null)
            val tutorialUpdated = autoAdvanceTutorialIfNeeded(cleared)
            _uiState.value = _uiState.value.copy(
                career = tutorialUpdated,
                speed = if (_uiState.value.speed == GameSpeed.PAUSED) GameSpeed.NORMAL else _uiState.value.speed
            )
        }
    }

    fun releasePostLaunchUpdate(gameId: String, isDlc: Boolean) {
        applyCareerMutation(if (isDlc) s.toastDlcLaunched else s.toastPatchReleased, saveAfter = true) {
            SimulationEngine.releasePostLaunchUpdate(it, gameId, isDlc, activeLanguage)
        }
    }

    fun unlockOrUpgradeRoom(roomType: RoomType) {
        applyCareerMutation(s.toastRoomUpdated, saveAfter = true) {
            SimulationEngine.unlockOrUpgradeRoom(it, roomType, activeLanguage)
        }
    }

    fun buyRoomPerk(perkId: String) {
        applyCareerMutation(s.toastPerkInstalled, saveAfter = true) {
            SimulationEngine.buyRoomPerk(it, perkId, activeLanguage)
        }
    }

    fun upgradeStudioTier() {
        applyCareerMutation(s.toastHqUpgraded, saveAfter = true) {
            SimulationEngine.upgradeStudioTier(it, activeLanguage)
        }
    }

    fun hireCandidate(candidateId: String) {
        applyCareerMutation(s.toastDevHired, saveAfter = true) {
            SimulationEngine.hireCandidate(it, candidateId, activeLanguage)
        }
    }

    fun scoutCandidates(preferredRole: StaffRole?) {
        applyCareerMutation(s.toastScoutDone) {
            SimulationEngine.scoutCandidates(it, preferredRole, activeLanguage)
        }
    }

    fun payStaffBonus(staffId: String) {
        applyCareerMutation(s.toastBonusPaid) {
            SimulationEngine.payStaffBonus(it, staffId, activeLanguage)
        }
    }

    fun dismissStaff(staffId: String) {
        applyCareerMutation(s.toastStaffDismissed, saveAfter = true) {
            SimulationEngine.dismissStaff(it, staffId, activeLanguage)
        }
    }

    fun trainStaff(staffId: String, courseId: String) {
        applyCareerMutation(s.toastTrainingDone) {
            SimulationEngine.trainStaff(it, staffId, courseId, activeLanguage)
        }
    }

    fun unlockStaffSkill(staffId: String, skillId: String) {
        applyCareerMutation(s.toastSkillUnlocked, saveAfter = true) {
            SimulationEngine.unlockStaffSkill(it, staffId, skillId, activeLanguage)
        }
    }

    fun grantStaffCertificate(staffId: String, certId: String) {
        applyCareerMutation(s.toastCertEarned, saveAfter = true) {
            SimulationEngine.grantStaffCertificate(it, staffId, certId, activeLanguage)
        }
    }

    fun hostTeamCoffeeBreak() {
        applyCareerMutation(s.toastCoffeeDone) {
            SimulationEngine.hostTeamCoffeeBreak(it, activeLanguage)
        }
    }

    fun researchNode(nodeId: String) {
        applyCareerMutation(s.toastTechUnlocked, saveAfter = true) {
            SimulationEngine.researchNode(it, nodeId, activeLanguage)
        }
    }

    fun researchTopic(topicKey: String) {
        applyCareerMutation(s.toastTopicUnlocked, saveAfter = true) {
            SimulationEngine.researchTopic(it, topicKey, activeLanguage)
        }
    }

    fun createCustomEngine(name: String, featureIds: List<String>, licenseOut: Boolean) {
        applyCareerMutation("$name — ${s.toastEngineBuilt}", saveAfter = true) {
            SimulationEngine.createCustomEngine(it, name, featureIds, licenseOut, activeLanguage)
        }
    }

    fun toggleEngineLicensing(engineId: String) {
        val current = _uiState.value.career ?: return
        _uiState.value = _uiState.value.copy(
            career = SimulationEngine.toggleEngineLicensing(current, engineId),
            toastMessage = s.toastLicenseUpdated
        )
    }

    fun placeFurniture(type: FurnitureType, gridX: Int, gridY: Int) {
        applyCareerMutation(s.toastFurniturePlaced, saveAfter = true) {
            SimulationEngine.placeFurniture(it, type, gridX, gridY, activeLanguage)
        }
    }

    fun removeFurniture(gridX: Int, gridY: Int) {
        applyCareerMutation(s.toastFurnitureRemoved, saveAfter = true) {
            SimulationEngine.removeFurniture(it, gridX, gridY, activeLanguage)
        }
    }

    fun selectOrBuyDecorTheme(theme: StudioDecorTheme) {
        applyCareerMutation(s.toastDecorApplied, saveAfter = true) {
            SimulationEngine.selectOrBuyDecorTheme(it, theme, activeLanguage)
        }
    }

    fun launchMarketingCampaign(campaignId: String, targetReleasedGameId: String? = null) {
        applyCareerMutation(s.toastCampaignLive) {
            SimulationEngine.launchMarketingCampaign(it, campaignId, targetReleasedGameId, activeLanguage)
        }
    }

    fun designAndLaunchConsole(
        name: String,
        formFactor: ConsoleFormFactor,
        cpu: Int,
        gpu: Int,
        storage: Int,
        innovation: Int,
        retailPrice: Long,
        shellColorHex: Long,
        accentColorHex: Long,
        mediaFormat: ConsoleMediaFormat
    ) {
        applyCareerMutation("$name — ${s.toastConsoleLaunched}", saveAfter = true) {
            SimulationEngine.designAndLaunchConsole(
                state = it,
                name = name,
                formFactor = formFactor,
                cpu = cpu,
                gpu = gpu,
                storage = storage,
                innovation = innovation,
                retailPrice = retailPrice,
                shellColorHex = shellColorHex,
                accentColorHex = accentColorHex,
                mediaFormat = mediaFormat,
                lang = activeLanguage
            )
        }
    }

    fun adjustConsolePrice(consoleId: String, priceDelta: Long) {
        val current = _uiState.value.career ?: return
        _uiState.value = _uiState.value.copy(
            career = SimulationEngine.adjustConsolePrice(current, consoleId, priceDelta),
            toastMessage = s.toastConsoleUpdated
        )
    }

    fun toggleConsoleProduction(consoleId: String) {
        val current = _uiState.value.career ?: return
        _uiState.value = _uiState.value.copy(
            career = SimulationEngine.toggleConsoleProduction(current, consoleId),
            toastMessage = s.toastConsoleUpdated
        )
    }

    fun resolvePixelCon(boothTier: Int) {
        applyCareerMutation(
            if (boothTier > 0) s.toastExpoHit else s.toastExpoSkipped,
            saveAfter = true
        ) {
            SimulationEngine.resolvePixelCon(it, boothTier, activeLanguage)
        }
    }

    fun resolveAwardsCeremony(attendConventionBooth: Boolean = false) {
        val current = _uiState.value.career ?: return
        val event = current.pendingEvent as? PendingModalEvent.GoldenAwardsCeremony ?: return
        val updated = SimulationEngine.resolveAwardsCeremony(current, attendConventionBooth, activeLanguage)
        val toast = when {
            attendConventionBooth -> s.toastGalaBoothHit
            event.wonAwards.isNotEmpty() -> s.toastTrophiesClaimed
            else -> s.toastNextYear
        }
        _uiState.value = _uiState.value.copy(
            career = updated,
            toastMessage = toast
        )
        val topAward = event.wonAwards.firstOrNull()
        val awardGame = topAward?.let { award ->
            updated.releasedGames.firstOrNull { it.title == award.winningGameTitle }
        }
        syncCareerToCloud(
            showToast = false,
            hallOfFameGame = awardGame,
            hallOfFameAwardTitle = topAward?.category
        )
    }

    fun resolveRandomEvent(choiceIndex: Int) {
        applyCareerMutation(s.toastRandomEventResolved, saveAfter = false) {
            SimulationEngine.resolveRandomEvent(it, choiceIndex, activeLanguage)
        }
    }

    fun signPublishingContract(contractId: String) {
        applyCareerMutation(s.toastContractSigned, saveAfter = true) {
            SimulationEngine.signPublishingContract(it, contractId, activeLanguage)
        }
    }

    fun cancelPublishingContract() {
        applyCareerMutation(s.toastContractCancelled, saveAfter = true) {
            SimulationEngine.cancelPublishingContract(it, activeLanguage)
        }
    }

    fun refreshPublishingContracts() {
        val current = _uiState.value.career ?: return
        _uiState.value = _uiState.value.copy(
            career = SimulationEngine.refreshPublishingContracts(current, activeLanguage),
            toastMessage = s.toastContractsRefreshed
        )
    }

    fun takeBusinessLoan(offerId: String) {
        applyCareerMutation(s.toastLoanApproved, saveAfter = true) {
            SimulationEngine.takeBusinessLoan(it, offerId, activeLanguage)
        }
    }

    fun repayLoanEarly(loanId: String, partialAmount: Long? = null) {
        applyCareerMutation(s.toastLoanRepaid, saveAfter = true) {
            SimulationEngine.repayLoanEarly(it, loanId, partialAmount, activeLanguage)
        }
    }

    fun investInVenture(fundId: String) {
        applyCareerMutation(s.toastVcInvested, saveAfter = true) {
            SimulationEngine.investInVenture(it, fundId, activeLanguage)
        }
    }

    fun liquidateVenture(investmentId: String) {
        applyCareerMutation(s.toastVcLiquidated, saveAfter = true) {
            SimulationEngine.liquidateVenture(it, investmentId, activeLanguage)
        }
    }

    fun hostCommunityStream(streamType: CommunityStreamType) {
        applyCareerMutation(s.toastStreamHosted, saveAfter = true) {
            SimulationEngine.hostCommunityStream(it, streamType, activeLanguage)
        }
    }

    fun respondToFanFeedback(feedbackId: String, withCommunityGift: Boolean) {
        val toast = if (withCommunityGift) s.toastFeedbackGiftReplied else s.toastFeedbackReplied
        applyCareerMutation(toast, saveAfter = false) {
            SimulationEngine.respondToFanFeedback(it, feedbackId, withCommunityGift, activeLanguage)
        }
    }

    fun toggleAutoReassignStaff(enabled: Boolean) {
        val current = _uiState.value.career ?: return
        val updated = SimulationEngine.toggleAutoReassignStaff(current, enabled, activeLanguage)
        _uiState.value = _uiState.value.copy(
            career = updated,
            toastMessage = if (enabled) s.toastAutoStaffOn else s.toastAutoStaffOff
        )
        syncCareerToCloud(showToast = false)
    }

    fun selectFloorPalette(palette: StudioFloorPalette) {
        val current = _uiState.value.career ?: return
        if (!EcosystemRdEngine.isPaletteUnlocked(current, palette)) {
            val msg = if (palette.requiredAchievements > 0) {
                if (activeLanguage == AppLanguage.TR) {
                    "Bu ofis teması için ${palette.requiredAchievements} kültürel başarım açmalısın!"
                } else {
                    "Unlock ${palette.requiredAchievements} cultural achievements to use this theme!"
                }
            } else {
                s.stage2LockBadge
            }
            showToast(msg)
            return
        }
        val updated = SimulationEngine.selectFloorPalette(current, palette, activeLanguage)
        _uiState.value = _uiState.value.copy(
            career = updated,
            toastMessage = s.toastPaletteApplied
        )
        syncCareerToCloud(showToast = false)
    }

    fun claimDailyMission(missionId: String) {
        applyCareerMutation(s.toastDailyMissionClaimed, saveAfter = true) {
            SimulationEngine.claimDailyMission(it, missionId, activeLanguage)
        }
    }

    fun claimDailyStreakBonus() {
        val trustedTime = trustedClock.currentTrustedTime()
        applyCareerMutation(s.toastDailyStreakClaimed, saveAfter = true) {
            val safeDateKey = SecurityGuardEngine.resolveMonotonicDateKey(it.dailyMissionDateKey, trustedTime)
            SimulationEngine.claimDailyStreakBonus(it, safeDateKey, activeLanguage)
        }
    }

    fun collectFloorOrb(orb: FloorOrb) {
        val snapshot = _uiState.value
        val current = snapshot.career ?: return
        // Anti-replay lock: only collect orbs that are genuinely active on the studio floor
        if (snapshot.floorOrbs.none { it.id == orb.id }) return
        val updated = SimulationEngine.collectFloorOrb(current, orb)
        _uiState.value = snapshot.copy(
            career = updated,
            floorOrbs = snapshot.floorOrbs.filterNot { it.id == orb.id }
        )
    }

    fun acceptFreelanceGig(gigId: String) {
        applyCareerMutation(s.toastFreelanceStarted, saveAfter = false) {
            SimulationEngine.acceptFreelanceGig(it, gigId, activeLanguage)
        }
    }

    fun cancelFreelanceGig() {
        val current = _uiState.value.career ?: return
        if (current.activeFreelanceGig == null) return
        _uiState.value = _uiState.value.copy(
            career = SimulationEngine.cancelFreelanceGig(current, activeLanguage),
            toastMessage = s.toastFreelanceCancelled
        )
    }

    fun launchMmoExpansion(gameId: String) {
        applyCareerMutation(s.toastMmoExpansion, saveAfter = true) {
            SimulationEngine.launchMmoExpansion(it, gameId, activeLanguage)
        }
    }

    fun shutdownMmoServer(gameId: String) {
        val current = _uiState.value.career ?: return
        _uiState.value = _uiState.value.copy(
            career = SimulationEngine.shutdownMmoServer(current, gameId, activeLanguage),
            toastMessage = s.toastMmoShutdown
        )
        syncCareerToCloud(showToast = false)
    }

    fun purchasePlatformLicense(platformId: String) {
        applyCareerMutation(s.toastLicenseBought, saveAfter = true) {
            SimulationEngine.purchasePlatformLicense(it, platformId, activeLanguage)
        }
    }

    fun dismissHardwareEraAnnouncement() {
        val current = _uiState.value.career ?: return
        _uiState.value = _uiState.value.copy(
            career = SimulationEngine.dismissHardwareEraAnnouncement(current)
        )
    }

    fun resolveBankruptcyBailout() {
        applyCareerMutation(s.bailoutLoanCta, saveAfter = true) {
            SimulationEngine.resolveBankruptcyBailout(it, activeLanguage)
        }
    }

    fun declareBankruptcy() {
        val current = _uiState.value.career ?: return
        val updated = SimulationEngine.declareBankruptcy(current, activeLanguage)
        _uiState.value = _uiState.value.copy(
            career = updated,
            speed = GameSpeed.PAUSED,
            toastMessage = s.declareBankruptcyCta
        )
        syncCareerToCloud(showToast = false)
    }

    fun resolveCareerRetirement(continueEndless: Boolean) {
        val current = _uiState.value.career ?: return
        val updated = SimulationEngine.resolveCareerRetirement(current, continueEndless, activeLanguage)
        val bestGame = updated.releasedGames.maxByOrNull { it.reviewScore }
        val report = current.pendingEvent as? PendingModalEvent.CareerRetirementReport
        val awardLabel = if (bestGame != null) {
            if (activeLanguage == AppLanguage.TR) {
                "30. Yıl Kariyer Efsanesi (${report?.grade ?: "A"})"
            } else {
                "30-Year Career Legend (${report?.grade ?: "A"})"
            }
        } else null

        _uiState.value = _uiState.value.copy(
            career = updated,
            toastMessage = if (continueEndless) s.retirementContinueEndlessCta else null
        )
        syncCareerToCloud(
            showToast = false,
            hallOfFameGame = bestGame,
            hallOfFameAwardTitle = awardLabel
        )
        if (!continueEndless) {
            exitToSlotHub(skipFinalSync = true)
        }
    }

    fun addLiveOpsServer(gameId: String) {
        val msg = if (activeLanguage == AppLanguage.TR) "Yeni sunucu kümesi eklendi!" else "Added new server cluster!"
        applyCareerMutation(msg, saveAfter = true) {
            LiveOpsDecisionEngine.addServerCapacity(it, gameId, activeLanguage)
        }
    }

    fun releaseLiveOpsPatch(gameId: String) {
        val msg = if (activeLanguage == AppLanguage.TR) "Canlı yama yayınlandı!" else "Live patch deployed!"
        applyCareerMutation(msg, saveAfter = true) {
            LiveOpsDecisionEngine.releaseLiveOpsPatch(it, gameId, activeLanguage)
        }
    }

    fun launchLiveOpsEvent(gameId: String) {
        val msg = if (activeLanguage == AppLanguage.TR) "Canlı sezon etkinliği başladı!" else "Seasonal live event launched!"
        applyCareerMutation(msg, saveAfter = true) {
            LiveOpsDecisionEngine.launchLiveOpsEvent(it, gameId, activeLanguage)
        }
    }

    fun sunsetLiveOpsGame(gameId: String) {
        val msg = if (activeLanguage == AppLanguage.TR) "Canlı sunucular kapatıldı." else "Live servers retired."
        applyCareerMutation(msg, saveAfter = true) {
            LiveOpsDecisionEngine.sunsetLiveOpsGame(it, gameId, activeLanguage)
        }
    }

    fun resolveProducerDecision(chooseRight: Boolean) {
        val current = _uiState.value.career ?: return
        val updated = LiveOpsDecisionEngine.resolveProducerDecision(current, chooseRight, activeLanguage)
        _uiState.value = _uiState.value.copy(
            career = updated,
            toastMessage = if (activeLanguage == AppLanguage.TR) "Karar kaydedildi (4 hafta sonra yankılanacak)." else "Decision logged (consequence in 4 weeks)."
        )
        syncCareerToCloud(showToast = false)
    }

    fun drawProducerDecisionCardNow() {
        val current = _uiState.value.career ?: return
        if (current.pendingEvent != null) return
        val card = LiveOpsDecisionEngine.pickNextDecisionCard(current) ?: return
        _uiState.value = _uiState.value.copy(
            career = current.copy(
                pendingEvent = card,
                lastDecisionCardWeek = LiveOpsDecisionEngine.totalCareerWeek(current)
            )
        )
    }

    fun claimOfflineLiveOpsIncome() {
        val current = _uiState.value.career ?: return
        val evt = current.pendingEvent as? PendingModalEvent.OfflineLiveOpsIncome ?: return
        val trustedTime = trustedClock.currentTrustedTime()
        val updated = LiveOpsDecisionEngine.claimOfflineIncome(current, evt.report, trustedTime.epochSec)
        _uiState.value = _uiState.value.copy(
            career = updated,
            speed = GameSpeed.NORMAL,
            toastMessage = if (activeLanguage == AppLanguage.TR) "Çevrimdışı canlı gelir kasaya aktarıldı!" else "Offline Live-Ops income claimed!"
        )
        syncCareerToCloud(showToast = false)
    }

    fun completeMiniQaSprint(bugsSquashed: Int, serversBalanced: Int) {
        val current = _uiState.value.career ?: return
        val updated = LiveOpsDecisionEngine.applyMiniQaSprintResult(current, bugsSquashed, serversBalanced, activeLanguage)
        _uiState.value = _uiState.value.copy(
            career = updated,
            toastMessage = if (activeLanguage == AppLanguage.TR) {
                "Mini QA Sprint tamamlandı (-$bugsSquashed hata, +${serversBalanced * 3}% stabilite)!"
            } else {
                "Mini QA Sprint complete (-$bugsSquashed bugs, +${serversBalanced * 3}% stability)!"
            }
        )
        syncCareerToCloud(showToast = false)
    }

    fun upgradeOfficeStage() {
        val current = _uiState.value.career ?: return
        StudioGrowthEngine.upgradeOfficeStage(current, activeLanguage)
            .onSuccess { updated ->
                val officeLabel = if (activeLanguage == AppLanguage.TR) updated.officeStage.nameTr else updated.officeStage.nameEn
                _uiState.value = _uiState.value.copy(
                    career = updated,
                    toastMessage = if (activeLanguage == AppLanguage.TR) {
                        "Yeni ofise taşındınız: $officeLabel!"
                    } else {
                        "Moved to new office: $officeLabel!"
                    }
                )
                syncCareerToCloud(showToast = false)
            }
            .onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    toastMessage = err.message ?: if (activeLanguage == AppLanguage.TR) {
                        "Ofis yükseltmesi için TL kasası yetersiz."
                    } else {
                        "Not enough TRY funds for next office stage."
                    }
                )
            }
    }

    fun claimStudioGrant(grantId: String) {
        val current = _uiState.value.career ?: return
        StudioGrowthEngine.claimGrantProgram(current, grantId, activeLanguage)
            .onSuccess { updated ->
                val program = StudioGrowthEngine.grantPrograms.firstOrNull { it.id == grantId }
                val grantName = if (activeLanguage == AppLanguage.TR) {
                    program?.nameTr ?: "Teşvik"
                } else {
                    program?.nameEn ?: "Grant"
                }
                _uiState.value = _uiState.value.copy(
                    career = updated,
                    toastMessage = if (activeLanguage == AppLanguage.TR) {
                        "$grantName onaylandı ve kasaya aktarıldı!"
                    } else {
                        "$grantName approved and credited!"
                    }
                )
                syncCareerToCloud(showToast = false)
            }
            .onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    toastMessage = err.message ?: if (activeLanguage == AppLanguage.TR) {
                        "Teşvik şartı henüz sağlanmadı veya bekleme süresi dolmadı."
                    } else {
                        "Grant requirements not met or cooldown active."
                    }
                )
            }
    }

    fun triggerOfficeTreat(treat: OfficeTreatType) {
        val current = _uiState.value.career ?: return
        StudioGrowthEngine.triggerOfficeTreat(current, treat, activeLanguage)
            .onSuccess { updated ->
                val treatName = if (activeLanguage == AppLanguage.TR) treat.titleTr else treat.titleEn
                _uiState.value = _uiState.value.copy(
                    career = updated,
                    toastMessage = if (activeLanguage == AppLanguage.TR) {
                        "$treatName dağıtıldı! Moral %${updated.teamMoraleLevel}."
                    } else {
                        "$treatName served! Morale ${updated.teamMoraleLevel}%."
                    }
                )
                syncCareerToCloud(showToast = false)
            }
            .onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    toastMessage = err.message ?: if (activeLanguage == AppLanguage.TR) {
                        "Bu ikram için yeterli TL kasası yok."
                    } else {
                        "Insufficient TRY cash for this office treat."
                    }
                )
            }
    }

    fun researchCulturalNode(nodeId: String) {
        val node = EcosystemRdEngine.culturalResearchNodes().firstOrNull { it.id == nodeId }
        val title = node?.name ?: if (activeLanguage == AppLanguage.TR) "Ar-Ge" else "R&D"
        val badge = EcosystemRdEngine.shortBonusBadge(nodeId, activeLanguage == AppLanguage.TR)
        val toast = if (activeLanguage == AppLanguage.TR) "$title açıldı ($badge)!" else "$title unlocked ($badge)!"
        applyCareerMutation(toast, saveAfter = true) {
            EcosystemRdEngine.researchCulturalNode(it, nodeId, activeLanguage)
        }
    }

    fun hostEsportsTournament(gameId: String) {
        val toast = if (activeLanguage == AppLanguage.TR) {
            "Ulusal E-Spor Turnuvası düzenlendi! +%28 DAU & +650 Hayran!"
        } else {
            "Esports Championship hosted! +28% DAU & +650 Fans!"
        }
        applyCareerMutation(toast, saveAfter = true) {
            EcosystemRdEngine.hostEsportsTournament(it, gameId, activeLanguage)
        }
    }

    fun launchStreamerDrop(targetGameId: String?) {
        val toast = if (activeLanguage == AppLanguage.TR) {
            if (targetGameId != null) "Yayıncı Drop haftası başladı! +%18 DAU!" else "Yayıncı Drop ön gösterimi yayında! +16 Hype!"
        } else {
            if (targetGameId != null) "Streamer Drops live! +18% DAU!" else "Streamer Drop preview live! +16 Hype!"
        }
        applyCareerMutation(toast, saveAfter = true) {
            EcosystemRdEngine.launchStreamerDrop(it, targetGameId, activeLanguage)
        }
    }

    fun signBulutPasDeal(gameId: String) {
        val toast = if (activeLanguage == AppLanguage.TR) {
            "BulutPas abonelik anlaşması imzalandı! Peşin USD kasaya aktarıldı!"
        } else {
            "BulutPas subscription deal signed! Upfront USD credited!"
        }
        applyCareerMutation(toast, saveAfter = true) {
            EcosystemRdEngine.signBulutPasDeal(it, gameId, activeLanguage)
        }
    }

    fun equipStudioBadge(badgeId: String?) {
        val current = _uiState.value.career ?: return
        EcosystemRdEngine.equipStudioBadge(current, badgeId, activeLanguage)
            .onSuccess { updated ->
                val badge = EcosystemRdEngine.equippedBadge(updated)
                val toast = if (badge != null) {
                    if (activeLanguage == AppLanguage.TR) "${badge.symbol} ${badge.titleTr} rozeti takıldı!"
                    else "${badge.symbol} ${badge.titleEn} badge equipped!"
                } else {
                    if (activeLanguage == AppLanguage.TR) "Stüdyo rozeti çıkarıldı." else "Studio badge unequipped."
                }
                _uiState.value = _uiState.value.copy(
                    career = updated,
                    toastMessage = toast
                )
                syncCareerToCloud(showToast = false)
            }
            .onFailure { err ->
                showToast(err.message ?: s.statusSyncOffline)
            }
    }

    fun confirmTurcornEndlessMode() {
        val current = _uiState.value.career ?: return
        val updated = StudioGrowthEngine.completeTurcornCelebration(current, activeLanguage)
        _uiState.value = _uiState.value.copy(
            career = updated,
            toastMessage = if (activeLanguage == AppLanguage.TR) {
                "★ Turcorn Sonsuz Mod aktif! Stüdyon zirvede büyümeye devam ediyor."
            } else {
                "★ Turcorn Endless Mode active! Keep growing your studio."
            }
        )
        syncCareerToCloud(showToast = false)
    }

    fun syncCareerToCloud(
        showToast: Boolean = true,
        hallOfFameGame: ReleasedGame? = null,
        hallOfFameAwardTitle: String? = null
    ) {
        val snapshot = _uiState.value
        val slotIndex = snapshot.activeSlotIndex ?: return
        val rawCareer = snapshot.career ?: return
        val trustedNow = trustedClock.currentTrustedTime().epochSec
        val career = rawCareer.copy(lastActiveEpochSec = maxOf(rawCareer.lastActiveEpochSec, trustedNow))
        val fingerprint = LocalCareerBackupStore.computeCareerStateFingerprint(career)
        val needsMigration = snapshot.needsLegacyMigration || _uiState.value.needsLegacyMigration
        val isPriorityWrite = showToast || hallOfFameGame != null

        // Skip redundant local + Firestore writes when career content fingerprint is unchanged
        if (!isPriorityWrite && !needsMigration && !snapshot.hasPendingLocalSync && lastSyncedFingerprints[slotIndex] == fingerprint) {
            return
        }

        // Always persist an immediate device-local JSON backup first so progress is never lost offline
        localBackupStore?.saveLocalBackup(
            userId = currentUserId,
            slotIndex = slotIndex,
            career = career,
            pendingCloudSync = true,
            stateFingerprint = fingerprint
        )
        refreshPendingLocalSyncSet()

        if (!isPriorityWrite && cloudSyncMutex.isLocked) return

        _uiState.value = snapshot.copy(cloudSyncing = true)
        viewModelScope.launch {
            cloudSyncMutex.withLock {
                val res = repository.saveCareerWithHallOfFame(
                    slotIndex = slotIndex,
                    career = career,
                    isExistingSlot = snapshot.existingSlotInCloud || _uiState.value.existingSlotInCloud,
                    stripLegacyCareerMap = snapshot.needsLegacyMigration || _uiState.value.needsLegacyMigration,
                    hallOfFameGame = hallOfFameGame,
                    hallOfFameAwardTitle = hallOfFameAwardTitle
                )
                res.onSuccess {
                    lastSyncedFingerprints[slotIndex] = fingerprint
                    if (hallOfFameGame != null) {
                        hallOfFameDirty = true
                    }
                    localBackupStore?.markCloudSynced(currentUserId, slotIndex, syncedFingerprint = fingerprint)
                    refreshPendingLocalSyncSet()
                    if (_uiState.value.activeSlotIndex == slotIndex) {
                        _uiState.value = _uiState.value.copy(
                            cloudSyncing = false,
                            hasPendingLocalSync = false,
                            existingSlotInCloud = true,
                            needsLegacyMigration = false,
                            lastCloudSyncLabel = String.format(s.statusSavedFmt, career.currentYear, career.currentMonth),
                            toastMessage = if (showToast) String.format(s.toastSyncedSlot, slotIndex) else _uiState.value.toastMessage
                        )
                    }
                }.onFailure { _ ->
                    refreshPendingLocalSyncSet()
                    if (_uiState.value.activeSlotIndex == slotIndex) {
                        _uiState.value = _uiState.value.copy(
                            cloudSyncing = false,
                            hasPendingLocalSync = true,
                            lastCloudSyncLabel = s.offlineBackupBadge,
                            toastMessage = if (showToast) "${s.offlineBackupBadge} • ${s.pendingSyncBadge}" else _uiState.value.toastMessage
                        )
                    }
                }
            }
        }
    }

    companion object {
        private const val HOF_PAGE_SIZE = 10
        private const val MAX_HOF_ENTRIES = 20
        private const val MIN_RECONCILE_INTERVAL_MS = 15_000L
    }
}

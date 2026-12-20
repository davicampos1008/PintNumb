package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AtelierDataSource
import com.example.data.OfflineInterfaceCache
import com.example.data.SessionPersistenceManager
import com.example.data.artworks.ArtworkCatalog
import com.example.data.firebase.ArtworkProgressDoc
import com.example.data.firebase.UserProfileDoc
import com.example.model.Artwork
import com.example.model.ArtworkCategory
import com.example.model.Difficulty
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface AtelierUiState {
    data object Loading : AtelierUiState
    data class Ready(
        val profile: UserProfileDoc,
        val progressMap: Map<String, ArtworkProgressDoc>
    ) : AtelierUiState

    data class Error(val message: String) : AtelierUiState
}

data class FilterState(
    val selectedCategory: ArtworkCategory? = null,
    val selectedDifficulty: Difficulty? = null,
    val selectedSubTheme: String? = null
)

data class RewardBannerEvent(
    val title: String,
    val subtitle: String,
    val coinsEarned: Int,
    val hintsEarned: Int
)

@OptIn(ExperimentalCoroutinesApi::class)
class AtelierViewModel(
    private val repository: AtelierDataSource,
    private val currentUserId: String,
    private val initialDisplayName: String,
    private val sessionPersistence: SessionPersistenceManager? = null,
    private val offlineInterfaceCache: OfflineInterfaceCache? = null
) : ViewModel() {

    private val _filterState = MutableStateFlow(FilterState())
    val filterState: StateFlow<FilterState> = _filterState.asStateFlow()

    // Local optimistic fill state pre-seeded from fast local persistence so ZERO taps are ever lost
    private val _optimisticFills = MutableStateFlow<Map<String, Set<Int>>>(
        sessionPersistence?.loadAllLocalFilledMirrors(currentUserId).orEmpty()
    )
    val optimisticFills: StateFlow<Map<String, Set<Int>>> = _optimisticFills.asStateFlow()

    private val _interfaceConfig = MutableStateFlow(
        offlineInterfaceCache?.loadInterfaceConfig() ?: com.example.data.CachedInterfaceConfig()
    )
    val interfaceConfig: StateFlow<com.example.data.CachedInterfaceConfig> = _interfaceConfig.asStateFlow()

    private val _isUsingOfflineSnapshot = MutableStateFlow(false)
    val isUsingOfflineSnapshot: StateFlow<Boolean> = _isUsingOfflineSnapshot.asStateFlow()

    private val _localProfileOverlay = MutableStateFlow<UserProfileDoc?>(
        offlineInterfaceCache?.loadCachedProfile(currentUserId)
    )

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _completionEvent = MutableStateFlow<RewardBannerEvent?>(null)
    val completionEvent: StateFlow<RewardBannerEvent?> = _completionEvent.asStateFlow()

    private val syncAttempt = MutableStateFlow(0)
    private val saveJobs = mutableMapOf<String, Job>()
    private val dirtyArtworks = mutableMapOf<String, Pair<Artwork, Set<Int>>>()

    private fun defaultFallbackProfile(): UserProfileDoc =
        _localProfileOverlay.value ?: offlineInterfaceCache?.loadCachedProfile(currentUserId) ?: UserProfileDoc(
            id = currentUserId,
            userId = currentUserId,
            displayName = initialDisplayName.ifBlank { "Artista" }
        )

    private fun initialCachedUiState(): AtelierUiState {
        val cachedProfile = offlineInterfaceCache?.loadCachedProfile(currentUserId)
        val cachedProgress = offlineInterfaceCache?.loadCachedProgressMap(currentUserId).orEmpty()
        return if (cachedProfile != null) {
            AtelierUiState.Ready(profile = cachedProfile, progressMap = cachedProgress)
        } else {
            AtelierUiState.Loading
        }
    }

    val uiState: StateFlow<AtelierUiState> = syncAttempt.flatMapLatest {
        combine(
            repository.observeUserProfile(currentUserId),
            repository.observeAllArtworkProgress(currentUserId),
            _localProfileOverlay
        ) { profile, progressMap, localOverride ->
            val resolvedProfile = profile ?: localOverride ?: defaultFallbackProfile()
            if (profile != null) {
                _isUsingOfflineSnapshot.value = false
                offlineInterfaceCache?.saveCachedProfile(currentUserId, profile)
            }
            if (progressMap.isNotEmpty()) {
                offlineInterfaceCache?.saveCachedProgressMap(currentUserId, progressMap)
            }
            val effectiveProgress = if (progressMap.isEmpty()) {
                offlineInterfaceCache?.loadCachedProgressMap(currentUserId).orEmpty()
            } else {
                progressMap
            }
            AtelierUiState.Ready(
                profile = resolvedProfile,
                progressMap = effectiveProgress
            ) as AtelierUiState
        }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Erro ao observar dados do ateliê; usando cache offline", rootError)
                val cachedProfile = offlineInterfaceCache?.loadCachedProfile(currentUserId)
                val isHardAuthError = firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                    firestoreError?.code == FirebaseFirestoreException.Code.UNAUTHENTICATED
                if (!isHardAuthError || cachedProfile != null) {
                    _isUsingOfflineSnapshot.value = true
                    val fallbackProfile = cachedProfile ?: defaultFallbackProfile()
                    val fallbackProgress = offlineInterfaceCache?.loadCachedProgressMap(currentUserId).orEmpty()
                    emit(
                        AtelierUiState.Ready(
                            profile = fallbackProfile,
                            progressMap = fallbackProgress
                        )
                    )
                } else {
                    emit(AtelierUiState.Error(mapSyncErrorMessage(firestoreError, rootError)))
                }
            }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = initialCachedUiState()
        )

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(initialDisplayName).onFailure { err ->
                Log.w(TAG, "Falha ao inicializar perfil na nuvem (modo offline ativo)", err)
                _isUsingOfflineSnapshot.value = true
            }
        }
    }

    fun refreshOfflineInterfaceWhenOnline(repoSlugOverride: String? = null) {
        viewModelScope.launch {
            val updated = offlineInterfaceCache?.syncOnlineInterfaceIfConnected(repoSlugOverride)
            if (updated != null) {
                _interfaceConfig.value = updated
            }
        }
    }

    fun retrySync() {
        _isUsingOfflineSnapshot.value = false
        syncAttempt.update { it + 1 }
        viewModelScope.launch {
            repository.ensureProfileExists(initialDisplayName).onFailure { err ->
                Log.w(TAG, "Falha ao re-inicializar perfil", err)
            }
        }
    }

    private fun mapSyncErrorMessage(
        firestoreError: FirebaseFirestoreException?,
        rootError: Throwable
    ): String {
        return when (firestoreError?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Permissão negada ao acessar seu ateliê na nuvem. Verifique seu login Google ou continue no Modo Teste."

            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Sua sessão expirou. Saia e entre novamente com o Google, ou continue no Modo Teste."

            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Não foi possível conectar com a nuvem. Verifique sua internet ou use o Modo Teste."

            else ->
                rootError.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Não foi possível carregar seu ateliê."
        }
    }

    fun selectCategory(category: ArtworkCategory?) {
        _filterState.update {
            it.copy(
                selectedCategory = category,
                selectedSubTheme = if (category == ArtworkCategory.CINEMA) it.selectedSubTheme else null
            )
        }
    }

    fun selectDifficulty(difficulty: Difficulty?) {
        _filterState.update { it.copy(selectedDifficulty = difficulty) }
    }

    fun selectSubTheme(subTheme: String?) {
        _filterState.update {
            it.copy(
                selectedCategory = ArtworkCategory.CINEMA,
                selectedSubTheme = if (it.selectedSubTheme == subTheme) null else subTheme
            )
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun clearCompletionEvent() {
        _completionEvent.value = null
    }

    fun isArtworkUnlocked(artwork: Artwork, profile: UserProfileDoc): Boolean {
        return artwork.unlockCost <= 0 || artwork.id in profile.unlockedArtworkIds
    }

    fun getFilledRegions(artworkId: String, progressMap: Map<String, ArtworkProgressDoc>): Set<Int> {
        val local = _optimisticFills.value[artworkId]
        val remote = progressMap[artworkId]?.filledSet
        return when {
            local != null && remote != null -> if (remote.size > local.size) remote + local else local + remote
            local != null -> local
            remote != null -> remote
            else -> emptySet()
        }
    }

    fun paintRegion(artwork: Artwork, regionId: Int) {
        val ready = uiState.value as? AtelierUiState.Ready ?: return
        val remoteDoc = ready.progressMap[artwork.id]
        if (remoteDoc?.completed == true) return

        val currentFilled = getFilledRegions(artwork.id, ready.progressMap)
        if (regionId in currentFilled) return

        val updatedFilled = currentFilled + regionId
        _optimisticFills.update { it + (artwork.id to updatedFilled) }
        dirtyArtworks[artwork.id] = artwork to updatedFilled

        val justCompleted = updatedFilled.size >= artwork.totalRegions
        saveJobs[artwork.id]?.cancel()
        saveJobs[artwork.id] = viewModelScope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                sessionPersistence?.saveLocalFilledRegions(currentUserId, artwork.id, updatedFilled)
            }
            if (!justCompleted) {
                delay(280L)
            }
            persistArtworkSnapshot(artwork, updatedFilled, justCompleted)
        }
    }

    /**
     * Immediately flushes any debounced painting strokes to cloud/local storage
     * when the app moves to background (ON_STOP / ON_PAUSE).
     */
    fun flushPendingSaves() {
        if (dirtyArtworks.isEmpty()) return
        val pending = dirtyArtworks.values.toList()
        dirtyArtworks.clear()
        for ((artwork, filled) in pending) {
            saveJobs[artwork.id]?.cancel()
            val isComplete = filled.size >= artwork.totalRegions
            saveJobs[artwork.id] = viewModelScope.launch {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    sessionPersistence?.saveLocalFilledRegions(currentUserId, artwork.id, filled)
                }
                persistArtworkSnapshot(artwork, filled, isComplete)
            }
        }
    }

    private fun updateLocalProfileMirror(transform: (UserProfileDoc) -> UserProfileDoc) {
        val current = (uiState.value as? AtelierUiState.Ready)?.profile ?: defaultFallbackProfile()
        val updated = transform(current)
        _localProfileOverlay.value = updated
        offlineInterfaceCache?.saveCachedProfile(currentUserId, updated)
    }

    private suspend fun persistArtworkSnapshot(
        artwork: Artwork,
        updatedFilled: Set<Int>,
        justCompleted: Boolean
    ) {
        dirtyArtworks.remove(artwork.id)
        val latestReady = uiState.value as? AtelierUiState.Ready ?: return
        val docExists = latestReady.progressMap.containsKey(artwork.id)

        // Always update cached progress map locally so offline launches show latest completion & %
        if (offlineInterfaceCache != null) {
            val updatedDoc = ArtworkProgressDoc(
                id = artwork.id,
                userId = currentUserId,
                artworkId = artwork.id,
                filledRegionIds = updatedFilled.sorted().map { it.toLong() },
                totalRegions = artwork.totalRegions.toLong(),
                status = if (justCompleted) ArtworkProgressDoc.STATUS_COMPLETED else ArtworkProgressDoc.STATUS_IN_PROGRESS,
                rewardClaimed = justCompleted
            )
            offlineInterfaceCache.saveCachedProgressMap(
                currentUserId,
                latestReady.progressMap + (artwork.id to updatedDoc)
            )
        }

        val result = repository.saveArtworkProgress(
            artworkId = artwork.id,
            filledRegions = updatedFilled,
            totalRegions = artwork.totalRegions,
            existingDocExists = docExists
        )

        if (justCompleted) {
            if (result.isSuccess) {
                val rewardRes = repository.awardCompletionReward(
                    profile = latestReady.profile,
                    artworkId = artwork.id,
                    rewardCoins = artwork.rewardCoins,
                    rewardHints = artwork.rewardHints
                )
                rewardRes.onSuccess { grantedNewReward ->
                    _completionEvent.value = RewardBannerEvent(
                        title = "Obra Concluída!",
                        subtitle = if (grantedNewReward) {
                            "Você finalizou ${artwork.title} e ganhou recompensas!"
                        } else {
                            "Você pintou ${artwork.title} mais uma vez com perfeição!"
                        },
                        coinsEarned = if (grantedNewReward) artwork.rewardCoins else 0,
                        hintsEarned = if (grantedNewReward) artwork.rewardHints else 0
                    )
                }
            } else {
                // Offline completion: celebrate & credit locally without losing progress
                val alreadyClaimed = artwork.id in latestReady.profile.claimedRewardArtworkIds
                if (!alreadyClaimed) {
                    updateLocalProfileMirror { p ->
                        p.copy(
                            coins = (p.coins + artwork.rewardCoins).coerceAtMost(1_000_000L),
                            hints = (p.hints + artwork.rewardHints).coerceAtMost(999L),
                            completedCount = p.completedCount + 1L,
                            claimedRewardArtworkIds = (p.claimedRewardArtworkIds + artwork.id).distinct()
                        )
                    }
                }
                _completionEvent.value = RewardBannerEvent(
                    title = "Obra Concluída!",
                    subtitle = "Salvo offline no aparelho! Sincronizará na nuvem quando houver internet.",
                    coinsEarned = if (!alreadyClaimed) artwork.rewardCoins else 0,
                    hintsEarned = if (!alreadyClaimed) artwork.rewardHints else 0
                )
            }
        }
    }

    fun unlockArtwork(artwork: Artwork, onUnlocked: () -> Unit = {}) {
        val ready = uiState.value as? AtelierUiState.Ready ?: return
        if (isArtworkUnlocked(artwork, ready.profile)) {
            onUnlocked()
            return
        }
        if (ready.profile.coins < artwork.unlockCost) {
            _toastMessage.value = "Você precisa de ${artwork.unlockCost} moedas. Complete obras ou resgate o Baú Diário!"
            return
        }
        viewModelScope.launch {
            if (_isUsingOfflineSnapshot.value) {
                updateLocalProfileMirror { p ->
                    p.copy(
                        coins = (p.coins - artwork.unlockCost).coerceAtLeast(0L),
                        unlockedArtworkIds = (p.unlockedArtworkIds + artwork.id).distinct()
                    )
                }
                _toastMessage.value = "${artwork.title} desbloqueada offline! Baixando desenho..."
                onUnlocked()
            } else {
                repository.unlockArtwork(ready.profile, artwork.id, artwork.unlockCost)
                    .onSuccess {
                        _toastMessage.value = "${artwork.title} desbloqueada! Boa pintura!"
                        onUnlocked()
                    }
                    .onFailure {
                        updateLocalProfileMirror { p ->
                            p.copy(
                                coins = (p.coins - artwork.unlockCost).coerceAtLeast(0L),
                                unlockedArtworkIds = (p.unlockedArtworkIds + artwork.id).distinct()
                            )
                        }
                        _toastMessage.value = "${artwork.title} desbloqueada no aparelho!"
                        onUnlocked()
                    }
            }
        }
    }

    fun claimDailyReward() {
        val ready = uiState.value as? AtelierUiState.Ready ?: return
        val today = todayDateKey()
        if (ready.profile.dailyRewardDate == today) {
            _toastMessage.value = "Você já resgatou o Baú Diário de hoje!"
            return
        }
        viewModelScope.launch {
            repository.claimDailyReward(ready.profile, today, yesterdayDateKey())
                .onSuccess { (coins, hints) ->
                    if (coins > 0) {
                        _toastMessage.value = "Baú resgatado! +$coins moedas e +$hints dicas"
                    }
                }
                .onFailure {
                    val nextStreak = if (ready.profile.dailyRewardDate == yesterdayDateKey()) ready.profile.streakDays + 1L else 1L
                    val bonusCoins = 50 + ((nextStreak.toInt() - 1).coerceIn(0, 6) * 10)
                    updateLocalProfileMirror { p ->
                        p.copy(
                            coins = (p.coins + bonusCoins).coerceAtMost(1_000_000L),
                            hints = (p.hints + 2L).coerceAtMost(999L),
                            dailyRewardDate = today,
                            streakDays = nextStreak
                        )
                    }
                    _toastMessage.value = "Baú resgatado no aparelho! +$bonusCoins moedas e +2 dicas"
                }
        }
    }

    fun consumeHint(onConsumed: () -> Unit) {
        val ready = uiState.value as? AtelierUiState.Ready ?: return
        if (ready.profile.hints <= 0L) {
            _toastMessage.value = "Sem dicas! Troque moedas na aba Recompensas ou finalize uma pintura."
            return
        }
        onConsumed()
        updateLocalProfileMirror { p -> p.copy(hints = (p.hints - 1L).coerceAtLeast(0L)) }
        viewModelScope.launch {
            repository.consumeHint(ready.profile)
        }
    }

    fun buyHintPack() {
        val ready = uiState.value as? AtelierUiState.Ready ?: return
        if (ready.profile.coins < HINT_PACK_COST) {
            _toastMessage.value = "Você precisa de $HINT_PACK_COST moedas para comprar 3 dicas."
            return
        }
        viewModelScope.launch {
            repository.buyHintPack(ready.profile, packSize = 3, cost = HINT_PACK_COST)
                .onSuccess {
                    _toastMessage.value = "+3 dicas adicionadas ao seu ateliê!"
                }
                .onFailure {
                    updateLocalProfileMirror { p ->
                        p.copy(
                            coins = (p.coins - HINT_PACK_COST).coerceAtLeast(0L),
                            hints = (p.hints + 3L).coerceAtMost(999L)
                        )
                    }
                    _toastMessage.value = "+3 dicas salvas no seu ateliê offline!"
                }
        }
    }

    fun resetArtwork(artworkId: String) {
        saveJobs[artworkId]?.cancel()
        dirtyArtworks.remove(artworkId)
        _optimisticFills.update { it - artworkId }
        sessionPersistence?.clearLocalFilledRegions(currentUserId, artworkId)
        sessionPersistence?.clearCanvasResumeState(currentUserId, artworkId)
        viewModelScope.launch {
            repository.resetArtworkProgress(artworkId)
                .onSuccess {
                    _toastMessage.value = "Tela limpa! Pronta para pintar novamente."
                }
                .onFailure {
                    _toastMessage.value = "Erro ao limpar pintura."
                }
        }
    }

    fun todayDateKey(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date())
    }

    private fun yesterdayDateKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(cal.time)
    }

    fun filteredArtworks(filter: FilterState): List<Artwork> =
        ArtworkCatalog.filter(
            category = filter.selectedCategory,
            difficulty = filter.selectedDifficulty,
            inspirationSubTag = filter.selectedSubTheme
        )

    companion object {
        private const val TAG = "AtelierViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5000L
        const val HINT_PACK_COST = 30
    }
}

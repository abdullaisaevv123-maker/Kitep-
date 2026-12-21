package com.example.ui

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AppTab
import com.example.data.BookChapter
import com.example.data.BookRepository
import com.example.data.BreathingPhase
import com.example.data.ChapterSearchResult
import com.example.data.GuideTopicId
import com.example.data.MeasurementEntity
import com.example.data.PreferencesRepository
import com.example.data.ProgramContent
import com.example.data.ReaderLineSpacing
import com.example.data.ReaderThemeMode
import com.example.data.ReadingProgressEntity
import com.example.data.TimerState
import com.example.data.UserPrefs
import com.example.data.WellnessRepository
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val activeTab: AppTab = AppTab.HOME,
    val prefs: UserPrefs = UserPrefs(),
    val completedDayKeys: Set<String> = emptySet(),
    val measurements: List<MeasurementEntity> = emptyList(),
    val bookmarkedChapterIds: Set<String> = emptySet(),
    val readingProgress: Map<String, ReadingProgressEntity> = emptyMap(),
    val chapters: List<BookChapter> = emptyList(),
    val isLoadingBook: Boolean = true,
    val searchQuery: String = "",
    val searchResults: List<ChapterSearchResult> = emptyList(),
    val showBookmarksOnly: Boolean = false,
    val openReaderChapterId: String? = null,
    val isTimerOpen: Boolean = false,
    val activeGuideModal: GuideTopicId? = null,
    val isSettingsOpen: Boolean = false,
    val toastMessage: String? = null
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WellnessRepository(
        dao = AppDatabase.getInstance(application).wellnessDao(),
        prefsRepo = PreferencesRepository(application),
        bookRepo = BookRepository(application)
    )

    private val _chapters = MutableStateFlow<List<BookChapter>>(emptyList())
    private val _isLoadingBook = MutableStateFlow(true)
    private val _activeTab = MutableStateFlow(AppTab.HOME)
    private val _searchQuery = MutableStateFlow("")
    private val _showBookmarksOnly = MutableStateFlow(false)
    private val _openReaderChapterId = MutableStateFlow<String?>(null)
    private val _isTimerOpen = MutableStateFlow(false)
    private val _activeGuideModal = MutableStateFlow<GuideTopicId?>(null)
    private val _isSettingsOpen = MutableStateFlow(false)
    private val _toastMessage = MutableStateFlow<String?>(null)

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private var timerJob: Job? = null
    private var lastSavedProgress: Pair<String, Int>? = null

    val themeMode: StateFlow<ThemeMode> = repository.prefsFlow
        .map { it.themeMode }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ThemeMode.SYSTEM
        )

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private val searchResultsFlow: StateFlow<List<ChapterSearchResult>> = combine(
        _chapters,
        _searchQuery
    ) { chapters, query -> chapters to query }
        .debounce { (_, query) -> if (query.isBlank()) 0L else 180L }
        .mapLatest { (chapters, query) ->
            if (query.isBlank() || chapters.isEmpty()) {
                emptyList()
            } else {
                repository.searchChapters(chapters, query)
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val uiState: StateFlow<MainUiState> = combine(
        combine(
            repository.prefsFlow,
            repository.completedDaysFlow,
            repository.measurementsFlow,
            repository.bookmarksFlow,
            repository.readingProgressFlow
        ) { prefs, days, measurements, bookmarks, progress ->
            DbBundle(
                prefs = prefs,
                dayKeys = days.map { it.dayKey }.toSet(),
                measurements = measurements,
                bookmarkIds = bookmarks.map { it.chapterId }.toSet(),
                progressMap = progress.associateBy { it.chapterId }
            )
        },
        combine(
            _activeTab,
            _chapters,
            _isLoadingBook,
            _searchQuery,
            _showBookmarksOnly,
            searchResultsFlow
        ) { values ->
            @Suppress("UNCHECKED_CAST")
            BookUiBundle(
                tab = values[0] as AppTab,
                chapters = values[1] as List<BookChapter>,
                loading = values[2] as Boolean,
                query = values[3] as String,
                bookmarksOnly = values[4] as Boolean,
                results = values[5] as List<ChapterSearchResult>
            )
        },
        combine(
            _openReaderChapterId,
            _isTimerOpen,
            _activeGuideModal,
            _isSettingsOpen,
            _toastMessage
        ) { readerId, timerOpen, guideId, settingsOpen, toast ->
            OverlayBundle(readerId, timerOpen, guideId, settingsOpen, toast)
        }
    ) { db, bookUi, overlay ->
        MainUiState(
            activeTab = bookUi.tab,
            prefs = db.prefs,
            completedDayKeys = db.dayKeys,
            measurements = db.measurements,
            bookmarkedChapterIds = db.bookmarkIds,
            readingProgress = db.progressMap,
            chapters = bookUi.chapters,
            isLoadingBook = bookUi.loading,
            searchQuery = bookUi.query,
            searchResults = if (bookUi.query.isBlank()) emptyList() else bookUi.results,
            showBookmarksOnly = bookUi.bookmarksOnly,
            openReaderChapterId = overlay.readerId,
            isTimerOpen = overlay.timerOpen,
            activeGuideModal = overlay.guideId,
            isSettingsOpen = overlay.settingsOpen,
            toastMessage = overlay.toast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            val loaded = repository.loadChapters()
            _chapters.value = loaded
            _isLoadingBook.value = false
        }
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun openGuide(topicId: GuideTopicId) {
        _activeGuideModal.value = topicId
    }

    fun closeGuide() {
        _activeGuideModal.value = null
    }

    fun openSettings() {
        _isSettingsOpen.value = true
    }

    fun closeSettings() {
        _isSettingsOpen.value = false
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun acceptDisclaimer() {
        viewModelScope.launch { repository.setDisclaimerAccepted(true) }
    }

    // Book & Reader
    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun toggleBookmarksFilter(onlyBookmarks: Boolean) {
        _showBookmarksOnly.value = onlyBookmarks
    }

    fun openChapter(chapterId: String) {
        _openReaderChapterId.value = chapterId
        viewModelScope.launch { repository.setLastChapterId(chapterId) }
    }

    fun closeReader() {
        _openReaderChapterId.value = null
    }

    fun toggleBookmark(chapterId: String) {
        val current = uiState.value.bookmarkedChapterIds.contains(chapterId)
        viewModelScope.launch {
            repository.toggleBookmark(chapterId, current)
            _toastMessage.value = if (current) "Кыстырма өчүрүлдү" else "Кыстырма кошулду"
        }
    }

    fun saveReadingPosition(chapterId: String, lastBlockIndex: Int, totalBlocks: Int) {
        val currentStored = uiState.value.readingProgress[chapterId]?.lastBlockIndex
        if (currentStored == lastBlockIndex) return
        val nextPair = chapterId to lastBlockIndex
        if (lastSavedProgress == nextPair) return
        lastSavedProgress = nextPair
        viewModelScope.launch {
            repository.saveReadingProgress(chapterId, lastBlockIndex, totalBlocks)
        }
    }

    fun setReaderFontSize(sizeSp: Float) {
        viewModelScope.launch { repository.setReaderFontSize(sizeSp) }
    }

    fun setReaderTheme(theme: ReaderThemeMode) {
        viewModelScope.launch { repository.setReaderTheme(theme) }
    }

    fun setReaderUseSerif(useSerif: Boolean) {
        viewModelScope.launch { repository.setReaderUseSerif(useSerif) }
    }

    fun setReaderLineSpacing(spacing: ReaderLineSpacing) {
        viewModelScope.launch { repository.setReaderLineSpacing(spacing) }
    }

    // Schedule & Journal
    fun toggleScheduleDay(weekNumber: Int, dayIndex: Int) {
        val key = "w${weekNumber}_d${dayIndex}"
        val done = uiState.value.completedDayKeys.contains(key)
        viewModelScope.launch {
            repository.toggleCompletedDay(weekNumber, dayIndex, done)
        }
    }

    fun addMeasurement(lengthCm: Float, girthCm: Float, note: String) {
        viewModelScope.launch {
            repository.addMeasurement(lengthCm, girthCm, note)
            _toastMessage.value = "Өлчөө сакталды"
        }
    }

    fun deleteMeasurement(id: Long) {
        viewModelScope.launch {
            repository.deleteMeasurement(id)
            _toastMessage.value = "Жазуу өчүрүлдү"
        }
    }

    // Theme & Settings
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setSoundEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setVibrationEnabled(enabled) }
    }

    fun resetAllData() {
        lastSavedProgress = null
        viewModelScope.launch {
            repository.clearAllLocalData()
            _toastMessage.value = "Бардык жергиликтүү маалымат тазаланды"
        }
    }

    // Timer controls
    fun openTimerAtStep(stepIndex: Int, autoChain: Boolean = false) {
        stopTimerJob()
        val safeIdx = stepIndex.coerceIn(0, ProgramContent.EXERCISES.lastIndex)
        val total = ProgramContent.EXERCISES[safeIdx].durationMinutes * 60
        _timerState.value = TimerState(
            activeStepIndex = safeIdx,
            secondsLeft = total,
            totalSeconds = total,
            isRunning = false,
            autoChain = autoChain,
            sessionCompleted = false,
            isBreathingMode = false
        )
        _isTimerOpen.value = true
    }

    fun openBreathingTimer() {
        stopTimerJob()
        _timerState.value = TimerState(
            isBreathingMode = true,
            breathingPhase = BreathingPhase.INHALE,
            breathingSecondsLeft = BreathingPhase.INHALE.durationSec,
            breathingCycleCount = 0,
            isRunning = false
        )
        _isTimerOpen.value = true
    }

    fun closeTimer() {
        stopTimerJob()
        _timerState.update { it.copy(isRunning = false) }
        _isTimerOpen.value = false
    }

    fun selectTimerStep(stepIndex: Int) {
        stopTimerJob()
        val safeIdx = stepIndex.coerceIn(0, ProgramContent.EXERCISES.lastIndex)
        val total = ProgramContent.EXERCISES[safeIdx].durationMinutes * 60
        _timerState.update {
            it.copy(
                activeStepIndex = safeIdx,
                secondsLeft = total,
                totalSeconds = total,
                isRunning = false,
                sessionCompleted = false,
                isBreathingMode = false
            )
        }
    }

    fun toggleAutoChain() {
        _timerState.update { it.copy(autoChain = !it.autoChain) }
    }

    fun toggleTimerRunning() {
        val current = _timerState.value
        if (current.isRunning) {
            stopTimerJob()
            _timerState.update { it.copy(isRunning = false) }
        } else {
            if (current.isBreathingMode) {
                startBreathingJob()
            } else {
                if (current.secondsLeft <= 0) {
                    resetTimer()
                }
                startWorkoutTimerJob()
            }
        }
    }

    fun resetTimer() {
        stopTimerJob()
        val current = _timerState.value
        if (current.isBreathingMode) {
            _timerState.value = current.copy(
                isRunning = false,
                breathingPhase = BreathingPhase.INHALE,
                breathingSecondsLeft = BreathingPhase.INHALE.durationSec,
                breathingCycleCount = 0
            )
        } else {
            val total = ProgramContent.EXERCISES[current.activeStepIndex].durationMinutes * 60
            _timerState.value = current.copy(
                secondsLeft = total,
                totalSeconds = total,
                isRunning = false,
                sessionCompleted = false
            )
        }
    }

    fun logCompletedSession() {
        viewModelScope.launch {
            val marked = repository.markNextIncompleteDay(uiState.value.completedDayKeys)
            _toastMessage.value = if (marked != null) {
                "${marked.first}-жума, ${ProgramContent.DAY_SHORT_NAMES[marked.second]} белгиленди ✓"
            } else {
                "Бардык 5 жумалык план толтурулган ✓"
            }
            closeTimer()
        }
    }

    private fun startWorkoutTimerJob() {
        stopTimerJob()
        _timerState.update { it.copy(isRunning = true, sessionCompleted = false) }
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val st = _timerState.value
                if (!st.isRunning || st.isBreathingMode) break
                val next = st.secondsLeft - 1
                if (next > 0) {
                    _timerState.update { it.copy(secondsLeft = next) }
                } else {
                    if (st.autoChain && st.activeStepIndex < ProgramContent.EXERCISES.lastIndex) {
                        playCue(isFinal = false)
                        val nextIdx = st.activeStepIndex + 1
                        val nextTotal = ProgramContent.EXERCISES[nextIdx].durationMinutes * 60
                        _timerState.update {
                            it.copy(
                                activeStepIndex = nextIdx,
                                secondsLeft = nextTotal,
                                totalSeconds = nextTotal,
                                isRunning = true
                            )
                        }
                    } else {
                        playCue(isFinal = true)
                        _timerState.update {
                            it.copy(secondsLeft = 0, isRunning = false, sessionCompleted = true)
                        }
                        break
                    }
                }
            }
        }
    }

    private fun startBreathingJob() {
        stopTimerJob()
        _timerState.update { it.copy(isRunning = true) }
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val st = _timerState.value
                if (!st.isRunning || !st.isBreathingMode) break
                val next = st.breathingSecondsLeft - 1
                if (next > 0) {
                    _timerState.update { it.copy(breathingSecondsLeft = next) }
                } else {
                    val nextPhase = when (st.breathingPhase) {
                        BreathingPhase.INHALE -> BreathingPhase.HOLD
                        BreathingPhase.HOLD -> BreathingPhase.EXHALE
                        BreathingPhase.EXHALE -> BreathingPhase.INHALE
                    }
                    val nextCycles = if (st.breathingPhase == BreathingPhase.EXHALE) {
                        st.breathingCycleCount + 1
                    } else {
                        st.breathingCycleCount
                    }
                    playCue(isFinal = false)
                    _timerState.update {
                        it.copy(
                            breathingPhase = nextPhase,
                            breathingSecondsLeft = nextPhase.durationSec,
                            breathingCycleCount = nextCycles
                        )
                    }
                }
            }
        }
    }

    private fun stopTimerJob() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun playCue(isFinal: Boolean) {
        val prefs = uiState.value.prefs
        val sound = prefs.soundEnabled
        val vibrate = prefs.vibrationEnabled
        if (!sound && !vibrate) return

        viewModelScope.launch(Dispatchers.Default) {
            if (sound) {
                runCatching {
                    val tone = if (isFinal) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP
                    val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
                    tg.startTone(tone, if (isFinal) 420 else 200)
                    delay(600)
                    runCatching { tg.release() }
                }
            }
            if (vibrate) {
                runCatching {
                    val app = getApplication<Application>()
                    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val vm = app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                        vm.defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        app.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    }
                    val duration = if (isFinal) 350L else 130L
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(duration)
                    }
                }
            }
        }
    }

    override fun onCleared() {
        stopTimerJob()
        super.onCleared()
    }

    private data class DbBundle(
        val prefs: UserPrefs,
        val dayKeys: Set<String>,
        val measurements: List<MeasurementEntity>,
        val bookmarkIds: Set<String>,
        val progressMap: Map<String, ReadingProgressEntity>
    )

    private data class BookUiBundle(
        val tab: AppTab,
        val chapters: List<BookChapter>,
        val loading: Boolean,
        val query: String,
        val bookmarksOnly: Boolean,
        val results: List<ChapterSearchResult>
    )

    private data class OverlayBundle(
        val readerId: String?,
        val timerOpen: Boolean,
        val guideId: GuideTopicId?,
        val settingsOpen: Boolean,
        val toast: String?
    )
}

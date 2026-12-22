package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ADMIN_EMAIL
import com.example.data.AppDatabase
import com.example.data.AppLanguage
import com.example.data.AppTab
import com.example.data.BookChapter
import com.example.data.BookRepository
import com.example.data.BreathingPhase
import com.example.data.ChapterSearchResult
import com.example.data.CloudSyncRepository
import com.example.data.CloudinaryConfigurationException
import com.example.data.CloudinaryPdfRepository
import com.example.data.GuideTopicId
import com.example.data.LocalizedContent
import com.example.data.MeasurementItem
import com.example.data.PaymentSettings
import com.example.data.PaywallTarget
import com.example.data.PdfLibraryRepository
import com.example.data.PreferencesRepository
import com.example.data.ProgramContent
import com.example.data.PurchaseItem
import com.example.data.ReaderLineSpacing
import com.example.data.ReaderThemeMode
import com.example.data.ReadingProgressItem
import com.example.data.SelectedMediaInfo
import com.example.data.SharedCourseItem
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem
import com.example.data.TimerState
import com.example.data.TopUpBank
import com.example.data.TopUpRequestItem
import com.example.data.UploadContentType
import com.example.data.UserPdfEntity
import com.example.data.UserPrefs
import com.example.data.WalletAccount
import com.example.data.extendedStringsFor
import com.example.data.stringsFor
import com.example.data.walletStringsFor
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class MainUiState(
    val userId: String = "",
    val activeTab: AppTab = AppTab.HOME,
    val prefs: UserPrefs = UserPrefs(),
    val cloudPrefsLoaded: Boolean = false,
    val completedDayKeys: Set<String> = emptySet(),
    val measurements: List<MeasurementItem> = emptyList(),
    val bookmarkedChapterIds: Set<String> = emptySet(),
    val readingProgress: Map<String, ReadingProgressItem> = emptyMap(),
    val userPdfs: List<UserPdfEntity> = emptyList(),
    val sharedPdfs: List<SharedPdfItem> = emptyList(),
    val sharedVideos: List<SharedVideoItem> = emptyList(),
    val sharedCourses: List<SharedCourseItem> = emptyList(),
    val paymentSettings: PaymentSettings = PaymentSettings(),
    val wallet: WalletAccount = WalletAccount(),
    val purchases: List<PurchaseItem> = emptyList(),
    val topUpRequests: List<TopUpRequestItem> = emptyList(),
    val isCloudinaryConfigured: Boolean = false,
    val isImportingPdf: Boolean = false,
    val isUploadingMedia: Boolean = false,
    val mediaUploadProgress: Float? = null,
    val isSubmittingTopUp: Boolean = false,
    val isPurchasing: Boolean = false,
    val downloadingSharedPdfId: String? = null,
    val pdfDownloadProgress: Float = 0f,
    val openPdfId: String? = null,
    val chapters: List<BookChapter> = emptyList(),
    val isLoadingBook: Boolean = true,
    val searchQuery: String = "",
    val searchResults: List<ChapterSearchResult> = emptyList(),
    val showBookmarksOnly: Boolean = false,
    val openReaderChapterId: String? = null,
    val isTimerOpen: Boolean = false,
    val activeGuideModal: GuideTopicId? = null,
    val isAdminStudioOpen: Boolean = false,
    val adminStudioInitialType: UploadContentType = UploadContentType.PDF,
    val isWalletSheetOpen: Boolean = false,
    val paywallTarget: PaywallTarget? = null,
    val pendingTrainingCourse: SharedCourseItem? = null,
    val toastMessage: String? = null
) {
    val purchasedKeys: Set<String>
        get() = purchases.map { it.id }.toSet()
}

class AppViewModel(
    private val app: Application,
    private val currentUserId: String,
    private val userEmail: String,
    private val prefsRepo: PreferencesRepository,
    private val bookRepo: BookRepository,
    private val cloudRepo: CloudSyncRepository,
    private val pdfRepo: PdfLibraryRepository,
    private val cloudinaryRepo: CloudinaryPdfRepository
) : ViewModel() {

    private val isAdmin: Boolean = userEmail.equals(ADMIN_EMAIL, ignoreCase = true)

    private val _chapters = MutableStateFlow<List<BookChapter>>(emptyList())
    private val _isLoadingBook = MutableStateFlow(true)
    private val _cloudPrefsLoaded = MutableStateFlow(false)
    private val _activeTab = MutableStateFlow(AppTab.HOME)
    private val _searchQuery = MutableStateFlow("")
    private val _showBookmarksOnly = MutableStateFlow(false)
    private val _openReaderChapterId = MutableStateFlow<String?>(null)
    private val _openPdfId = MutableStateFlow<String?>(null)
    private val _isImportingPdf = MutableStateFlow(false)
    private val _isUploadingMedia = MutableStateFlow(false)
    private val _mediaUploadProgress = MutableStateFlow<Float?>(null)
    private val _isSubmittingTopUp = MutableStateFlow(false)
    private val _isPurchasing = MutableStateFlow(false)
    private val _downloadingSharedPdfId = MutableStateFlow<String?>(null)
    private val _pdfDownloadProgress = MutableStateFlow(0f)
    private val _isTimerOpen = MutableStateFlow(false)
    private val _activeGuideModal = MutableStateFlow<GuideTopicId?>(null)
    private val _isAdminStudioOpen = MutableStateFlow(false)
    private val _adminStudioInitialType = MutableStateFlow(UploadContentType.PDF)
    private val _isWalletSheetOpen = MutableStateFlow(false)
    private val _paywallTarget = MutableStateFlow<PaywallTarget?>(null)
    private val _pendingTrainingCourse = MutableStateFlow<SharedCourseItem?>(null)
    private val _toastMessage = MutableStateFlow<String?>(null)

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private var timerJob: Job? = null
    private var lastSavedProgress: Pair<String, Int>? = null

    private fun isPureCancellation(error: Throwable): Boolean {
        return error is CancellationException &&
            generateSequence<Throwable>(error) { it.cause }
                .none { it is com.google.firebase.firestore.FirebaseFirestoreException }
    }

    private fun parseLang(raw: String): AppLanguage =
        enumValues<AppLanguage>().firstOrNull { it.name == raw } ?: AppLanguage.KY

    private val safeCloudPrefs = cloudRepo.observePrefs(currentUserId)
        .onEach { _cloudPrefsLoaded.value = true }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            _cloudPrefsLoaded.value = true
            emit(null)
        }

    private val safeCompletedDays = cloudRepo.observeCompletedDays(currentUserId)
        .map { list -> list.map { it.id }.toSet() }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptySet())
        }

    private val safeMeasurements = cloudRepo.observeMeasurements(currentUserId)
        .map { list ->
            list.map { dto ->
                MeasurementItem(
                    id = dto.id,
                    recordedAtMillis = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                    lengthCm = dto.lengthCm.toFloat(),
                    girthCm = dto.girthCm.toFloat(),
                    note = dto.note
                )
            }
        }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyList())
        }

    private val safeBookmarks = cloudRepo.observeBookmarks(currentUserId)
        .map { list -> list.map { it.id }.toSet() }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptySet())
        }

    private val safeProgress = cloudRepo.observeReadingProgress(currentUserId)
        .map { list ->
            list.associate { dto ->
                dto.id to ReadingProgressItem(
                    chapterId = dto.id,
                    lastBlockIndex = dto.lastBlockIndex.toInt(),
                    totalBlocks = dto.totalBlocks.toInt().coerceAtLeast(1)
                )
            }
        }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyMap())
        }

    private val safeSharedPdfs = cloudRepo.observeSharedPdfs(currentUserId)
        .map { list ->
            list.map { dto ->
                SharedPdfItem(
                    id = dto.id,
                    title = dto.title,
                    description = dto.description,
                    previewText = dto.previewText,
                    priceKgs = dto.priceKgs.toInt().coerceAtLeast(0),
                    secureUrl = dto.secureUrl,
                    publicId = dto.publicId,
                    pageCount = dto.pageCount.toInt().coerceAtLeast(1),
                    fileSizeBytes = dto.fileSizeBytes,
                    coverThumbBase64 = dto.coverThumbBase64,
                    coverImageUrl = dto.coverImageUrl,
                    language = parseLang(dto.language),
                    isAdultContent = dto.isAdultContent,
                    uploadedByUid = dto.uploadedByUid,
                    uploadedByName = dto.uploadedByName,
                    createdAtMillis = dto.createdAt?.toDate()?.time ?: 0L
                )
            }
        }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyList())
        }

    private val safeSharedVideos = cloudRepo.observeSharedVideos(currentUserId)
        .map { list ->
            list.map { dto ->
                SharedVideoItem(
                    id = dto.id,
                    title = dto.title,
                    description = dto.description,
                    previewText = dto.previewText,
                    priceKgs = dto.priceKgs.toInt().coerceAtLeast(0),
                    videoUrl = dto.videoUrl,
                    videoPublicId = dto.videoPublicId,
                    coverImageUrl = dto.coverImageUrl,
                    coverThumbBase64 = dto.coverThumbBase64,
                    fileSizeBytes = dto.fileSizeBytes,
                    durationSec = dto.durationSec.toInt(),
                    language = parseLang(dto.language),
                    isAdultContent = dto.isAdultContent,
                    uploadedByUid = dto.uploadedByUid,
                    uploadedByName = dto.uploadedByName,
                    createdAtMillis = dto.createdAt?.toDate()?.time ?: 0L
                )
            }
        }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyList())
        }

    private val safeSharedCourses = cloudRepo.observeSharedCourses(currentUserId)
        .map { list ->
            list.map { dto ->
                SharedCourseItem(
                    id = dto.id,
                    title = dto.title,
                    summary = dto.summary,
                    previewText = dto.previewText,
                    priceKgs = dto.priceKgs.toInt().coerceAtLeast(0),
                    instructions = dto.instructions,
                    durationMinutes = dto.durationMinutes.toInt().coerceAtLeast(1),
                    category = dto.category,
                    imageUrl = dto.imageUrl,
                    imagePublicId = dto.imagePublicId,
                    imageThumbBase64 = dto.imageThumbBase64,
                    language = parseLang(dto.language),
                    isAdultContent = dto.isAdultContent,
                    uploadedByUid = dto.uploadedByUid,
                    uploadedByName = dto.uploadedByName,
                    createdAtMillis = dto.createdAt?.toDate()?.time ?: 0L
                )
            }
        }
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyList())
        }

    private val safePaymentSettings = cloudRepo.observePaymentSettings(currentUserId)
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(PaymentSettings())
        }

    private val safeWallet = cloudRepo.observeWallet(currentUserId)
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(WalletAccount(userId = currentUserId, balanceKgs = 0L))
        }

    private val safePurchases = cloudRepo.observePurchases(currentUserId)
        .catch { e ->
            if (isPureCancellation(e)) throw e
            emit(emptyList())
        }

    private val safeTopUpRequests = (
        if (isAdmin) cloudRepo.observeAllTopUpRequests(currentUserId)
        else cloudRepo.observeUserTopUpRequests(currentUserId)
    ).catch { e ->
        if (isPureCancellation(e)) throw e
        emit(emptyList())
    }

    private val mergedPrefsFlow = combine(
        prefsRepo.prefsFlow,
        safeCloudPrefs
    ) { local, cloud ->
        cloud ?: local
    }

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private val searchResultsFlow: StateFlow<List<ChapterSearchResult>> = combine(
        _chapters,
        _searchQuery
    ) { chapters, query -> chapters to query }
        .debounce { (_, query) -> if (query.isBlank()) 0L else 180L }
        .mapLatest { (chapters, query) ->
            if (query.isBlank() || chapters.isEmpty()) emptyList()
            else bookRepo.searchChapters(chapters, query)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val cloudBundle = combine(
        mergedPrefsFlow,
        _cloudPrefsLoaded,
        safeCompletedDays,
        safeMeasurements,
        combine(safeBookmarks, safeProgress) { bm, pr -> bm to pr }
    ) { prefs, cloudLoaded, days, meas, bmPr ->
        CloudBundle(prefs, cloudLoaded, days, meas, bmPr.first, bmPr.second)
    }

    private val mediaBundle = combine(
        safeSharedPdfs,
        safeSharedVideos,
        safeSharedCourses,
        _downloadingSharedPdfId,
        _pdfDownloadProgress
    ) { pdfs, videos, courses, dlId, dlProg ->
        MediaBundle(pdfs, videos, courses, dlId, dlProg)
    }

    private val walletBundle = combine(
        safePaymentSettings,
        safeWallet,
        safePurchases,
        safeTopUpRequests,
        combine(_isSubmittingTopUp, _isPurchasing, _isWalletSheetOpen, _paywallTarget) { sub, pur, open, target ->
            WalletOverlay(sub, pur, open, target)
        }
    ) { payCfg, wallet, purchases, reqs, wOverlay ->
        WalletBundle(payCfg, wallet, purchases, reqs, wOverlay)
    }

    private val bookAndPdfBundle = combine(
        combine(_activeTab, _chapters, _isLoadingBook, _searchQuery, _showBookmarksOnly) { tab, ch, load, q, bmOnly ->
            BookUiCore(tab, ch, load, q, bmOnly)
        },
        searchResultsFlow,
        combine(_openReaderChapterId, _openPdfId, _isImportingPdf, _isUploadingMedia, _mediaUploadProgress) { chId, pdfId, imp, up, prog ->
            PdfUiCore(chId, pdfId, imp, up, prog)
        },
        pdfRepo.pdfsFlow
    ) { uiCore, results, pdfCore, localPdfs ->
        BookPdfBundle(uiCore, results, pdfCore, localPdfs)
    }

    private val overlayBundle = combine(
        _isTimerOpen,
        _activeGuideModal,
        combine(_isAdminStudioOpen, _adminStudioInitialType) { open, type -> open to type },
        _pendingTrainingCourse,
        _toastMessage
    ) { timerOpen, guideId, studio, pendingCourse, toast ->
        OverlayBundle(timerOpen, guideId, studio.first, studio.second, pendingCourse, toast)
    }

    val uiState: StateFlow<MainUiState> = combine(
        cloudBundle,
        mediaBundle,
        walletBundle,
        bookAndPdfBundle,
        overlayBundle
    ) { cloud, media, wallet, bp, overlay ->
        MainUiState(
            userId = currentUserId,
            activeTab = bp.uiCore.tab,
            prefs = cloud.prefs,
            cloudPrefsLoaded = cloud.cloudLoaded,
            completedDayKeys = cloud.dayKeys,
            measurements = cloud.measurements,
            bookmarkedChapterIds = cloud.bookmarkIds,
            readingProgress = cloud.progressMap,
            userPdfs = bp.localPdfs,
            sharedPdfs = media.pdfs,
            sharedVideos = media.videos,
            sharedCourses = media.courses,
            paymentSettings = wallet.payCfg,
            wallet = wallet.wallet,
            purchases = wallet.purchases,
            topUpRequests = wallet.topUpRequests,
            isCloudinaryConfigured = cloudinaryRepo.isConfigured,
            isImportingPdf = bp.pdfCore.importing,
            isUploadingMedia = bp.pdfCore.uploading,
            mediaUploadProgress = bp.pdfCore.uploadProgress,
            isSubmittingTopUp = wallet.overlay.submitting,
            isPurchasing = wallet.overlay.purchasing,
            downloadingSharedPdfId = media.downloadingId,
            pdfDownloadProgress = media.downloadProgress,
            openPdfId = bp.pdfCore.openPdfId,
            chapters = bp.uiCore.chapters,
            isLoadingBook = bp.uiCore.loading,
            searchQuery = bp.uiCore.query,
            searchResults = if (bp.uiCore.query.isBlank()) emptyList() else bp.results,
            showBookmarksOnly = bp.uiCore.bookmarksOnly,
            openReaderChapterId = bp.pdfCore.openChapterId,
            isTimerOpen = overlay.timerOpen,
            activeGuideModal = overlay.guideId,
            isAdminStudioOpen = overlay.studioOpen,
            adminStudioInitialType = overlay.studioType,
            isWalletSheetOpen = wallet.overlay.walletOpen,
            paywallTarget = wallet.overlay.paywallTarget,
            pendingTrainingCourse = overlay.pendingCourse,
            toastMessage = overlay.toast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(
            userId = currentUserId,
            isCloudinaryConfigured = cloudinaryRepo.isConfigured
        )
    )

    init {
        viewModelScope.launch {
            _chapters.value = bookRepo.loadChapters()
            _isLoadingBook.value = false
        }
        viewModelScope.launch {
            cloudRepo.saveFullPrefsIfMissing(uiState.value.prefs)
        }
        viewModelScope.launch {
            cloudRepo.ensureWalletInitialized()
        }
    }

    private fun currentStrings() = stringsFor(uiState.value.prefs.language)
    private fun currentExtended() = extendedStringsFor(uiState.value.prefs.language)
    private fun currentWalletStrings() = walletStringsFor(uiState.value.prefs.language)

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun openGuide(topicId: GuideTopicId) {
        _activeGuideModal.value = topicId
    }

    fun closeGuide() {
        _activeGuideModal.value = null
    }

    fun openAdminStudio(initialType: UploadContentType = UploadContentType.PDF) {
        _adminStudioInitialType.value = initialType
        _isAdminStudioOpen.value = true
    }

    fun closeAdminStudio() {
        _isAdminStudioOpen.value = false
    }

    fun openWalletSheet() {
        _isWalletSheetOpen.value = true
    }

    fun closeWalletSheet() {
        _isWalletSheetOpen.value = false
    }

    fun closePaywall() {
        _paywallTarget.value = null
    }

    fun openTopUpFromPaywall() {
        _paywallTarget.value = null
        _isWalletSheetOpen.value = true
    }

    fun openPaywallForVideo(video: SharedVideoItem) {
        if (!isAdmin && !uiState.value.prefs.isAdult && video.isAdultContent) {
            _toastMessage.value = currentExtended().adultBlockedToast
            return
        }
        _paywallTarget.value = PaywallTarget(
            itemType = UploadContentType.VIDEO,
            itemId = video.id,
            title = video.title,
            previewText = video.previewText.ifBlank { video.description },
            priceKgs = video.priceKgs,
            coverThumbBase64 = video.coverThumbBase64,
            language = video.language,
            isAdultContent = video.isAdultContent
        )
    }

    fun openPaywallForCourse(course: SharedCourseItem) {
        if (!isAdmin && !uiState.value.prefs.isAdult && course.isAdultContent) {
            _toastMessage.value = currentExtended().adultBlockedToast
            return
        }
        _paywallTarget.value = PaywallTarget(
            itemType = UploadContentType.COURSE,
            itemId = course.id,
            title = course.title,
            previewText = course.previewText.ifBlank { course.summary },
            priceKgs = course.priceKgs,
            coverThumbBase64 = course.imageThumbBase64,
            language = course.language,
            isAdultContent = course.isAdultContent
        )
    }

    fun openCourseOnTrainingTab(course: SharedCourseItem) {
        val unlocked = isAdmin || course.priceKgs == 0 ||
            uiState.value.purchasedKeys.contains(PurchaseItem.keyFor(UploadContentType.COURSE, course.id))
        if (!unlocked) {
            openPaywallForCourse(course)
            return
        }
        _pendingTrainingCourse.value = course
        _activeTab.value = AppTab.TRAINING
    }

    fun clearPendingTrainingCourse() {
        _pendingTrainingCourse.value = null
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun acceptDisclaimer() {
        viewModelScope.launch {
            prefsRepo.setDisclaimerAccepted(true)
            cloudRepo.updatePrefsField(
                mapOf("disclaimerAccepted" to true),
                uiState.value.prefs.copy(disclaimerAccepted = true)
            )
        }
    }

    // Onboarding & Profile
    fun completeOnboarding(
        language: AppLanguage,
        displayName: String,
        age: Int,
        country: String,
        region: String,
        city: String,
        address: String
    ) {
        viewModelScope.launch {
            val safeAge = age.coerceIn(10, 120)
            prefsRepo.saveProfile(
                language = language,
                displayName = displayName,
                age = safeAge,
                country = country,
                region = region,
                city = city,
                address = address,
                onboardingCompleted = true
            )
            val updated = uiState.value.prefs.copy(
                language = language,
                displayName = displayName.trim().take(80),
                age = safeAge,
                country = country.trim().take(80),
                region = region.trim().take(80),
                city = city.trim().take(80),
                address = address.trim().take(160),
                onboardingCompleted = true
            )
            cloudRepo.updatePrefsField(
                mapOf(
                    "language" to language.name,
                    "displayName" to updated.displayName,
                    "age" to safeAge.toLong(),
                    "country" to updated.country,
                    "region" to updated.region,
                    "city" to updated.city,
                    "address" to updated.address,
                    "onboardingCompleted" to true
                ),
                updated
            )
        }
    }

    fun updateProfile(
        displayName: String,
        age: Int,
        country: String,
        region: String,
        city: String,
        address: String
    ) {
        viewModelScope.launch {
            val lang = uiState.value.prefs.language
            val safeAge = age.coerceIn(10, 120)
            prefsRepo.saveProfile(
                language = lang,
                displayName = displayName,
                age = safeAge,
                country = country,
                region = region,
                city = city,
                address = address,
                onboardingCompleted = true
            )
            val updated = uiState.value.prefs.copy(
                displayName = displayName.trim().take(80),
                age = safeAge,
                country = country.trim().take(80),
                region = region.trim().take(80),
                city = city.trim().take(80),
                address = address.trim().take(160),
                onboardingCompleted = true
            )
            cloudRepo.updatePrefsField(
                mapOf(
                    "displayName" to updated.displayName,
                    "age" to safeAge.toLong(),
                    "country" to updated.country,
                    "region" to updated.region,
                    "city" to updated.city,
                    "address" to updated.address,
                    "onboardingCompleted" to true
                ),
                updated
            )
            _toastMessage.value = extendedStringsFor(lang).profileSavedToast
        }
    }

    // Wallet & Purchases
    fun submitTopUpRequest(
        bank: TopUpBank,
        amountKgs: Int,
        senderPhone: String,
        receiptUri: Uri?,
        note: String
    ) {
        if (_isSubmittingTopUp.value) return
        viewModelScope.launch {
            _isSubmittingTopUp.value = true
            var receiptUrl = ""
            var receiptThumb = ""
            if (receiptUri != null) {
                receiptThumb = cloudinaryRepo.createTinyImageThumbBase64(receiptUri, maxWidthPx = 360, quality = 60)
                if (cloudinaryRepo.isConfigured) {
                    val compressed = cloudinaryRepo.createCompressedImageFile(receiptUri, maxSidePx = 1080, quality = 75).getOrNull()
                    if (compressed != null) {
                        val uploaded = cloudinaryRepo.uploadRawFile(compressed, "image/jpeg", "mashyguu_receipts")
                        receiptUrl = uploaded.getOrNull()?.secureUrl.orEmpty()
                        compressed.delete()
                    }
                }
            }
            val displayName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
            val res = cloudRepo.submitTopUpRequest(
                userName = displayName,
                userEmail = userEmail,
                bank = bank,
                amountKgs = amountKgs,
                senderPhone = senderPhone,
                receiptUrl = receiptUrl,
                receiptThumbBase64 = receiptThumb,
                note = note
            )
            _isSubmittingTopUp.value = false
            if (res.isSuccess) {
                _toastMessage.value = currentWalletStrings().topUpSubmittedToast
            } else {
                _toastMessage.value = currentExtended().studioUploadFailed
            }
        }
    }

    fun confirmPurchase() {
        val target = _paywallTarget.value ?: return
        if (_isPurchasing.value) return
        viewModelScope.launch {
            _isPurchasing.value = true
            val res = cloudRepo.purchaseItemAtomically(target)
            _isPurchasing.value = false
            if (res.isSuccess) {
                _paywallTarget.value = null
                _toastMessage.value = currentWalletStrings().paywallPurchasedToast(target.title)
                when (target.itemType) {
                    UploadContentType.PDF -> uiState.value.sharedPdfs.find { it.id == target.itemId }?.let { openSharedPdf(it, skipLockCheck = true) }
                    UploadContentType.VIDEO -> _activeTab.value = AppTab.VIDEO
                    UploadContentType.COURSE -> uiState.value.sharedCourses.find { it.id == target.itemId }?.let {
                        _pendingTrainingCourse.value = it
                        _activeTab.value = AppTab.TRAINING
                    }
                }
            } else {
                _toastMessage.value = currentWalletStrings().paywallPurchaseFailedToast
            }
        }
    }

    fun savePaymentSettings(settings: PaymentSettings) {
        viewModelScope.launch {
            val res = cloudRepo.savePaymentSettings(settings)
            if (res.isSuccess) {
                _toastMessage.value = currentWalletStrings().studioRequisitesSavedToast
            }
        }
    }

    fun approveTopUpRequest(request: TopUpRequestItem) {
        viewModelScope.launch {
            val res = cloudRepo.approveTopUpRequest(request)
            if (res.isSuccess) {
                _toastMessage.value = currentWalletStrings().studioApprovedToast(request.amountKgs)
            }
        }
    }

    fun rejectTopUpRequest(request: TopUpRequestItem) {
        viewModelScope.launch {
            val res = cloudRepo.rejectTopUpRequest(request)
            if (res.isSuccess) {
                _toastMessage.value = currentWalletStrings().studioRejectedToast
            }
        }
    }

    // Media inspection & Admin Cloudinary RAW uploads
    suspend fun inspectMediaUri(uri: Uri): Result<SelectedMediaInfo> =
        cloudinaryRepo.inspectMediaUri(uri)

    fun publishAdminPdf(
        pdfUri: Uri,
        imageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) {
        if (_isUploadingMedia.value) return
        viewModelScope.launch {
            _isUploadingMedia.value = true
            _mediaUploadProgress.value = 0f

            val localRes = pdfRepo.importPdf(pdfUri, title)
            if (localRes.isFailure) {
                _isUploadingMedia.value = false
                _mediaUploadProgress.value = null
                _toastMessage.value = currentStrings().pdfImportError
                return@launch
            }
            val pdf = localRes.getOrThrow()
            var coverUrl = ""
            var coverThumb = ""
            if (imageUri != null) {
                coverThumb = cloudinaryRepo.createTinyImageThumbBase64(imageUri)
                val imgFile = cloudinaryRepo.createCompressedImageFile(imageUri).getOrNull()
                if (imgFile != null) {
                    coverUrl = cloudinaryRepo.uploadRawFile(imgFile, "image/jpeg", "mashyguu_images").getOrNull()?.secureUrl.orEmpty()
                    imgFile.delete()
                }
            }
            if (coverThumb.isBlank()) coverThumb = pdfRepo.createTinyCoverBase64(pdf)

            val localPdfFile = pdfRepo.getPdfFile(pdf.fileName)
            val uploaded = cloudinaryRepo.uploadRawPdf(localPdfFile) { p -> _mediaUploadProgress.value = p }
            uploaded.onSuccess { res ->
                val publish = cloudRepo.publishSharedPdf(
                    pdfId = pdf.id,
                    title = title,
                    description = description,
                    previewText = previewText,
                    priceKgs = priceKgs,
                    secureUrl = res.secureUrl,
                    publicId = res.publicId,
                    pageCount = pdf.pageCount,
                    fileSizeBytes = res.bytes,
                    coverThumbBase64 = coverThumb,
                    coverImageUrl = coverUrl,
                    language = language,
                    isAdultContent = isAdult,
                    uploadedByName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
                )
                _isUploadingMedia.value = false
                _mediaUploadProgress.value = null
                if (publish.isSuccess) {
                    _isAdminStudioOpen.value = false
                    _toastMessage.value = currentExtended().studioPublishedToast
                } else {
                    _toastMessage.value = currentExtended().studioUploadFailed
                }
            }.onFailure { err ->
                _isUploadingMedia.value = false
                _mediaUploadProgress.value = null
                _toastMessage.value = when (err) {
                    is CloudinaryConfigurationException -> currentExtended().studioMissingSecrets
                    else -> currentExtended().studioUploadFailed
                }
            }
        }
    }

    fun publishAdminVideo(
        videoUri: Uri,
        coverImageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) {
        if (_isUploadingMedia.value) return
        viewModelScope.launch {
            _isUploadingMedia.value = true
            _mediaUploadProgress.value = 0f

            val info = cloudinaryRepo.inspectMediaUri(videoUri).getOrNull()
            val ext = info?.extension ?: "mp4"
            val mime = info?.mimeType?.ifBlank { "video/mp4" } ?: "video/mp4"
            val tempVideo = cloudinaryRepo.copyUriToTempFile(videoUri, "vid", ext).getOrNull()
            if (tempVideo == null) {
                _isUploadingMedia.value = false
                _mediaUploadProgress.value = null
                _toastMessage.value = currentExtended().studioUploadFailed
                return@launch
            }

            var coverUrl = ""
            var coverThumb = ""
            if (coverImageUri != null) {
                coverThumb = cloudinaryRepo.createTinyImageThumbBase64(coverImageUri)
                val imgFile = cloudinaryRepo.createCompressedImageFile(coverImageUri).getOrNull()
                if (imgFile != null) {
                    coverUrl = cloudinaryRepo.uploadRawFile(imgFile, "image/jpeg", "mashyguu_images").getOrNull()?.secureUrl.orEmpty()
                    imgFile.delete()
                }
            }

            val uploaded = cloudinaryRepo.uploadRawFile(tempVideo, mime, "mashyguu_videos") { p ->
                _mediaUploadProgress.value = p
            }
            tempVideo.delete()

            uploaded.onSuccess { res ->
                val videoId = "vid_${UUID.randomUUID().toString().take(12)}"
                val publish = cloudRepo.publishSharedVideo(
                    videoId = videoId,
                    title = title,
                    description = description,
                    previewText = previewText,
                    priceKgs = priceKgs,
                    videoUrl = res.secureUrl,
                    videoPublicId = res.publicId,
                    coverImageUrl = coverUrl,
                    coverThumbBase64 = coverThumb,
                    fileSizeBytes = res.bytes,
                    durationSec = 0,
                    language = language,
                    isAdultContent = isAdult,
                    uploadedByName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
                )
                _isUploadingMedia.value = false
                _mediaUploadProgress.value = null
                if (publish.isSuccess) {
                    _isAdminStudioOpen.value = false
                    _toastMessage.value = currentExtended().studioPublishedToast
                } else {
                    _toastMessage.value = currentExtended().studioUploadFailed
                }
            }.onFailure { err ->
                _isUploadingMedia.value = false
                _mediaUploadProgress.value = null
                _toastMessage.value = when (err) {
                    is CloudinaryConfigurationException -> currentExtended().studioMissingSecrets
                    else -> currentExtended().studioUploadFailed
                }
            }
        }
    }

    fun publishAdminCourse(
        imageUri: Uri?,
        title: String,
        summary: String,
        previewText: String,
        priceKgs: Int,
        instructions: String,
        category: String,
        durationMinutes: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) {
        if (_isUploadingMedia.value) return
        viewModelScope.launch {
            _isUploadingMedia.value = true
            _mediaUploadProgress.value = 0f

            var imageUrl = ""
            var imagePublicId = ""
            var imageThumb = ""
            if (imageUri != null) {
                imageThumb = cloudinaryRepo.createTinyImageThumbBase64(imageUri)
                val imgFile = cloudinaryRepo.createCompressedImageFile(imageUri).getOrNull()
                if (imgFile != null) {
                    val uploaded = cloudinaryRepo.uploadRawFile(imgFile, "image/jpeg", "mashyguu_images") { p ->
                        _mediaUploadProgress.value = p
                    }
                    imgFile.delete()
                    uploaded.onSuccess {
                        imageUrl = it.secureUrl
                        imagePublicId = it.publicId
                    }.onFailure {
                        _isUploadingMedia.value = false
                        _mediaUploadProgress.value = null
                        _toastMessage.value = currentExtended().studioUploadFailed
                        return@launch
                    }
                }
            }

            val courseId = "crs_${UUID.randomUUID().toString().take(12)}"
            val publish = cloudRepo.publishSharedCourse(
                courseId = courseId,
                title = title,
                summary = summary,
                previewText = previewText,
                priceKgs = priceKgs,
                instructions = instructions,
                durationMinutes = durationMinutes,
                category = category,
                imageUrl = imageUrl,
                imagePublicId = imagePublicId,
                imageThumbBase64 = imageThumb,
                language = language,
                isAdultContent = isAdult,
                uploadedByName = uiState.value.prefs.displayName.ifBlank { userEmail.substringBefore("@") }
            )
            _isUploadingMedia.value = false
            _mediaUploadProgress.value = null
            if (publish.isSuccess) {
                _isAdminStudioOpen.value = false
                _toastMessage.value = currentExtended().studioPublishedToast
            } else {
                _toastMessage.value = currentExtended().studioUploadFailed
            }
        }
    }

    // PDF Library (private on-device + shared cached)
    fun getPdfThumbFile(thumbFileName: String): File? = pdfRepo.getThumbFile(thumbFileName)
    fun isSharedPdfCached(sharedId: String): Boolean = pdfRepo.hasSharedCache(sharedId)

    fun importPrivatePdf(uri: Uri) {
        if (_isImportingPdf.value) return
        viewModelScope.launch {
            _isImportingPdf.value = true
            val res = pdfRepo.importPdf(uri, null)
            _isImportingPdf.value = false
            res.onSuccess { pdf ->
                _toastMessage.value = currentStrings().pdfImportSuccess(pdf.title)
                _openPdfId.value = pdf.id
            }.onFailure {
                _toastMessage.value = currentStrings().pdfImportError
            }
        }
    }

    fun openSharedPdf(shared: SharedPdfItem, skipLockCheck: Boolean = false) {
        if (!isAdmin && !uiState.value.prefs.isAdult && shared.isAdultContent) {
            _toastMessage.value = currentExtended().adultBlockedToast
            return
        }
        if (!skipLockCheck && !isAdmin && shared.priceKgs > 0 &&
            !uiState.value.purchasedKeys.contains(PurchaseItem.keyFor(UploadContentType.PDF, shared.id))
        ) {
            _paywallTarget.value = PaywallTarget(
                itemType = UploadContentType.PDF,
                itemId = shared.id,
                title = shared.title,
                previewText = shared.previewText.ifBlank { shared.description },
                priceKgs = shared.priceKgs,
                coverThumbBase64 = shared.coverThumbBase64,
                language = shared.language,
                isAdultContent = shared.isAdultContent
            )
            return
        }
        val localId = "cloud_${shared.id}"
        val existingLocal = uiState.value.userPdfs.find { it.id == localId }
        if (existingLocal != null && pdfRepo.hasSharedCache(shared.id)) {
            _openReaderChapterId.value = null
            _openPdfId.value = localId
            return
        }
        if (_downloadingSharedPdfId.value != null) return
        viewModelScope.launch {
            val cacheFile = pdfRepo.getSharedCacheFile(shared.id)
            if (cacheFile.exists() && cacheFile.length() > 0L) {
                val registered = pdfRepo.registerSharedPdfCache(shared, cacheFile)
                _openReaderChapterId.value = null
                _openPdfId.value = registered.id
                return@launch
            }
            _downloadingSharedPdfId.value = shared.id
            _pdfDownloadProgress.value = 0f
            val dl = cloudinaryRepo.downloadPdfToFile(shared.secureUrl, cacheFile) { p ->
                _pdfDownloadProgress.value = p
            }
            dl.onSuccess { file ->
                val registered = pdfRepo.registerSharedPdfCache(shared, file)
                _downloadingSharedPdfId.value = null
                _pdfDownloadProgress.value = 0f
                _openReaderChapterId.value = null
                _openPdfId.value = registered.id
            }.onFailure {
                _downloadingSharedPdfId.value = null
                _pdfDownloadProgress.value = 0f
                _toastMessage.value = currentStrings().downloadPdfFailed
            }
        }
    }

    fun deleteSharedPdf(shared: SharedPdfItem) {
        viewModelScope.launch {
            val localId = "cloud_${shared.id}"
            if (_openPdfId.value == localId) _openPdfId.value = null
            val res = cloudRepo.deleteSharedPdf(shared.id)
            if (res.isSuccess) {
                pdfRepo.removeSharedCache(shared.id)
                _toastMessage.value = currentStrings().sharedDeletedToast
            }
        }
    }

    private fun videoCacheExt(videoUrl: String): String =
        videoUrl.substringAfterLast('.', "mp4").substringBefore('?').lowercase()
            .filter { it.isLetterOrDigit() }.ifBlank { "mp4" }

    fun isVideoCached(videoId: String): Boolean {
        val v = uiState.value.sharedVideos.find { it.id == videoId } ?: return false
        return cloudinaryRepo.hasMediaCache("vid_${v.id}", videoCacheExt(v.videoUrl))
    }

    suspend fun ensureVideoCached(video: SharedVideoItem, onProgress: (Float) -> Unit): Result<File> {
        val ext = videoCacheExt(video.videoUrl)
        val cacheFile = cloudinaryRepo.getMediaCacheFile("vid_${video.id}", ext)
        if (cacheFile.exists() && cacheFile.length() > 0L) {
            onProgress(1f)
            return Result.success(cacheFile)
        }
        return cloudinaryRepo.downloadRawMediaToFile(video.videoUrl, cacheFile, validatePdfHeader = false, onProgress = onProgress)
    }

    fun deleteSharedVideo(video: SharedVideoItem) {
        viewModelScope.launch {
            val res = cloudRepo.deleteSharedVideo(video.id)
            if (res.isSuccess) {
                cloudinaryRepo.removeMediaCache("vid_${video.id}", videoCacheExt(video.videoUrl))
                _toastMessage.value = currentExtended().videoDeletedToast
            }
        }
    }

    fun deleteSharedCourse(course: SharedCourseItem) {
        viewModelScope.launch {
            val res = cloudRepo.deleteSharedCourse(course.id)
            if (res.isSuccess) {
                _toastMessage.value = currentExtended().courseDeletedToast
            }
        }
    }

    fun openPdf(pdfId: String) {
        _openReaderChapterId.value = null
        _openPdfId.value = pdfId
    }

    fun closePdfReader() {
        _openPdfId.value = null
    }

    suspend fun renderPdfPage(pdf: UserPdfEntity, pageIndex: Int, targetWidthPx: Int): Bitmap? =
        pdfRepo.renderPage(pdf, pageIndex, targetWidthPx)

    fun updatePdfPage(pdfId: String, pageIndex: Int) {
        viewModelScope.launch { pdfRepo.updateCurrentPage(pdfId, pageIndex) }
    }

    fun togglePdfBookmark(pdf: UserPdfEntity, pageIndex: Int) {
        viewModelScope.launch {
            val before = pdf.bookmarkedPages.contains(pageIndex)
            pdfRepo.toggleBookmarkPage(pdf, pageIndex)
            _toastMessage.value = if (before) currentStrings().bookmarkRemovedToast else currentStrings().bookmarkAddedToast
        }
    }

    fun deletePdf(pdf: UserPdfEntity) {
        viewModelScope.launch {
            if (_openPdfId.value == pdf.id) _openPdfId.value = null
            pdfRepo.deletePdf(pdf)
            _toastMessage.value = currentStrings().pdfDeletedToast
        }
    }

    // Built-in Book & Reader
    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun toggleBookmarksFilter(onlyBookmarks: Boolean) {
        _showBookmarksOnly.value = onlyBookmarks
    }

    fun openChapter(chapterId: String) {
        _openPdfId.value = null
        _openReaderChapterId.value = chapterId
        viewModelScope.launch {
            prefsRepo.setLastChapterId(chapterId)
            cloudRepo.updatePrefsField(
                mapOf("lastReadChapterId" to chapterId.take(64)),
                uiState.value.prefs.copy(lastReadChapterId = chapterId)
            )
        }
    }

    fun closeReader() {
        _openReaderChapterId.value = null
    }

    fun toggleBookmark(chapterId: String) {
        val current = uiState.value.bookmarkedChapterIds.contains(chapterId)
        viewModelScope.launch {
            val res = cloudRepo.setBookmark(chapterId, !current)
            if (res.isSuccess) {
                _toastMessage.value = if (current) currentStrings().bookmarkRemovedToast else currentStrings().bookmarkAddedToast
            }
        }
    }

    fun saveReadingPosition(chapterId: String, lastBlockIndex: Int, totalBlocks: Int) {
        val currentStored = uiState.value.readingProgress[chapterId]?.lastBlockIndex
        if (currentStored == lastBlockIndex) return
        val nextPair = chapterId to lastBlockIndex
        if (lastSavedProgress == nextPair) return
        lastSavedProgress = nextPair
        viewModelScope.launch {
            cloudRepo.saveReadingProgress(chapterId, lastBlockIndex, totalBlocks)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(language)
            cloudRepo.updatePrefsField(
                mapOf("language" to language.name),
                uiState.value.prefs.copy(language = language)
            )
        }
    }

    fun setReaderFontSize(sizeSp: Float) {
        val safe = sizeSp.coerceIn(13f, 24f)
        viewModelScope.launch {
            prefsRepo.setReaderFontSize(safe)
            cloudRepo.updatePrefsField(mapOf("readerFontSizeSp" to safe.toDouble()), uiState.value.prefs.copy(readerFontSizeSp = safe))
        }
    }

    fun setReaderTheme(theme: ReaderThemeMode) {
        viewModelScope.launch {
            prefsRepo.setReaderTheme(theme)
            cloudRepo.updatePrefsField(mapOf("readerTheme" to theme.name), uiState.value.prefs.copy(readerTheme = theme))
        }
    }

    fun setReaderUseSerif(useSerif: Boolean) {
        viewModelScope.launch {
            prefsRepo.setReaderUseSerif(useSerif)
            cloudRepo.updatePrefsField(mapOf("readerUseSerif" to useSerif), uiState.value.prefs.copy(readerUseSerif = useSerif))
        }
    }

    fun setReaderLineSpacing(spacing: ReaderLineSpacing) {
        viewModelScope.launch {
            prefsRepo.setReaderLineSpacing(spacing)
            cloudRepo.updatePrefsField(mapOf("readerLineSpacing" to spacing.name), uiState.value.prefs.copy(readerLineSpacing = spacing))
        }
    }

    // Schedule & Journal
    fun toggleScheduleDay(weekNumber: Int, dayIndex: Int) {
        val key = "w${weekNumber}_d${dayIndex}"
        val done = uiState.value.completedDayKeys.contains(key)
        viewModelScope.launch { cloudRepo.setCompletedDay(key, weekNumber, dayIndex, !done) }
    }

    fun addMeasurement(lengthCm: Float, girthCm: Float, note: String) {
        viewModelScope.launch {
            val res = cloudRepo.addMeasurement(lengthCm, girthCm, note)
            if (res.isSuccess) _toastMessage.value = currentStrings().measurementSavedToast
        }
    }

    fun deleteMeasurement(id: String) {
        viewModelScope.launch {
            val res = cloudRepo.deleteMeasurement(id)
            if (res.isSuccess) _toastMessage.value = currentStrings().measurementDeletedToast
        }
    }

    // Theme & Settings
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
            cloudRepo.updatePrefsField(mapOf("themeMode" to mode.name), uiState.value.prefs.copy(themeMode = mode))
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setSoundEnabled(enabled)
            cloudRepo.updatePrefsField(mapOf("soundEnabled" to enabled), uiState.value.prefs.copy(soundEnabled = enabled))
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setVibrationEnabled(enabled)
            cloudRepo.updatePrefsField(mapOf("vibrationEnabled" to enabled), uiState.value.prefs.copy(vibrationEnabled = enabled))
        }
    }

    fun resetAllData() {
        lastSavedProgress = null
        viewModelScope.launch {
            val res = cloudRepo.clearAllUserData()
            if (res.isSuccess) _toastMessage.value = currentStrings().dataClearedToast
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
            if (current.isBreathingMode) startBreathingJob()
            else {
                if (current.secondsLeft <= 0) resetTimer()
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
            _timerState.value = current.copy(secondsLeft = total, totalSeconds = total, isRunning = false, sessionCompleted = false)
        }
    }

    fun logCompletedSession() {
        viewModelScope.launch {
            val existing = uiState.value.completedDayKeys
            val lang = uiState.value.prefs.language
            val s = stringsFor(lang)
            var marked: Pair<Int, Int>? = null
            outer@ for (week in ProgramContent.WEEKS) {
                for (day in week.workoutDayIndices.sorted()) {
                    val key = "w${week.weekNumber}_d$day"
                    if (key !in existing) {
                        cloudRepo.setCompletedDay(key, week.weekNumber, day, true)
                        marked = week.weekNumber to day
                        break@outer
                    }
                }
            }
            _toastMessage.value = if (marked != null) {
                s.timerLoggedToast(marked.first, LocalizedContent.dayShortNames(lang)[marked.second])
            } else {
                s.timerAllDoneToast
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
                            it.copy(activeStepIndex = nextIdx, secondsLeft = nextTotal, totalSeconds = nextTotal, isRunning = true)
                        }
                    } else {
                        playCue(isFinal = true)
                        _timerState.update { it.copy(secondsLeft = 0, isRunning = false, sessionCompleted = true) }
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
                    val nextCycles = if (st.breathingPhase == BreathingPhase.EXHALE) st.breathingCycleCount + 1 else st.breathingCycleCount
                    playCue(isFinal = false)
                    _timerState.update {
                        it.copy(breathingPhase = nextPhase, breathingSecondsLeft = nextPhase.durationSec, breathingCycleCount = nextCycles)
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
        if (!prefs.soundEnabled && !prefs.vibrationEnabled) return
        viewModelScope.launch(Dispatchers.Default) {
            if (prefs.soundEnabled) {
                runCatching {
                    val tone = if (isFinal) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP
                    val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
                    tg.startTone(tone, if (isFinal) 420 else 200)
                    delay(600)
                    runCatching { tg.release() }
                }
            }
            if (prefs.vibrationEnabled) {
                runCatching {
                    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        (app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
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

    private data class CloudBundle(
        val prefs: UserPrefs,
        val cloudLoaded: Boolean,
        val dayKeys: Set<String>,
        val measurements: List<MeasurementItem>,
        val bookmarkIds: Set<String>,
        val progressMap: Map<String, ReadingProgressItem>
    )

    private data class MediaBundle(
        val pdfs: List<SharedPdfItem>,
        val videos: List<SharedVideoItem>,
        val courses: List<SharedCourseItem>,
        val downloadingId: String?,
        val downloadProgress: Float
    )

    private data class WalletOverlay(
        val submitting: Boolean,
        val purchasing: Boolean,
        val walletOpen: Boolean,
        val paywallTarget: PaywallTarget?
    )

    private data class WalletBundle(
        val payCfg: PaymentSettings,
        val wallet: WalletAccount,
        val purchases: List<PurchaseItem>,
        val topUpRequests: List<TopUpRequestItem>,
        val overlay: WalletOverlay
    )

    private data class BookUiCore(
        val tab: AppTab,
        val chapters: List<BookChapter>,
        val loading: Boolean,
        val query: String,
        val bookmarksOnly: Boolean
    )

    private data class PdfUiCore(
        val openChapterId: String?,
        val openPdfId: String?,
        val importing: Boolean,
        val uploading: Boolean,
        val uploadProgress: Float?
    )

    private data class BookPdfBundle(
        val uiCore: BookUiCore,
        val results: List<ChapterSearchResult>,
        val pdfCore: PdfUiCore,
        val localPdfs: List<UserPdfEntity>
    )

    private data class OverlayBundle(
        val timerOpen: Boolean,
        val guideId: GuideTopicId?,
        val studioOpen: Boolean,
        val studioType: UploadContentType,
        val pendingCourse: SharedCourseItem?,
        val toast: String?
    )

    class Factory(
        private val application: Application,
        private val userId: String,
        private val userEmail: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = AppDatabase.getInstance(application)
            return AppViewModel(
                app = application,
                currentUserId = userId,
                userEmail = userEmail,
                prefsRepo = PreferencesRepository(application),
                bookRepo = BookRepository(application),
                cloudRepo = CloudSyncRepository(application),
                pdfRepo = PdfLibraryRepository(application, db.wellnessDao()),
                cloudinaryRepo = CloudinaryPdfRepository(application)
            ) as T
        }
    }
}

package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ADMIN_EMAIL
import com.example.data.AppTab
import com.example.data.BookLibraryThemes
import com.example.data.LocalExtendedStrings
import com.example.data.LocalizedContent
import com.example.data.PurchaseItem
import com.example.data.TopUpStatus
import com.example.data.UploadContentType
import com.example.ui.components.AdminUploadSheet
import com.example.ui.components.GuideDetailSheet
import com.example.ui.components.PurchasePaywallSheet
import com.example.ui.components.WalletTopUpSheet
import com.example.ui.screens.BookLibraryScreen
import com.example.ui.screens.BookReaderScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.screens.TrainingScreen
import com.example.ui.screens.VideoShortsScreen

@Composable
fun MashyguuApp(
    viewModel: AppViewModel,
    userEmail: String,
    userDisplayName: String,
    onSignOut: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val ex = LocalExtendedStrings.current

    val isAdmin = remember(userEmail) { userEmail.equals(ADMIN_EMAIL, ignoreCase = true) }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    // Wait briefly for cloud prefs before flashing Onboarding to returning users
    if (!uiState.cloudPrefsLoaded && !uiState.prefs.onboardingCompleted) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    // Mandatory 3-step onboarding right after Google Sign-In
    if (uiState.cloudPrefsLoaded && !uiState.prefs.onboardingCompleted) {
        OnboardingScreen(
            initialLanguage = uiState.prefs.language,
            initialName = uiState.prefs.displayName.ifBlank { userDisplayName },
            onLanguagePreviewChange = { viewModel.setLanguage(it) },
            onComplete = { lang, name, age, country, region, city, address ->
                viewModel.completeOnboarding(lang, name, age, country, region, city, address)
            }
        )
        return
    }

    val lang = uiState.prefs.language
    val isAdult = isAdmin || uiState.prefs.isAdult
    val purchasedIds = remember(uiState.purchases) { uiState.purchasedKeys }
    val pendingTopUpCount = remember(uiState.topUpRequests) {
        uiState.topUpRequests.count { it.status == TopUpStatus.PENDING }
    }

    // Strict language + 18+ age partitioning across all tabs
    val visiblePdfs = remember(uiState.sharedPdfs, lang, isAdult) {
        uiState.sharedPdfs.filter { it.language == lang && (isAdult || !it.isAdultContent) }
    }
    val visibleVideos = remember(uiState.sharedVideos, lang, isAdult) {
        uiState.sharedVideos.filter { it.language == lang && (isAdult || !it.isAdultContent) }
    }
    val visibleCourses = remember(uiState.sharedCourses, lang, isAdult) {
        uiState.sharedCourses.filter { it.language == lang && (isAdult || !it.isAdultContent) }
    }

    val localizedChapters = remember(lang, uiState.chapters) {
        BookLibraryThemes.chaptersForLanguage(lang, uiState.chapters)
    }

    val openChapter = remember(uiState.openReaderChapterId, localizedChapters) {
        uiState.openReaderChapterId?.let { id -> localizedChapters.find { it.id == id } }
    }
    val openPdf = remember(uiState.openPdfId, uiState.userPdfs) {
        uiState.openPdfId?.let { id -> uiState.userPdfs.find { it.id == id } }
    }

    val isFullScreenOverlay = openPdf != null || openChapter != null || uiState.isTimerOpen

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            openPdf != null -> {
                key(openPdf.id) {
                    PdfReaderScreen(
                        pdf = openPdf,
                        readerTheme = uiState.prefs.readerTheme,
                        renderPage = { pageIdx, widthPx -> viewModel.renderPdfPage(openPdf, pageIdx, widthPx) },
                        onPageChanged = { pageIdx -> viewModel.updatePdfPage(openPdf.id, pageIdx) },
                        onToggleBookmark = { pageIdx -> viewModel.togglePdfBookmark(openPdf, pageIdx) },
                        onBack = { viewModel.closePdfReader() }
                    )
                }
            }

            openChapter != null -> {
                key(openChapter.id) {
                    BookReaderScreen(
                        chapter = openChapter,
                        allChapters = localizedChapters,
                        prefs = uiState.prefs,
                        isBookmarked = uiState.bookmarkedChapterIds.contains(openChapter.id),
                        initialBlockIndex = uiState.readingProgress[openChapter.id]?.lastBlockIndex ?: 0,
                        onBack = { viewModel.closeReader() },
                        onOpenChapter = { viewModel.openChapter(it) },
                        onToggleBookmark = { viewModel.toggleBookmark(openChapter.id) },
                        onSaveProgress = { lastIdx, total -> viewModel.saveReadingPosition(openChapter.id, lastIdx, total) },
                        onFontSizeChange = { viewModel.setReaderFontSize(it) },
                        onReaderThemeChange = { viewModel.setReaderTheme(it) },
                        onUseSerifChange = { viewModel.setReaderUseSerif(it) },
                        onLineSpacingChange = { viewModel.setReaderLineSpacing(it) }
                    )
                }
            }

            uiState.isTimerOpen -> {
                TimerScreen(
                    timerState = timerState,
                    language = lang,
                    onSelectStep = { viewModel.selectTimerStep(it) },
                    onToggleRunning = { viewModel.toggleTimerRunning() },
                    onReset = { viewModel.resetTimer() },
                    onToggleAutoChain = { viewModel.toggleAutoChain() },
                    onLogCompleted = { viewModel.logCompletedSession() },
                    onClose = { viewModel.closeTimer() }
                )
            }

            else -> {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = uiState.activeTab == tab
                                val label = when (tab) {
                                    AppTab.HOME -> ex.tabHome
                                    AppTab.BOOK -> ex.tabBook
                                    AppTab.VIDEO -> ex.tabVideo
                                    AppTab.TRAINING -> ex.tabTraining
                                    AppTab.PROFILE -> ex.tabProfile
                                }
                                val icon = when (tab) {
                                    AppTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                                    AppTab.BOOK -> if (selected) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook
                                    AppTab.VIDEO -> if (selected) Icons.Filled.PlayCircle else Icons.Outlined.PlayCircle
                                    AppTab.TRAINING -> if (selected) Icons.Filled.FitnessCenter else Icons.Outlined.FitnessCenter
                                    AppTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Crossfade(
                        targetState = uiState.activeTab,
                        label = "mainTabs"
                    ) { tab ->
                        when (tab) {
                            AppTab.HOME -> HomeScreen(
                                uiState = uiState,
                                userDisplayName = userDisplayName,
                                isAdmin = isAdmin,
                                balanceKgs = uiState.wallet.balanceKgs,
                                purchasedIds = purchasedIds,
                                visiblePdfs = visiblePdfs,
                                visibleVideos = visibleVideos,
                                visibleCourses = visibleCourses,
                                onSelectTab = { viewModel.selectTab(it) },
                                onOpenWallet = { viewModel.openWalletSheet() },
                                onStartFullSession = { viewModel.openTimerAtStep(0, autoChain = true) },
                                onOpenBreathing = { viewModel.openBreathingTimer() },
                                onOpenSharedPdf = { viewModel.openSharedPdf(it) },
                                onOpenVideoItem = { video ->
                                    val unlocked = isAdmin || video.priceKgs == 0 ||
                                        purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.VIDEO, video.id))
                                    if (unlocked) viewModel.selectTab(AppTab.VIDEO)
                                    else viewModel.openPaywallForVideo(video)
                                },
                                onOpenVideoTab = { viewModel.selectTab(AppTab.VIDEO) },
                                onOpenAdminStudio = { viewModel.openAdminStudio(UploadContentType.PDF) },
                                onOpenCourse = { viewModel.openCourseOnTrainingTab(it) },
                                contentPadding = innerPadding
                            )

                            AppTab.BOOK -> BookLibraryScreen(
                                uiState = uiState,
                                isAdmin = isAdmin,
                                purchasedIds = purchasedIds,
                                visibleSharedPdfs = visiblePdfs,
                                thumbFileProvider = { viewModel.getPdfThumbFile(it) },
                                isSharedCached = { viewModel.isSharedPdfCached(it) },
                                onOpenAdminPdfUpload = { viewModel.openAdminStudio(UploadContentType.PDF) },
                                onImportPrivatePdf = { viewModel.importPrivatePdf(it) },
                                onOpenSharedPdf = { viewModel.openSharedPdf(it) },
                                onDeleteSharedPdf = { viewModel.deleteSharedPdf(it) },
                                onOpenPdf = { viewModel.openPdf(it) },
                                onDeletePdf = { viewModel.deletePdf(it) },
                                onSearchChange = { viewModel.updateSearchQuery(it) },
                                onFilterChange = { viewModel.toggleBookmarksFilter(it) },
                                onOpenChapter = { viewModel.openChapter(it) },
                                onToggleBookmark = { viewModel.toggleBookmark(it) },
                                contentPadding = innerPadding
                            )

                            AppTab.VIDEO -> VideoShortsScreen(
                                videos = visibleVideos,
                                isAdmin = isAdmin,
                                isAdult = isAdult,
                                purchasedIds = purchasedIds,
                                ensureVideoCached = { v, onProg -> viewModel.ensureVideoCached(v, onProg) },
                                isVideoCached = { viewModel.isVideoCached(it) },
                                onLockedVideoClick = { viewModel.openPaywallForVideo(it) },
                                onOpenAdminUpload = { viewModel.openAdminStudio(UploadContentType.VIDEO) },
                                onDeleteVideo = { viewModel.deleteSharedVideo(it) },
                                contentPadding = innerPadding
                            )

                            AppTab.TRAINING -> TrainingScreen(
                                uiState = uiState,
                                isAdmin = isAdmin,
                                purchasedIds = purchasedIds,
                                visibleCourses = visibleCourses,
                                initialSelectedCourse = uiState.pendingTrainingCourse,
                                onClearInitialCourse = { viewModel.clearPendingTrainingCourse() },
                                onLockedCourseClick = { viewModel.openPaywallForCourse(it) },
                                onStartStepTimer = { idx -> viewModel.openTimerAtStep(idx, autoChain = false) },
                                onStartFullSession = { viewModel.openTimerAtStep(0, autoChain = true) },
                                onOpenBreathing = { viewModel.openBreathingTimer() },
                                onToggleDay = { w, d -> viewModel.toggleScheduleDay(w, d) },
                                onAddMeasurement = { l, g, n -> viewModel.addMeasurement(l, g, n) },
                                onDeleteMeasurement = { id -> viewModel.deleteMeasurement(id) },
                                onOpenAdminUpload = { viewModel.openAdminStudio(UploadContentType.COURSE) },
                                onDeleteCourse = { viewModel.deleteSharedCourse(it) },
                                contentPadding = innerPadding
                            )

                            AppTab.PROFILE -> ProfileScreen(
                                uiState = uiState,
                                userEmail = userEmail,
                                userDisplayName = userDisplayName,
                                isAdmin = isAdmin,
                                balanceKgs = uiState.wallet.balanceKgs,
                                pendingTopUpCount = pendingTopUpCount,
                                onOpenWallet = { viewModel.openWalletSheet() },
                                onSaveProfile = { name, age, country, region, city, address ->
                                    viewModel.updateProfile(name, age, country, region, city, address)
                                },
                                onLanguageChange = { viewModel.setLanguage(it) },
                                onThemeChange = { viewModel.setThemeMode(it) },
                                onSoundChange = { viewModel.setSoundEnabled(it) },
                                onVibrationChange = { viewModel.setVibrationEnabled(it) },
                                onOpenAdminStudio = { viewModel.openAdminStudio(UploadContentType.PDF) },
                                onResetData = { viewModel.resetAllData() },
                                onSignOut = onSignOut,
                                contentPadding = innerPadding
                            )
                        }
                    }
                }
            }
        }

        if (isFullScreenOverlay) {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
            )
        }

        uiState.activeGuideModal?.let { topicId ->
            val guideItem = LocalizedContent.guideItems(lang).find { it.id == topicId }
            if (guideItem != null) {
                GuideDetailSheet(
                    item = guideItem,
                    onDismiss = { viewModel.closeGuide() }
                )
            }
        }

        if (uiState.isWalletSheetOpen) {
            WalletTopUpSheet(
                balanceKgs = uiState.wallet.balanceKgs,
                paymentSettings = uiState.paymentSettings,
                myRequests = uiState.topUpRequests.filter { it.userId == uiState.userId },
                isSubmitting = uiState.isSubmittingTopUp,
                onSubmitRequest = { bank, amount, phone, receiptUri, note ->
                    viewModel.submitTopUpRequest(bank, amount, phone, receiptUri, note)
                },
                onDismiss = { viewModel.closeWalletSheet() }
            )
        }

        uiState.paywallTarget?.let { target ->
            PurchasePaywallSheet(
                target = target,
                balanceKgs = uiState.wallet.balanceKgs,
                isPurchasing = uiState.isPurchasing,
                onBuy = { viewModel.confirmPurchase() },
                onOpenTopUp = { viewModel.openTopUpFromPaywall() },
                onDismiss = { viewModel.closePaywall() }
            )
        }

        if (uiState.isAdminStudioOpen && isAdmin) {
            AdminUploadSheet(
                initialType = uiState.adminStudioInitialType,
                defaultLanguage = lang,
                isCloudinaryConfigured = uiState.isCloudinaryConfigured,
                uploadProgress = uiState.mediaUploadProgress,
                isUploading = uiState.isUploadingMedia,
                allPdfs = uiState.sharedPdfs,
                allVideos = uiState.sharedVideos,
                allCourses = uiState.sharedCourses,
                paymentSettings = uiState.paymentSettings,
                topUpRequests = uiState.topUpRequests,
                onInspectMedia = { viewModel.inspectMediaUri(it) },
                onPublishPdf = { pdfUri, imageUri, title, desc, preview, price, targetLang, adult ->
                    viewModel.publishAdminPdf(pdfUri, imageUri, title, desc, preview, price, targetLang, adult)
                },
                onPublishVideo = { videoUri, imageUri, title, desc, preview, price, targetLang, adult ->
                    viewModel.publishAdminVideo(videoUri, imageUri, title, desc, preview, price, targetLang, adult)
                },
                onPublishCourse = { imageUri, title, summary, preview, price, instr, cat, dur, targetLang, adult ->
                    viewModel.publishAdminCourse(imageUri, title, summary, preview, price, instr, cat, dur, targetLang, adult)
                },
                onDeletePdf = { viewModel.deleteSharedPdf(it) },
                onDeleteVideo = { viewModel.deleteSharedVideo(it) },
                onDeleteCourse = { viewModel.deleteSharedCourse(it) },
                onSavePaymentSettings = { viewModel.savePaymentSettings(it) },
                onApproveTopUp = { viewModel.approveTopUpRequest(it) },
                onRejectTopUp = { viewModel.rejectTopUpRequest(it) },
                onDismiss = { viewModel.closeAdminStudio() }
            )
        }
    }
}

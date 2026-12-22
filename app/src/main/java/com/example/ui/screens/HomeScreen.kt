package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppTab
import com.example.data.LocalAppStrings
import com.example.data.LocalExtendedStrings
import com.example.data.LocalWalletStrings
import com.example.data.ProgramContent
import com.example.data.PurchaseItem
import com.example.data.SharedCourseItem
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem
import com.example.data.UploadContentType
import com.example.ui.MainUiState
import com.example.ui.components.PillBadge
import com.example.ui.components.SectionHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(
    uiState: MainUiState,
    userDisplayName: String,
    isAdmin: Boolean,
    balanceKgs: Long,
    purchasedIds: Set<String>,
    visiblePdfs: List<SharedPdfItem>,
    visibleVideos: List<SharedVideoItem>,
    visibleCourses: List<SharedCourseItem>,
    onSelectTab: (AppTab) -> Unit,
    onOpenWallet: () -> Unit,
    onStartFullSession: () -> Unit,
    onOpenBreathing: () -> Unit,
    onOpenSharedPdf: (SharedPdfItem) -> Unit,
    onOpenVideoItem: (SharedVideoItem) -> Unit,
    onOpenVideoTab: () -> Unit,
    onOpenAdminStudio: () -> Unit,
    onOpenCourse: (SharedCourseItem) -> Unit,
    contentPadding: PaddingValues
) {
    val s = LocalAppStrings.current
    val ex = LocalExtendedStrings.current
    val w = LocalWalletStrings.current
    val completedCount = uiState.completedDayKeys.size
    val totalDays = ProgramContent.TOTAL_SCHEDULED_DAYS
    val overallProgress = (completedCount.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)
    val greetingName = uiState.prefs.displayName.ifBlank { userDisplayName.ifBlank { ex.homeDefaultName } }
    val teaserItems = remember(visiblePdfs, visibleVideos, visibleCourses) {
        buildList<HomeTeaserEntry> {
            visiblePdfs.filter { it.previewText.isNotBlank() || it.priceKgs > 0 }.take(3).forEach {
                add(
                    HomeTeaserEntry(
                        key = "t_pdf_${it.id}",
                        type = UploadContentType.PDF,
                        itemId = it.id,
                        title = it.title,
                        preview = it.previewText.ifBlank { it.description },
                        priceKgs = it.priceKgs,
                        isAdult = it.isAdultContent,
                        thumbBase64 = it.coverThumbBase64,
                        onClick = { onOpenSharedPdf(it) }
                    )
                )
            }
            visibleVideos.filter { it.previewText.isNotBlank() || it.priceKgs > 0 }.take(3).forEach {
                add(
                    HomeTeaserEntry(
                        key = "t_vid_${it.id}",
                        type = UploadContentType.VIDEO,
                        itemId = it.id,
                        title = it.title,
                        preview = it.previewText.ifBlank { it.description },
                        priceKgs = it.priceKgs,
                        isAdult = it.isAdultContent,
                        thumbBase64 = it.coverThumbBase64,
                        onClick = { onOpenVideoItem(it) }
                    )
                )
            }
            visibleCourses.filter { it.previewText.isNotBlank() || it.priceKgs > 0 }.take(3).forEach {
                add(
                    HomeTeaserEntry(
                        key = "t_crs_${it.id}",
                        type = UploadContentType.COURSE,
                        itemId = it.id,
                        title = it.title,
                        preview = it.previewText.ifBlank { it.summary },
                        priceKgs = it.priceKgs,
                        isAdult = it.isAdultContent,
                        thumbBase64 = it.imageThumbBase64,
                        onClick = { onOpenCourse(it) }
                    )
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Greeting Header + Language / Age pills
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ex.homeGreeting(greetingName.substringBefore(" ")),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (uiState.prefs.locationSummary.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                uiState.prefs.locationSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(
                            text = s.appSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .clickable(onClick = onOpenWallet)
                            .testTag("home_wallet_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.AccountBalanceWallet,
                                contentDescription = w.walletTitle,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                "$balanceKgs ${w.walletCurrency}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    PillBadge(
                        text = uiState.prefs.language.shortCode,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isAdmin) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .size(36.dp)
                                .clickable(onClick = onOpenAdminStudio)
                                .testTag("home_admin_badge_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.AdminPanelSettings,
                                    contentDescription = ex.homeAdminStudioTitle,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Distinctive Editorial Hero Banner
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(236.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_home_studio_hero_1797951427097),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF0A2421).copy(alpha = 0.90f),
                                        Color(0xFF0E3D36).copy(alpha = 0.68f),
                                        Color(0xFF0E3D36).copy(alpha = 0.14f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(22.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            PillBadge(
                                text = ex.homeHeroEyebrow,
                                containerColor = Color.White.copy(alpha = 0.18f),
                                contentColor = Color.White
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = ex.homeHeroTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = ex.homeHeroBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 3
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onStartFullSession,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF5AD1B8),
                                    contentColor = Color(0xFF042B24)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(46.dp)
                                    .testTag("home_hero_start_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.start, fontWeight = FontWeight.Bold)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.18f),
                                contentColor = Color.White,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .height(46.dp)
                                    .clickable(onClick = onOpenBreathing)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("4-7-8", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Under-18 Safety Filter Notice
        if (!uiState.prefs.isAdult && uiState.prefs.age > 0) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            ex.homeMinorFilterBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Primary Admin Content Studio Card (ONLY shown to admin account)
        if (isAdmin) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAdminStudio)
                        .testTag("home_admin_studio_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                ex.homeAdminStudioTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                ex.homeAdminStudioSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = ex.homeAdminStudioButton,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // 3 Quick Hub Tiles: Books | Videos | Training
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickPortalTile(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    title = ex.homeQuickLibrary,
                    badge = ex.homeQuickBooksCount(visiblePdfs.size),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = { onSelectTab(AppTab.BOOK) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tile_book")
                )
                QuickPortalTile(
                    icon = Icons.Outlined.PlayCircleOutline,
                    title = ex.homeQuickVideos,
                    badge = ex.homeQuickVideosCount(visibleVideos.size),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f),
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = { onSelectTab(AppTab.VIDEO) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tile_video")
                )
                QuickPortalTile(
                    icon = Icons.Outlined.FitnessCenter,
                    title = ex.homeQuickTraining,
                    badge = ex.homeQuickCoursesCount(visibleCourses.size),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = { onSelectTab(AppTab.TRAINING) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_tile_training")
                )
            }
        }

        // Compact 5-Week Progress Pulse
        item {
            Card(
                onClick = { onSelectTab(AppTab.TRAINING) },
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            s.progress5Weeks,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        PillBadge(text = "$completedCount / $totalDays • ${(overallProgress * 100).toInt()}%")
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { overallProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
        }

        // Enticing Teaser / Incomplete Preview Feed (paid & featured PDFs, Videos, Courses)
        if (teaserItems.isNotEmpty()) {
            item {
                SectionHeader(
                    title = w.teaserSectionTitle,
                    subtitle = w.teaserSectionSub
                )
            }
            items(teaserItems, key = { it.key }) { teaser ->
                val isUnlocked = isAdmin || teaser.priceKgs == 0 ||
                    purchasedIds.contains(PurchaseItem.keyFor(teaser.type, teaser.itemId))
                HomeTeaserCard(entry = teaser, isUnlocked = isUnlocked)
            }
        }

        // Latest PDF Books Carousel (language- & age-filtered)
        if (visiblePdfs.isNotEmpty()) {
            item {
                SectionHeader(
                    title = ex.homeLatestBooksTitle,
                    trailingText = ex.homeSeeAll,
                    onTrailingClick = { onSelectTab(AppTab.BOOK) }
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(visiblePdfs.take(8), key = { it.id }) { pdf ->
                        val locked = !isAdmin && pdf.priceKgs > 0 &&
                            !purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.PDF, pdf.id))
                        HomeMiniPdfCard(pdf = pdf, isLocked = locked, onClick = { onOpenSharedPdf(pdf) })
                    }
                }
            }
        }

        // Latest Shorts Videos Carousel (language- & age-filtered)
        if (visibleVideos.isNotEmpty()) {
            item {
                SectionHeader(
                    title = ex.homeLatestVideosTitle,
                    trailingText = ex.homeSeeAll,
                    onTrailingClick = onOpenVideoTab
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(visibleVideos.take(8), key = { it.id }) { video ->
                        val locked = !isAdmin && video.priceKgs > 0 &&
                            !purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.VIDEO, video.id))
                        HomeMiniVideoCard(video = video, isLocked = locked, onClick = { onOpenVideoItem(video) })
                    }
                }
            }
        }

        // Latest Custom Courses Carousel (language- & age-filtered)
        if (visibleCourses.isNotEmpty()) {
            item {
                SectionHeader(
                    title = ex.homeLatestCoursesTitle,
                    trailingText = ex.homeSeeAll,
                    onTrailingClick = { onSelectTab(AppTab.TRAINING) }
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(visibleCourses.take(8), key = { it.id }) { course ->
                        val locked = !isAdmin && course.priceKgs > 0 &&
                            !purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.COURSE, course.id))
                        HomeMiniCourseCard(course = course, isLocked = locked, onClick = { onOpenCourse(course) })
                    }
                }
            }
        }

        // Daily Insight / Rule Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            ex.homeDailyTipLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            ex.homeDailyTipText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private data class HomeTeaserEntry(
    val key: String,
    val type: UploadContentType,
    val itemId: String,
    val title: String,
    val preview: String,
    val priceKgs: Int,
    val isAdult: Boolean,
    val thumbBase64: String,
    val onClick: () -> Unit
)

@Composable
private fun HomeTeaserCard(
    entry: HomeTeaserEntry,
    isUnlocked: Boolean
) {
    val w = LocalWalletStrings.current
    val bmp by rememberBase64Bitmap(entry.thumbBase64)
    Card(
        onClick = entry.onClick,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isUnlocked) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_teaser_${entry.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(width = 80.dp, height = 96.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            ) {
                val decoded = bmp
                if (decoded != null && !decoded.isRecycled) {
                    Image(
                        bitmap = decoded.asImageBitmap(),
                        contentDescription = entry.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        when (entry.type) {
                            UploadContentType.PDF -> Icons.Outlined.PictureAsPdf
                            UploadContentType.VIDEO -> Icons.Outlined.PlayCircleOutline
                            UploadContentType.COURSE -> Icons.Outlined.FitnessCenter
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(28.dp)
                    )
                }
                if (!isUnlocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.32f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Lock, null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PillBadge(
                        text = "${w.teaserPreviewTag} • ${entry.type.name}",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (entry.isAdult) {
                        PillBadge(text = "18+", containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White)
                    }
                }
                Text(
                    entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.preview.isNotBlank()) {
                    Text(
                        entry.preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PillBadge(
                    text = if (isUnlocked) w.teaserReadMoreBtn else w.teaserUnlockBtn(entry.priceKgs),
                    containerColor = if (isUnlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.primary,
                    contentColor = if (isUnlocked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun QuickPortalTile(
    icon: ImageVector,
    title: String,
    badge: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HomeMiniPdfCard(
    pdf: SharedPdfItem,
    isLocked: Boolean,
    onClick: () -> Unit
) {
    val w = LocalWalletStrings.current
    val bmp by rememberBase64Bitmap(pdf.coverThumbBase64)
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.width(148.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            ) {
                val decoded = bmp
                if (decoded != null && !decoded.isRecycled) {
                    Image(
                        bitmap = decoded.asImageBitmap(),
                        contentDescription = pdf.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        Icons.Outlined.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(34.dp)
                    )
                }
                if (pdf.priceKgs > 0) {
                    PillBadge(
                        text = if (isLocked) w.walletPriceBadge(pdf.priceKgs) else w.walletUnlockedBadge,
                        containerColor = if (isLocked) MaterialTheme.colorScheme.primary else Color(0xFF1B5E20),
                        contentColor = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                    )
                }
                if (pdf.isAdultContent) {
                    PillBadge(
                        text = "18+",
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    pdf.title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeMiniVideoCard(
    video: SharedVideoItem,
    isLocked: Boolean,
    onClick: () -> Unit
) {
    val w = LocalWalletStrings.current
    val bmp by rememberBase64Bitmap(video.coverThumbBase64)
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .width(126.dp)
            .height(180.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val decoded = bmp
            if (decoded != null && !decoded.isRecycled) {
                Image(
                    bitmap = decoded.asImageBitmap(),
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_shorts_backdrop_1797951410986),
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.80f))
                        )
                    )
            )
            Icon(
                if (isLocked) Icons.Outlined.Lock else Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(32.dp)
            )
            if (video.priceKgs > 0) {
                PillBadge(
                    text = if (isLocked) w.walletPriceBadge(video.priceKgs) else w.walletUnlockedBadge,
                    containerColor = if (isLocked) MaterialTheme.colorScheme.primary else Color(0xFF1B5E20),
                    contentColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }
            if (video.isAdultContent) {
                PillBadge(
                    text = "18+",
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                )
            }
            Text(
                video.title,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            )
        }
    }
}

@Composable
private fun HomeMiniCourseCard(
    course: SharedCourseItem,
    isLocked: Boolean,
    onClick: () -> Unit
) {
    val bmp by rememberBase64Bitmap(course.imageThumbBase64)
    val ex = LocalExtendedStrings.current
    val w = LocalWalletStrings.current
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.width(184.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(102.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
            ) {
                val decoded = bmp
                if (decoded != null && !decoded.isRecycled) {
                    Image(
                        bitmap = decoded.asImageBitmap(),
                        contentDescription = course.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        Icons.Outlined.FitnessCenter,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(32.dp)
                    )
                }
                PillBadge(
                    text = ex.courseMinutesBadge(course.durationMinutes),
                    containerColor = Color.Black.copy(alpha = 0.65f),
                    contentColor = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                )
                if (course.priceKgs > 0) {
                    PillBadge(
                        text = if (isLocked) w.walletPriceBadge(course.priceKgs) else w.walletUnlockedBadge,
                        containerColor = if (isLocked) MaterialTheme.colorScheme.primary else Color(0xFF1B5E20),
                        contentColor = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    course.title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun rememberBase64Bitmap(base64: String) = produceState<Bitmap?>(initialValue = null, key1 = base64) {
    value = if (base64.isNotBlank()) {
        withContext(Dispatchers.Default) {
            runCatching {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
    } else null
}

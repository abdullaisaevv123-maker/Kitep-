package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BookChapter
import com.example.data.BookLibraryThemes
import com.example.data.LocalAppStrings
import com.example.data.LocalExtendedStrings
import com.example.data.LocalWalletStrings
import com.example.data.PurchaseItem
import com.example.data.ReadingProgressItem
import com.example.data.SharedPdfItem
import com.example.data.UploadContentType
import com.example.data.UserPdfEntity
import com.example.ui.MainUiState
import com.example.ui.components.PillBadge
import com.example.ui.components.SectionHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun BookLibraryScreen(
    uiState: MainUiState,
    isAdmin: Boolean,
    purchasedIds: Set<String>,
    visibleSharedPdfs: List<SharedPdfItem>,
    thumbFileProvider: (String) -> File?,
    isSharedCached: (String) -> Boolean,
    onOpenAdminPdfUpload: () -> Unit,
    onImportPrivatePdf: (Uri) -> Unit,
    onOpenSharedPdf: (SharedPdfItem) -> Unit,
    onDeleteSharedPdf: (SharedPdfItem) -> Unit,
    onOpenPdf: (String) -> Unit,
    onDeletePdf: (UserPdfEntity) -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (Boolean) -> Unit,
    onOpenChapter: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val s = LocalAppStrings.current
    val ex = LocalExtendedStrings.current

    var pdfPendingDelete by remember { mutableStateOf<UserPdfEntity?>(null) }
    var sharedPendingDelete by remember { mutableStateOf<SharedPdfItem?>(null) }

    val privatePdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) onImportPrivatePdf(uri)
    }

    val privateLocalPdfs = remember(uiState.userPdfs) {
        uiState.userPdfs.filterNot { it.id.startsWith("cloud_") }
    }
    val cachedSharedProgress = remember(uiState.userPdfs) {
        uiState.userPdfs.filter { it.id.startsWith("cloud_") }.associateBy { it.id.removePrefix("cloud_") }
    }

    val localizedChapters = remember(uiState.prefs.language, uiState.chapters) {
        BookLibraryThemes.chaptersForLanguage(uiState.prefs.language, uiState.chapters)
    }

    val isSearching = uiState.searchQuery.isNotBlank()
    val filteredChapters = if (uiState.showBookmarksOnly) {
        localizedChapters.filter { uiState.bookmarkedChapterIds.contains(it.id) }
    } else {
        localizedChapters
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            ex.libraryHeading,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        PillBadge(
                            text = uiState.prefs.language.shortCode,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        ex.librarySubheading,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isAdmin) {
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onOpenAdminPdfUpload,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("book_admin_upload_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.addBtn, maxLines = 1)
                    }
                }
            }
        }

        // Refreshed Library Hero Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(166.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_book_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF0A2421).copy(alpha = 0.25f),
                                        Color(0xFF0A2421).copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        PillBadge(
                            text = ex.libraryHeroTag,
                            containerColor = Color.White.copy(alpha = 0.22f),
                            contentColor = Color.White
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            ex.libraryHeroTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            ex.libraryHeroDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // Cloud Shared PDFs strictly filtered by language & age
        item {
            SectionHeader(
                title = ex.libraryCloudTitle,
                subtitle = ex.libraryCloudSub
            )
        }

        if (visibleSharedPdfs.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.CloudDownload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                ex.libraryCloudEmpty,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!isAdmin) {
                                Text(
                                    ex.libraryAdminOnlyHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            items(visibleSharedPdfs, key = { "shared_${it.id}" }) { shared ->
                val isCached = remember(shared.id, cachedSharedProgress) { isSharedCached(shared.id) }
                val localProgress = cachedSharedProgress[shared.id]
                val isDownloading = uiState.downloadingSharedPdfId == shared.id
                val isLocked = !isAdmin && shared.priceKgs > 0 &&
                    !purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.PDF, shared.id))
                SharedPdfBookCard(
                    item = shared,
                    localProgress = localProgress,
                    isCached = isCached,
                    isLocked = isLocked,
                    isDownloading = isDownloading,
                    downloadProgress = if (isDownloading) uiState.pdfDownloadProgress else 0f,
                    canDelete = isAdmin,
                    onOpen = { onOpenSharedPdf(shared) },
                    onDeleteRequest = { sharedPendingDelete = shared }
                )
            }
        }

        // Private On-Device PDFs
        item {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.pdfSectionTitle, style = MaterialTheme.typography.titleLarge)
                    Text(s.pdfSectionSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(
                    onClick = { privatePdfPicker.launch(arrayOf("application/pdf")) },
                    enabled = !uiState.isImportingPdf,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("pdf_private_upload_button")
                ) {
                    Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.addBtn)
                }
            }
        }

        if (privateLocalPdfs.isNotEmpty()) {
            items(privateLocalPdfs, key = { "pdf_${it.id}" }) { pdf ->
                val thumbFile = remember(pdf.id, pdf.thumbFileName) { thumbFileProvider(pdf.thumbFileName) }
                PdfBookCard(
                    pdf = pdf,
                    thumbFile = thumbFile,
                    onOpen = { onOpenPdf(pdf.id) },
                    onDeleteRequest = { pdfPendingDelete = pdf }
                )
            }
        }

        // Academy Modules (refreshed, strictly localized)
        item {
            Spacer(Modifier.height(6.dp))
            SectionHeader(
                title = ex.libraryModulesTitle,
                subtitle = ex.libraryModulesSub
            )
        }

        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(s.searchPlaceholder) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (isSearching) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = s.clearSearch)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("book_search_input")
            )
        }

        if (!isSearching) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !uiState.showBookmarksOnly,
                        onClick = { onFilterChange(false) },
                        label = { Text(s.filterAll(localizedChapters.size)) }
                    )
                    FilterChip(
                        selected = uiState.showBookmarksOnly,
                        onClick = { onFilterChange(true) },
                        label = { Text(s.filterBookmarks(uiState.bookmarkedChapterIds.size)) },
                        leadingIcon = { Icon(Icons.Outlined.Bookmark, null, Modifier.size(16.dp)) }
                    )
                }
            }
        }

        if (uiState.isLoadingBook) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (isSearching) {
            val matches = localizedChapters.filter {
                val q = uiState.searchQuery.trim().lowercase()
                it.title.lowercase().contains(q) ||
                    it.subtitle.lowercase().contains(q) ||
                    it.blocks.any { b ->
                        val text = when (b) {
                            is com.example.data.BookBlock.Heading -> b.text
                            is com.example.data.BookBlock.Paragraph -> b.text
                            is com.example.data.BookBlock.Page -> ""
                        }
                        text.lowercase().contains(q)
                    }
            }
            if (matches.isEmpty()) {
                item {
                    Text(
                        s.searchNoResults(uiState.searchQuery),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items(matches, key = { it.id }) { chapter ->
                    ChapterCard(
                        chapter = chapter,
                        isBookmarked = uiState.bookmarkedChapterIds.contains(chapter.id),
                        progress = uiState.readingProgress[chapter.id],
                        onOpen = { onOpenChapter(chapter.id) },
                        onToggleBookmark = { onToggleBookmark(chapter.id) }
                    )
                }
            }
        } else if (filteredChapters.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(s.noBookmarksTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            s.noBookmarksSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredChapters, key = { it.id }) { chapter ->
                ChapterCard(
                    chapter = chapter,
                    isBookmarked = uiState.bookmarkedChapterIds.contains(chapter.id),
                    progress = uiState.readingProgress[chapter.id],
                    onOpen = { onOpenChapter(chapter.id) },
                    onToggleBookmark = { onToggleBookmark(chapter.id) }
                )
            }
        }
    }

    pdfPendingDelete?.let { pdf ->
        AlertDialog(
            onDismissRequest = { pdfPendingDelete = null },
            title = { Text(s.pdfDeleteTitle) },
            text = { Text(s.pdfDeleteBody(pdf.title)) },
            confirmButton = {
                Button(
                    onClick = { onDeletePdf(pdf); pdfPendingDelete = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(s.delete) }
            },
            dismissButton = {
                TextButton(onClick = { pdfPendingDelete = null }) { Text(s.cancel) }
            }
        )
    }

    sharedPendingDelete?.let { shared ->
        AlertDialog(
            onDismissRequest = { sharedPendingDelete = null },
            title = { Text(s.sharedDeleteTitle) },
            text = { Text(s.sharedDeleteBody(shared.title)) },
            confirmButton = {
                Button(
                    onClick = { onDeleteSharedPdf(shared); sharedPendingDelete = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(s.delete) }
            },
            dismissButton = {
                TextButton(onClick = { sharedPendingDelete = null }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun SharedPdfBookCard(
    item: SharedPdfItem,
    localProgress: UserPdfEntity?,
    isCached: Boolean,
    isLocked: Boolean,
    isDownloading: Boolean,
    downloadProgress: Float,
    canDelete: Boolean,
    onOpen: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val s = LocalAppStrings.current
    val w = LocalWalletStrings.current
    val coverBitmap by produceState<Bitmap?>(initialValue = null, key1 = item.id, key2 = item.coverThumbBase64) {
        value = if (item.coverThumbBase64.isNotBlank()) {
            withContext(Dispatchers.Default) {
                runCatching {
                    val bytes = Base64.decode(item.coverThumbBase64, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }.getOrNull()
            }
        } else null
    }
    val safeTotal = (localProgress?.pageCount ?: item.pageCount).coerceAtLeast(1)
    val currentPage = localProgress?.currentPage ?: 0
    val readFraction = if (localProgress != null) {
        ((currentPage + 1).toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sizeMb = remember(item.fileSizeBytes) {
        if (item.fileSizeBytes > 0L) "%.1f MB".format(item.fileSizeBytes / (1024f * 1024f)) else ""
    }

    Card(
        onClick = { if (!isDownloading) onOpen() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth().testTag("shared_pdf_card_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                shadowElevation = 2.dp,
                modifier = Modifier.width(56.dp).height(74.dp)
            ) {
                val bmp = coverBitmap
                if (bmp != null && !bmp.isRecycled) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.PictureAsPdf, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (item.description.isNotBlank() || item.previewText.isNotBlank()) {
                    Text(
                        item.previewText.ifBlank { item.description },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (item.priceKgs > 0) {
                        PillBadge(
                            text = if (isLocked) w.walletPriceBadge(item.priceKgs) else w.walletUnlockedBadge,
                            containerColor = if (isLocked) MaterialTheme.colorScheme.primary else Color(0xFF1B5E20),
                            contentColor = Color.White
                        )
                    } else {
                        PillBadge(
                            text = w.walletFreeBadge,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    PillBadge(
                        text = if (localProgress != null) s.pdfPagesProgress(currentPage, safeTotal) else "$safeTotal ${s.pagesLabel}",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.isAdultContent) {
                        PillBadge(text = "18+", containerColor = MaterialTheme.colorScheme.error, contentColor = Color.White)
                    }
                    if (isCached && !isLocked) {
                        Icon(Icons.Outlined.CloudDone, contentDescription = s.offlineReadyBadge, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }
                if (sizeMb.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(sizeMb, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (isDownloading) {
                    Spacer(Modifier.height(6.dp))
                    Text(s.downloadingPdf((downloadProgress * 100).toInt()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    LinearProgressIndicator(
                        progress = { downloadProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp)),
                        strokeCap = StrokeCap.Round
                    )
                } else if (readFraction > 0.04f) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { readFraction },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp)),
                        strokeCap = StrokeCap.Round
                    )
                }
            }
            if (canDelete) {
                IconButton(onClick = onDeleteRequest) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f))
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}

@Composable
private fun PdfBookCard(
    pdf: UserPdfEntity,
    thumbFile: File?,
    onOpen: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val s = LocalAppStrings.current
    val thumbBitmap by produceState<Bitmap?>(initialValue = null, key1 = thumbFile?.absolutePath) {
        value = if (thumbFile != null && thumbFile.exists()) {
            withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(thumbFile.absolutePath) }.getOrNull()
            }
        } else null
    }
    val safeTotal = pdf.pageCount.coerceAtLeast(1)
    val readFraction = ((pdf.currentPage + 1).toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)

    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.width(56.dp).height(74.dp)
            ) {
                val bmp = thumbBitmap
                if (bmp != null && !bmp.isRecycled) {
                    Image(bitmap = bmp.asImageBitmap(), contentDescription = pdf.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.PictureAsPdf, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(pdf.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                PillBadge(text = s.pdfPagesProgress(pdf.currentPage, safeTotal))
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { readFraction },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp)),
                    strokeCap = StrokeCap.Round
                )
            }
            IconButton(onClick = onDeleteRequest) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = s.delete, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
private fun ChapterCard(
    chapter: BookChapter,
    isBookmarked: Boolean,
    progress: ReadingProgressItem?,
    onOpen: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val s = LocalAppStrings.current
    val readFraction = if (progress != null && progress.totalBlocks > 0) {
        (progress.lastBlockIndex.toFloat() / progress.totalBlocks.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (chapter.order <= 9) "0${chapter.order}" else "${chapter.order}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(chapter.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(chapter.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${chapter.pageRange} • ${s.readMinutesLabel(chapter.readMinutes)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f))
                }
                IconButton(onClick = onToggleBookmark) {
                    Icon(
                        if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = s.bookmark,
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (readFraction > 0.04f) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { readFraction },
                    modifier = Modifier.fillMaxWidth().padding(end = 10.dp).height(4.dp).clip(RoundedCornerShape(999.dp)),
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

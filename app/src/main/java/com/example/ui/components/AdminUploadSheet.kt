package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.LocalAppStrings
import com.example.data.LocalExtendedStrings
import com.example.data.LocalWalletStrings
import com.example.data.PaymentSettings
import com.example.data.SelectedMediaInfo
import com.example.data.SharedCourseItem
import com.example.data.SharedPdfItem
import com.example.data.SharedVideoItem
import com.example.data.TopUpRequestItem
import com.example.data.TopUpStatus
import com.example.data.UploadContentType
import com.example.ui.screens.rememberBase64Bitmap
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminUploadSheet(
    initialType: UploadContentType = UploadContentType.PDF,
    defaultLanguage: AppLanguage,
    isCloudinaryConfigured: Boolean,
    uploadProgress: Float?,
    isUploading: Boolean,
    allPdfs: List<SharedPdfItem>,
    allVideos: List<SharedVideoItem>,
    allCourses: List<SharedCourseItem>,
    paymentSettings: PaymentSettings,
    topUpRequests: List<TopUpRequestItem>,
    onInspectMedia: suspend (Uri) -> Result<SelectedMediaInfo>,
    onPublishPdf: (
        pdfUri: Uri,
        imageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) -> Unit,
    onPublishVideo: (
        videoUri: Uri,
        coverImageUri: Uri?,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        language: AppLanguage,
        isAdult: Boolean
    ) -> Unit,
    onPublishCourse: (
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
    ) -> Unit,
    onDeletePdf: (SharedPdfItem) -> Unit,
    onDeleteVideo: (SharedVideoItem) -> Unit,
    onDeleteCourse: (SharedCourseItem) -> Unit,
    onSavePaymentSettings: (PaymentSettings) -> Unit,
    onApproveTopUp: (TopUpRequestItem) -> Unit,
    onRejectTopUp: (TopUpRequestItem) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val ex = LocalExtendedStrings.current
    val w = LocalWalletStrings.current
    val scope = rememberCoroutineScope()

    var modeTab by remember { mutableIntStateOf(0) } // 0 = Upload, 1 = Manage, 2 = Wallet & Top-Ups
    var contentType by remember(initialType) { mutableStateOf(initialType) }
    var targetLanguage by remember(defaultLanguage) { mutableStateOf(defaultLanguage) }
    var isAdult by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var previewText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("0") }
    var instructions by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("10") }

    var mainFileUri by remember { mutableStateOf<Uri?>(null) }
    var mainFileName by remember { mutableStateOf("") }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Admin payment requisites editor state
    var mbankNumber by remember(paymentSettings.mbankNumber) { mutableStateOf(paymentSettings.mbankNumber) }
    var mbankName by remember(paymentSettings.mbankName) { mutableStateOf(paymentSettings.mbankName) }
    var obankNumber by remember(paymentSettings.obankNumber) { mutableStateOf(paymentSettings.obankNumber) }
    var obankName by remember(paymentSettings.obankName) { mutableStateOf(paymentSettings.obankName) }
    var payNote by remember(paymentSettings.note) { mutableStateOf(paymentSettings.note) }
    var previewReceiptBase64 by remember { mutableStateOf<String?>(null) }

    val pendingCount = remember(topUpRequests) { topUpRequests.count { it.status == TopUpStatus.PENDING } }

    // Zero-permission pickers
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            mainFileUri = uri
            validationError = null
            scope.launch {
                val info = onInspectMedia(uri).getOrNull()
                mainFileName = info?.displayName ?: "PDF"
                if (title.isBlank() && info != null) title = info.displayName.take(80)
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            mainFileUri = uri
            validationError = null
            scope.launch {
                val info = onInspectMedia(uri).getOrNull()
                mainFileName = info?.displayName ?: "Video"
                if (title.isBlank() && info != null) title = info.displayName.take(80)
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) imageUri = uri
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isUploading) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(ex.studioTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        ex.studioSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { if (!isUploading) onDismiss() }) {
                    Icon(Icons.Outlined.Close, contentDescription = s.close)
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = modeTab == 0,
                    onClick = { modeTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3)
                ) { Text(ex.studioUploadTab, maxLines = 1) }
                SegmentedButton(
                    selected = modeTab == 1,
                    onClick = { modeTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3)
                ) { Text("${allPdfs.size + allVideos.size + allCourses.size}", maxLines = 1) }
                SegmentedButton(
                    selected = modeTab == 2,
                    onClick = { modeTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    modifier = Modifier.testTag("studio_wallet_tab")
                ) {
                    Text(
                        if (pendingCount > 0) "${w.studioWalletTab} ($pendingCount)" else w.studioWalletTab,
                        maxLines = 1
                    )
                }
            }

            when (modeTab) {
                0 -> {
                    if (!isCloudinaryConfigured) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                ex.studioMissingSecrets,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = contentType == UploadContentType.PDF,
                            onClick = {
                                contentType = UploadContentType.PDF
                                mainFileUri = null
                                mainFileName = ""
                                validationError = null
                            },
                            label = { Text(ex.studioTypePdf) },
                            leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, null, Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("studio_type_pdf")
                        )
                        FilterChip(
                            selected = contentType == UploadContentType.VIDEO,
                            onClick = {
                                contentType = UploadContentType.VIDEO
                                mainFileUri = null
                                mainFileName = ""
                                validationError = null
                            },
                            label = { Text(ex.studioTypeVideo) },
                            leadingIcon = { Icon(Icons.Outlined.VideoLibrary, null, Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("studio_type_video")
                        )
                        FilterChip(
                            selected = contentType == UploadContentType.COURSE,
                            onClick = {
                                contentType = UploadContentType.COURSE
                                mainFileUri = null
                                mainFileName = ""
                                validationError = null
                            },
                            label = { Text(ex.studioTypeCourse) },
                            leadingIcon = { Icon(Icons.Outlined.FitnessCenter, null, Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("studio_type_course")
                        )
                    }

                    Text(ex.studioTargetLangLabel, style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = targetLanguage == lang,
                                onClick = { targetLanguage = lang },
                                label = { Text(lang.nativeLabel) },
                                modifier = Modifier.testTag("studio_lang_${lang.name.lowercase()}")
                            )
                        }
                    }

                    // Price (сом) & 18+ Switch
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { raw -> priceText = raw.filter { it.isDigit() }.take(7) },
                        label = { Text(w.studioPriceLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_price_input")
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ex.studioAdultSwitch, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    ex.studioAdultSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = isAdult,
                                onCheckedChange = { isAdult = it },
                                modifier = Modifier.testTag("studio_adult_switch")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(100); validationError = null },
                        label = { Text(ex.studioTitleLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("studio_title_input")
                    )
                    OutlinedTextField(
                        value = previewText,
                        onValueChange = { previewText = it.take(500) },
                        label = { Text(w.studioPreviewLabel) },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("studio_preview_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it.take(600) },
                        label = { Text(ex.studioDescLabel) },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (contentType == UploadContentType.COURSE) {
                        OutlinedTextField(
                            value = instructions,
                            onValueChange = { instructions = it.take(3500) },
                            label = { Text(ex.studioInstructionsLabel) },
                            maxLines = 5,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = category,
                                onValueChange = { category = it.take(50) },
                                label = { Text(ex.studioCategoryLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = durationText,
                                onValueChange = { durationText = it.filter { c -> c.isDigit() }.take(3) },
                                label = { Text(ex.studioDurationLabel) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.width(120.dp)
                            )
                        }
                    }

                    when (contentType) {
                        UploadContentType.PDF -> OutlinedButton(
                            onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                            enabled = !isUploading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (mainFileUri != null) ex.studioFileAttached(mainFileName) else ex.studioPickPdfBtn,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        UploadContentType.VIDEO -> OutlinedButton(
                            onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                            enabled = !isUploading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Outlined.VideoLibrary, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (mainFileUri != null) ex.studioFileAttached(mainFileName) else ex.studioPickVideoBtn,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        UploadContentType.COURSE -> Unit
                    }

                    OutlinedButton(
                        onClick = { imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !isUploading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Outlined.Image, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (imageUri != null) ex.studioImageAttached else ex.studioPickImageBtn)
                    }

                    Text(
                        ex.studioRawNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (validationError != null) {
                        Text(validationError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    if (isUploading && uploadProgress != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                ex.studioUploading((uploadProgress * 100).toInt()),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LinearProgressIndicator(
                                progress = { uploadProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val cleanTitle = title.trim()
                            val price = (priceText.toIntOrNull() ?: 0).coerceIn(0, 1_000_000)
                            val cleanPreview = previewText.trim()
                            when (contentType) {
                                UploadContentType.PDF -> {
                                    val f = mainFileUri
                                    if (cleanTitle.isBlank() || f == null) validationError = ex.studioFileRequired
                                    else onPublishPdf(f, imageUri, cleanTitle, description.trim(), cleanPreview, price, targetLanguage, isAdult)
                                }
                                UploadContentType.VIDEO -> {
                                    val f = mainFileUri
                                    if (cleanTitle.isBlank() || f == null) validationError = ex.studioFileRequired
                                    else onPublishVideo(f, imageUri, cleanTitle, description.trim(), cleanPreview, price, targetLanguage, isAdult)
                                }
                                UploadContentType.COURSE -> {
                                    if (cleanTitle.isBlank()) validationError = ex.studioFileRequired
                                    else {
                                        val dur = durationText.toIntOrNull()?.coerceIn(1, 300) ?: 10
                                        onPublishCourse(
                                            imageUri,
                                            cleanTitle,
                                            description.trim().ifBlank { cleanTitle },
                                            cleanPreview,
                                            price,
                                            instructions.trim(),
                                            category.trim(),
                                            dur,
                                            targetLanguage,
                                            isAdult
                                        )
                                    }
                                }
                            }
                        },
                        enabled = !isUploading && isCloudinaryConfigured,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("studio_publish_button")
                    ) {
                        Icon(Icons.Outlined.CloudUpload, null)
                        Spacer(Modifier.width(8.dp))
                        Text(ex.studioPublishBtn, fontWeight = FontWeight.Bold)
                    }
                }

                1 -> {
                    if (allPdfs.isEmpty() && allVideos.isEmpty() && allCourses.isEmpty()) {
                        Text(
                            ex.studioAllLangsEmpty,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    } else {
                        allPdfs.forEach { pdf ->
                            ManageRow(
                                badge = "PDF • ${pdf.language.shortCode}",
                                priceBadge = if (pdf.priceKgs > 0) w.walletPriceBadge(pdf.priceKgs) else w.walletFreeBadge,
                                isAdult = pdf.isAdultContent,
                                title = pdf.title,
                                onDelete = { onDeletePdf(pdf) }
                            )
                        }
                        allVideos.forEach { video ->
                            ManageRow(
                                badge = "VIDEO • ${video.language.shortCode}",
                                priceBadge = if (video.priceKgs > 0) w.walletPriceBadge(video.priceKgs) else w.walletFreeBadge,
                                isAdult = video.isAdultContent,
                                title = video.title,
                                onDelete = { onDeleteVideo(video) }
                            )
                        }
                        allCourses.forEach { course ->
                            ManageRow(
                                badge = "COURSE • ${course.language.shortCode}",
                                priceBadge = if (course.priceKgs > 0) w.walletPriceBadge(course.priceKgs) else w.walletFreeBadge,
                                isAdult = course.isAdultContent,
                                title = course.title,
                                onDelete = { onDeleteCourse(course) }
                            )
                        }
                    }
                }

                else -> {
                    // Wallet Requisites Config (MBank / O!Bank)
                    Text(w.studioPaymentConfigTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = mbankNumber,
                        onValueChange = { mbankNumber = it.take(40) },
                        label = { Text(w.studioMbankNumberLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mbankName,
                        onValueChange = { mbankName = it.take(80) },
                        label = { Text(w.studioMbankNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = obankNumber,
                        onValueChange = { obankNumber = it.take(40) },
                        label = { Text(w.studioObankNumberLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = obankName,
                        onValueChange = { obankName = it.take(80) },
                        label = { Text(w.studioObankNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = payNote,
                        onValueChange = { payNote = it.take(400) },
                        label = { Text(w.studioPaymentNoteLabel) },
                        maxLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSavePaymentSettings(
                                PaymentSettings(
                                    mbankNumber = mbankNumber.trim(),
                                    mbankName = mbankName.trim(),
                                    obankNumber = obankNumber.trim(),
                                    obankName = obankName.trim(),
                                    note = payNote.trim()
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(w.studioSaveRequisitesBtn, fontWeight = FontWeight.Bold)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Text(
                        "${w.studioPendingTopUpsTitle} (${topUpRequests.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (topUpRequests.isEmpty()) {
                        Text(
                            w.studioNoTopUps,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        topUpRequests.forEach { req ->
                            AdminTopUpRow(
                                request = req,
                                onPreviewReceipt = { previewReceiptBase64 = req.receiptThumbBase64 },
                                onApprove = { onApproveTopUp(req) },
                                onReject = { onRejectTopUp(req) }
                            )
                        }
                    }
                }
            }
        }
    }

    previewReceiptBase64?.let { b64 ->
        val bmp by rememberBase64Bitmap(b64)
        AlertDialog(
            onDismissRequest = { previewReceiptBase64 = null },
            title = { Text(w.studioReceiptLabel) },
            text = {
                val decoded = bmp
                if (decoded != null && !decoded.isRecycled) {
                    Image(
                        bitmap = decoded.asImageBitmap(),
                        contentDescription = w.studioReceiptLabel,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { previewReceiptBase64 = null }) { Text(s.close) }
            }
        )
    }
}

@Composable
private fun AdminTopUpRow(
    request: TopUpRequestItem,
    onPreviewReceipt: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val w = LocalWalletStrings.current
    val receiptBmp by rememberBase64Bitmap(request.receiptThumbBase64)
    val statusColor = when (request.status) {
        TopUpStatus.PENDING -> MaterialTheme.colorScheme.secondary
        TopUpStatus.APPROVED -> MaterialTheme.colorScheme.primary
        TopUpStatus.REJECTED -> MaterialTheme.colorScheme.error
    }
    val statusText = when (request.status) {
        TopUpStatus.PENDING -> w.topUpStatusPending
        TopUpStatus.APPROVED -> w.topUpStatusApproved
        TopUpStatus.REJECTED -> w.topUpStatusRejected
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PillBadge(text = request.bank.label)
                    PillBadge(
                        text = "${request.amountKgs} ${w.walletCurrency}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                PillBadge(
                    text = statusText,
                    containerColor = statusColor.copy(alpha = 0.14f),
                    contentColor = statusColor
                )
            }
            Text(
                request.userName.ifBlank { request.userEmail.ifBlank { request.userId.take(10) } },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (request.senderPhone.isNotBlank()) {
                Text(request.senderPhone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (request.note.isNotBlank()) {
                Text(request.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val decoded = receiptBmp
            if (decoded != null && !decoded.isRecycled) {
                Image(
                    bitmap = decoded.asImageBitmap(),
                    contentDescription = w.studioReceiptLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onPreviewReceipt)
                )
            }
            if (request.status == TopUpStatus.PENDING) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onReject,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Text(w.studioRejectBtn, maxLines = 1)
                    }
                    Button(
                        onClick = onApprove,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(Icons.Outlined.Check, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(w.studioApproveBtn, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun ManageRow(
    badge: String,
    priceBadge: String,
    isAdult: Boolean,
    title: String,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PillBadge(text = badge)
                    PillBadge(
                        text = priceBadge,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (isAdult) {
                        PillBadge(
                            text = "18+",
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        )
                    }
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
    HorizontalDivider(color = Color.Transparent, modifier = Modifier.height(2.dp))
}

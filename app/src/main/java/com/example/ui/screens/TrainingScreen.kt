package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalAppStrings
import com.example.data.LocalExtendedStrings
import com.example.data.LocalWalletStrings
import com.example.data.PurchaseItem
import com.example.data.SharedCourseItem
import com.example.data.UploadContentType
import com.example.ui.MainUiState
import com.example.ui.components.PillBadge

/**
 * Merged Training Hub combining:
 * 0 = Exercises (core 4 exercises + 4-7-8 breathing + timer)
 * 1 = Courses (admin-uploaded photo exercises/courses filtered by language & age)
 * 2 = Schedule (5-week workout plan + measurement journal)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingScreen(
    uiState: MainUiState,
    isAdmin: Boolean,
    purchasedIds: Set<String>,
    visibleCourses: List<SharedCourseItem>,
    initialSelectedCourse: SharedCourseItem? = null,
    onClearInitialCourse: () -> Unit = {},
    onLockedCourseClick: (SharedCourseItem) -> Unit,
    onStartStepTimer: (Int) -> Unit,
    onStartFullSession: () -> Unit,
    onOpenBreathing: () -> Unit,
    onToggleDay: (weekNumber: Int, dayIndex: Int) -> Unit,
    onAddMeasurement: (lengthCm: Float, girthCm: Float, note: String) -> Unit,
    onDeleteMeasurement: (String) -> Unit,
    onOpenAdminUpload: () -> Unit,
    onDeleteCourse: (SharedCourseItem) -> Unit,
    contentPadding: PaddingValues
) {
    val s = LocalAppStrings.current
    val ex = LocalExtendedStrings.current
    var selectedSegment by remember { mutableIntStateOf(0) } // 0=Exercises, 1=Courses, 2=Schedule+Journal
    var detailCourse by remember(initialSelectedCourse) { mutableStateOf(initialSelectedCourse) }
    var coursePendingDelete by remember { mutableStateOf<SharedCourseItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header + Segment Switcher
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentPadding.calculateTopPadding() + 12.dp,
                    bottom = 8.dp
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        ex.trainingTitle,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        ex.trainingSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isAdmin) {
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onOpenAdminUpload,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("training_admin_upload_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(s.addBtn, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val labels = listOf(ex.trainingSegExercises, ex.trainingSegCourses, ex.trainingSegSchedule)
                labels.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedSegment == idx,
                        onClick = { selectedSegment = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = labels.size),
                        modifier = Modifier.testTag("training_seg_$idx")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        // Active sub-view content
        Box(modifier = Modifier.weight(1f)) {
            when (selectedSegment) {
                0 -> ExercisesScreen(
                    language = uiState.prefs.language,
                    onStartStepTimer = onStartStepTimer,
                    onStartFullSession = onStartFullSession,
                    onOpenBreathing = onOpenBreathing,
                    contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding())
                )

                1 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = contentPadding.calculateBottomPadding() + 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (visibleCourses.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Outlined.FitnessCenter,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(ex.coursesEmptyTitle, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        ex.coursesEmptySub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(visibleCourses, key = { it.id }) { course ->
                            val isLocked = !isAdmin && course.priceKgs > 0 &&
                                !purchasedIds.contains(PurchaseItem.keyFor(UploadContentType.COURSE, course.id))
                            SharedCourseCard(
                                course = course,
                                isLocked = isLocked,
                                canDelete = isAdmin,
                                onOpen = {
                                    if (isLocked) onLockedCourseClick(course)
                                    else detailCourse = course
                                },
                                onDeleteRequest = { coursePendingDelete = course }
                            )
                        }
                    }
                }

                else -> ScheduleScreen(
                    uiState = uiState,
                    onToggleDay = onToggleDay,
                    onStartFullSession = onStartFullSession,
                    onAddMeasurement = onAddMeasurement,
                    onDeleteMeasurement = onDeleteMeasurement,
                    contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding())
                )
            }
        }
    }

    detailCourse?.let { course ->
        val bmp by rememberBase64Bitmap(course.imageThumbBase64)
        ModalBottomSheet(
            onDismissRequest = {
                detailCourse = null
                onClearInitialCourse()
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val decoded = bmp
                if (decoded != null && !decoded.isRecycled) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    ) {
                        Image(
                            bitmap = decoded.asImageBitmap(),
                            contentDescription = course.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillBadge(text = ex.courseMinutesBadge(course.durationMinutes))
                    if (course.category.isNotBlank()) {
                        PillBadge(
                            text = course.category,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (course.isAdultContent) {
                        PillBadge(
                            text = "18+",
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        )
                    }
                }
                Text(course.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(course.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (course.instructions.isNotBlank()) {
                    Text(
                        ex.courseInstructionsTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            course.instructions,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                Button(
                    onClick = {
                        detailCourse = null
                        onClearInitialCourse()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(s.close)
                }
            }
        }
    }

    coursePendingDelete?.let { course ->
        AlertDialog(
            onDismissRequest = { coursePendingDelete = null },
            title = { Text(ex.courseDeleteTitle) },
            text = { Text(ex.courseDeleteBody(course.title)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCourse(course)
                        coursePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(s.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { coursePendingDelete = null }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun SharedCourseCard(
    course: SharedCourseItem,
    isLocked: Boolean,
    canDelete: Boolean,
    onOpen: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val ex = LocalExtendedStrings.current
    val s = LocalAppStrings.current
    val w = LocalWalletStrings.current
    val bmp by rememberBase64Bitmap(course.imageThumbBase64)

    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shared_course_card_${course.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.size(68.dp)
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
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (course.priceKgs > 0) {
                        PillBadge(
                            text = if (isLocked) w.walletPriceBadge(course.priceKgs) else w.walletUnlockedBadge,
                            containerColor = if (isLocked) MaterialTheme.colorScheme.primary else Color(0xFF1B5E20),
                            contentColor = Color.White
                        )
                    } else {
                        PillBadge(text = ex.courseMinutesBadge(course.durationMinutes))
                    }
                    PillBadge(
                        text = course.language.shortCode,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (course.isAdultContent) {
                        PillBadge(
                            text = "18+",
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    course.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    course.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (canDelete) {
                IconButton(onClick = onDeleteRequest) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = s.delete,
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                    )
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}

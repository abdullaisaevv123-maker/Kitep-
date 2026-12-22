package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class FsUserProfilePrefs(
    @DocumentId val id: String = "",
    val userId: String = "",
    val language: String = "KY",
    val themeMode: String = "SYSTEM",
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val readerFontSizeSp: Double = 16.0,
    val readerTheme: String = "LIGHT",
    val readerUseSerif: Boolean = true,
    val readerLineSpacing: String = "COMFORT",
    val lastReadChapterId: String = "intro",
    val disclaimerAccepted: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val displayName: String = "",
    val age: Long = 0L,
    val country: String = "",
    val region: String = "",
    val city: String = "",
    val address: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsCompletedDay(
    @DocumentId val id: String = "",
    val userId: String = "",
    val weekNumber: Long = 1L,
    val dayIndex: Long = 0L,
    @ServerTimestamp val completedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsMeasurement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lengthCm: Double = 0.0,
    val girthCm: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    @ServerTimestamp val savedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsReadingProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lastBlockIndex: Long = 0L,
    val totalBlocks: Long = 1L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsSharedPdf(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val previewText: String = "",
    val priceKgs: Long = 0L,
    val secureUrl: String = "",
    val publicId: String = "",
    val pageCount: Long = 1L,
    val fileSizeBytes: Long = 0L,
    val coverThumbBase64: String = "",
    val coverImageUrl: String = "",
    val language: String = "KY",
    val isAdultContent: Boolean = false,
    val uploadedByUid: String = "",
    val uploadedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsSharedVideo(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val previewText: String = "",
    val priceKgs: Long = 0L,
    val videoUrl: String = "",
    val videoPublicId: String = "",
    val coverImageUrl: String = "",
    val coverThumbBase64: String = "",
    val fileSizeBytes: Long = 0L,
    val durationSec: Long = 0L,
    val language: String = "KY",
    val isAdultContent: Boolean = false,
    val uploadedByUid: String = "",
    val uploadedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsSharedCourse(
    @DocumentId val id: String = "",
    val title: String = "",
    val summary: String = "",
    val previewText: String = "",
    val priceKgs: Long = 0L,
    val instructions: String = "",
    val durationMinutes: Long = 10L,
    val category: String = "",
    val imageUrl: String = "",
    val imagePublicId: String = "",
    val imageThumbBase64: String = "",
    val language: String = "KY",
    val isAdultContent: Boolean = false,
    val uploadedByUid: String = "",
    val uploadedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsPaymentSettings(
    @DocumentId val id: String = "",
    val mbankNumber: String = "",
    val mbankName: String = "",
    val obankNumber: String = "",
    val obankName: String = "",
    val note: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsWalletAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val balanceKgs: Long = 0L,
    val lastPurchaseId: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsPurchase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = "PDF",
    val itemId: String = "",
    val title: String = "",
    val priceKgs: Long = 0L,
    @ServerTimestamp val purchasedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FsTopUpRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val bank: String = "MBANK",
    val amountKgs: Long = 0L,
    val senderPhone: String = "",
    val receiptUrl: String = "",
    val receiptThumbBase64: String = "",
    val note: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val processedAt: Timestamp? = null
)

class CloudSyncRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    private fun handleStreamError(error: Throwable, operation: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence<Throwable>(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
    }

    fun observePrefs(uid: String): Flow<UserPrefs?> = flow {
        val path = "users/$uid/profile/settings"
        emitAll(
            db.collection("users").document(uid)
                .collection("profile").document("settings")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(FsUserProfilePrefs::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.let { dto ->
                        UserPrefs(
                            language = enumValues<AppLanguage>().firstOrNull { it.name == dto.language } ?: AppLanguage.KY,
                            themeMode = enumValues<ThemeMode>().firstOrNull { it.name == dto.themeMode } ?: ThemeMode.SYSTEM,
                            soundEnabled = dto.soundEnabled,
                            vibrationEnabled = dto.vibrationEnabled,
                            readerFontSizeSp = dto.readerFontSizeSp.toFloat().coerceIn(13f, 24f),
                            readerTheme = enumValues<ReaderThemeMode>().firstOrNull { it.name == dto.readerTheme } ?: ReaderThemeMode.LIGHT,
                            readerUseSerif = dto.readerUseSerif,
                            readerLineSpacing = enumValues<ReaderLineSpacing>().firstOrNull { it.name == dto.readerLineSpacing } ?: ReaderLineSpacing.COMFORT,
                            lastReadChapterId = dto.lastReadChapterId.ifBlank { "intro" },
                            disclaimerAccepted = dto.disclaimerAccepted,
                            onboardingCompleted = dto.onboardingCompleted,
                            displayName = dto.displayName,
                            age = dto.age.toInt().coerceIn(0, 120),
                            country = dto.country,
                            region = dto.region,
                            city = dto.city,
                            address = dto.address
                        )
                    }
                }
                .catch { handleStreamError(it, OperationType.GET, path, uid) }
        )
    }

    fun observeCompletedDays(uid: String): Flow<List<FsCompletedDay>> = flow {
        val path = "users/$uid/completedDays"
        emitAll(
            db.collection("users").document(uid).collection("completedDays")
                .snapshots()
                .map { snap -> snap.toObjects(FsCompletedDay::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleStreamError(it, OperationType.LIST, path, uid) }
        )
    }

    fun observeMeasurements(uid: String): Flow<List<FsMeasurement>> = flow {
        val path = "users/$uid/measurements"
        emitAll(
            db.collection("users").document(uid).collection("measurements")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsMeasurement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, path, uid) }
        )
    }

    fun observeBookmarks(uid: String): Flow<List<FsBookmark>> = flow {
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .snapshots()
                .map { snap -> snap.toObjects(FsBookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleStreamError(it, OperationType.LIST, path, uid) }
        )
    }

    fun observeReadingProgress(uid: String): Flow<List<FsReadingProgress>> = flow {
        val path = "users/$uid/readingProgress"
        emitAll(
            db.collection("users").document(uid).collection("readingProgress")
                .snapshots()
                .map { snap -> snap.toObjects(FsReadingProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { handleStreamError(it, OperationType.LIST, path, uid) }
        )
    }

    suspend fun saveFullPrefsIfMissing(prefs: UserPrefs): Result<Unit> {
        var docPath = "users/unknown/profile/settings"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("profile").document("settings")
            docPath = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "language" to prefs.language.name,
                    "themeMode" to prefs.themeMode.name,
                    "soundEnabled" to prefs.soundEnabled,
                    "vibrationEnabled" to prefs.vibrationEnabled,
                    "readerFontSizeSp" to prefs.readerFontSizeSp.coerceIn(13f, 24f).toDouble(),
                    "readerTheme" to prefs.readerTheme.name,
                    "readerUseSerif" to prefs.readerUseSerif,
                    "readerLineSpacing" to prefs.readerLineSpacing.name,
                    "lastReadChapterId" to prefs.lastReadChapterId.ifBlank { "intro" }.take(64),
                    "disclaimerAccepted" to prefs.disclaimerAccepted,
                    "onboardingCompleted" to prefs.onboardingCompleted,
                    "age" to prefs.age.coerceIn(0, 120).toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (prefs.displayName.isNotBlank()) payload["displayName"] = prefs.displayName.trim().take(80)
                if (prefs.country.isNotBlank()) payload["country"] = prefs.country.trim().take(80)
                if (prefs.region.isNotBlank()) payload["region"] = prefs.region.trim().take(80)
                if (prefs.city.isNotBlank()) payload["city"] = prefs.city.trim().take(80)
                if (prefs.address.isNotBlank()) payload["address"] = prefs.address.trim().take(160)
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePrefsField(fields: Map<String, Any>, fallbackPrefs: UserPrefs): Result<Unit> {
        var docPath = "users/unknown/profile/settings"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("profile").document("settings")
            docPath = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                saveFullPrefsIfMissing(fallbackPrefs)
            }
            val safeUpdates = HashMap(fields)
            safeUpdates["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setCompletedDay(dayKey: String, weekNumber: Int, dayIndex: Int, completed: Boolean): Result<Unit> {
        var docPath = "users/unknown/completedDays/$dayKey"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("completedDays").document(dayKey)
            docPath = ref.path
            if (completed) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "weekNumber" to weekNumber.coerceIn(1, 5),
                        "dayIndex" to dayIndex.coerceIn(0, 6),
                        "completedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (completed) OperationType.WRITE else OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMeasurement(lengthCm: Float, girthCm: Float, note: String): Result<Unit> {
        var docPath = "users/unknown/measurements"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("measurements").document()
            docPath = ref.path
            val cleanNote = note.trim().take(300)
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "lengthCm" to lengthCm.toDouble().coerceIn(0.1, 100.0),
                "girthCm" to girthCm.toDouble().coerceIn(0.1, 100.0),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote.isNotEmpty()) payload["note"] = cleanNote
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMeasurement(docId: String): Result<Unit> {
        var docPath = "users/unknown/measurements/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("measurements").document(docId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setBookmark(chapterId: String, bookmarked: Boolean): Result<Unit> {
        var docPath = "users/unknown/bookmarks/$chapterId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("bookmarks").document(chapterId)
            docPath = ref.path
            if (bookmarked) {
                ref.set(mapOf("userId" to uid, "savedAt" to FieldValue.serverTimestamp())).await()
            } else {
                ref.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (bookmarked) OperationType.WRITE else OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveReadingProgress(chapterId: String, lastBlockIndex: Int, totalBlocks: Int): Result<Unit> {
        var docPath = "users/unknown/readingProgress/$chapterId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("readingProgress").document(chapterId)
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "lastBlockIndex" to lastBlockIndex.coerceIn(0, 10000),
                    "totalBlocks" to totalBlocks.coerceIn(1, 10000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllUserData(): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            listOf("completedDays", "measurements", "bookmarks", "readingProgress").forEach { col ->
                path = "users/$uid/$col"
                val snap = userRef.collection(col).get().await()
                if (!snap.isEmpty) {
                    val batch = db.batch()
                    snap.documents.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeSharedPdfs(uid: String): Flow<List<FsSharedPdf>> = flow {
        val path = "sharedPdfs"
        emitAll(
            db.collection("sharedPdfs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsSharedPdf::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, path, uid) }
        )
    }

    fun observeSharedVideos(uid: String): Flow<List<FsSharedVideo>> = flow {
        val path = "sharedVideos"
        emitAll(
            db.collection("sharedVideos")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsSharedVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, path, uid) }
        )
    }

    fun observeSharedCourses(uid: String): Flow<List<FsSharedCourse>> = flow {
        val path = "sharedCourses"
        emitAll(
            db.collection("sharedCourses")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsSharedCourse::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { handleStreamError(it, OperationType.LIST, path, uid) }
        )
    }

    suspend fun publishSharedPdf(
        pdfId: String,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        secureUrl: String,
        publicId: String,
        pageCount: Int,
        fileSizeBytes: Long,
        coverThumbBase64: String,
        coverImageUrl: String,
        language: AppLanguage,
        isAdultContent: Boolean,
        uploadedByName: String
    ): Result<Unit> {
        var docPath = "sharedPdfs/$pdfId"
        return try {
            val uid = requireUserId()
            val safeId = pdfId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64).ifBlank {
                error("Invalid PDF ID")
            }
            val ref = db.collection("sharedPdfs").document(safeId)
            docPath = ref.path
            val payload = mutableMapOf<String, Any>(
                "title" to title.trim().ifBlank { "PDF" }.take(120),
                "priceKgs" to priceKgs.coerceIn(0, 1_000_000).toLong(),
                "secureUrl" to secureUrl.trim().take(500),
                "publicId" to publicId.trim().take(256),
                "pageCount" to pageCount.coerceIn(1, 5000).toLong(),
                "fileSizeBytes" to fileSizeBytes.coerceIn(1L, 104_857_600L),
                "language" to language.name,
                "isAdultContent" to isAdultContent,
                "uploadedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (description.isNotBlank()) payload["description"] = description.trim().take(1000)
            if (previewText.isNotBlank()) payload["previewText"] = previewText.trim().take(600)
            if (coverThumbBase64.isNotBlank() && coverThumbBase64.length <= 60_000) {
                payload["coverThumbBase64"] = coverThumbBase64
            }
            if (coverImageUrl.isNotBlank()) payload["coverImageUrl"] = coverImageUrl.trim().take(500)
            val cleanName = uploadedByName.trim().take(80)
            if (cleanName.isNotEmpty()) payload["uploadedByName"] = cleanName
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSharedPdf(pdfId: String): Result<Unit> = deleteSharedDoc("sharedPdfs", pdfId)

    suspend fun publishSharedVideo(
        videoId: String,
        title: String,
        description: String,
        previewText: String,
        priceKgs: Int,
        videoUrl: String,
        videoPublicId: String,
        coverImageUrl: String,
        coverThumbBase64: String,
        fileSizeBytes: Long,
        durationSec: Int,
        language: AppLanguage,
        isAdultContent: Boolean,
        uploadedByName: String
    ): Result<Unit> {
        var docPath = "sharedVideos/$videoId"
        return try {
            val uid = requireUserId()
            val safeId = videoId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64).ifBlank {
                error("Invalid Video ID")
            }
            val ref = db.collection("sharedVideos").document(safeId)
            docPath = ref.path
            val payload = mutableMapOf<String, Any>(
                "title" to title.trim().ifBlank { "Video" }.take(120),
                "priceKgs" to priceKgs.coerceIn(0, 1_000_000).toLong(),
                "videoUrl" to videoUrl.trim().take(500),
                "videoPublicId" to videoPublicId.trim().take(256),
                "fileSizeBytes" to fileSizeBytes.coerceIn(1L, 104_857_600L),
                "durationSec" to durationSec.coerceIn(0, 7200).toLong(),
                "language" to language.name,
                "isAdultContent" to isAdultContent,
                "uploadedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (description.isNotBlank()) payload["description"] = description.trim().take(1000)
            if (previewText.isNotBlank()) payload["previewText"] = previewText.trim().take(600)
            if (coverImageUrl.isNotBlank()) payload["coverImageUrl"] = coverImageUrl.trim().take(500)
            if (coverThumbBase64.isNotBlank() && coverThumbBase64.length <= 60_000) {
                payload["coverThumbBase64"] = coverThumbBase64
            }
            val cleanName = uploadedByName.trim().take(80)
            if (cleanName.isNotEmpty()) payload["uploadedByName"] = cleanName
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSharedVideo(videoId: String): Result<Unit> = deleteSharedDoc("sharedVideos", videoId)

    suspend fun publishSharedCourse(
        courseId: String,
        title: String,
        summary: String,
        previewText: String,
        priceKgs: Int,
        instructions: String,
        durationMinutes: Int,
        category: String,
        imageUrl: String,
        imagePublicId: String,
        imageThumbBase64: String,
        language: AppLanguage,
        isAdultContent: Boolean,
        uploadedByName: String
    ): Result<Unit> {
        var docPath = "sharedCourses/$courseId"
        return try {
            val uid = requireUserId()
            val safeId = courseId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64).ifBlank {
                error("Invalid Course ID")
            }
            val ref = db.collection("sharedCourses").document(safeId)
            docPath = ref.path
            val payload = mutableMapOf<String, Any>(
                "title" to title.trim().ifBlank { "Course" }.take(120),
                "summary" to summary.trim().ifBlank { title.trim().ifBlank { "Course" } }.take(600),
                "priceKgs" to priceKgs.coerceIn(0, 1_000_000).toLong(),
                "durationMinutes" to durationMinutes.coerceIn(1, 300).toLong(),
                "language" to language.name,
                "isAdultContent" to isAdultContent,
                "uploadedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (previewText.isNotBlank()) payload["previewText"] = previewText.trim().take(600)
            if (instructions.isNotBlank()) payload["instructions"] = instructions.trim().take(4000)
            if (category.isNotBlank()) payload["category"] = category.trim().take(60)
            if (imageUrl.isNotBlank()) payload["imageUrl"] = imageUrl.trim().take(500)
            if (imagePublicId.isNotBlank()) payload["imagePublicId"] = imagePublicId.trim().take(256)
            if (imageThumbBase64.isNotBlank() && imageThumbBase64.length <= 60_000) {
                payload["imageThumbBase64"] = imageThumbBase64
            }
            val cleanName = uploadedByName.trim().take(80)
            if (cleanName.isNotEmpty()) payload["uploadedByName"] = cleanName
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSharedCourse(courseId: String): Result<Unit> = deleteSharedDoc("sharedCourses", courseId)

    private suspend fun deleteSharedDoc(collection: String, docId: String): Result<Unit> {
        var docPath = "$collection/$docId"
        return try {
            requireUserId()
            val safeId = docId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64)
            require(safeId.isNotBlank())
            val ref = db.collection(collection).document(safeId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---------- Wallet, Payment Requisites, Top-Up Requests & Atomic Purchases ----------

    fun observePaymentSettings(uid: String): Flow<PaymentSettings> = flow {
        val path = "appConfig/paymentSettings"
        emitAll(
            db.collection("appConfig").document("paymentSettings")
                .snapshots()
                .map { snap ->
                    val dto = snap.toObject(FsPaymentSettings::class.java)
                    if (dto == null) PaymentSettings()
                    else PaymentSettings(
                        mbankNumber = dto.mbankNumber,
                        mbankName = dto.mbankName,
                        obankNumber = dto.obankNumber,
                        obankName = dto.obankName,
                        note = dto.note
                    )
                }
                .catch { handleStreamError(it, OperationType.GET, path, uid) }
        )
    }

    suspend fun savePaymentSettings(settings: PaymentSettings): Result<Unit> {
        val docPath = "appConfig/paymentSettings"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            payload["mbankNumber"] = settings.mbankNumber.trim().take(40)
            payload["mbankName"] = settings.mbankName.trim().take(80)
            payload["obankNumber"] = settings.obankNumber.trim().take(40)
            payload["obankName"] = settings.obankName.trim().take(80)
            payload["note"] = settings.note.trim().take(400)
            db.collection("appConfig").document("paymentSettings").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeWallet(uid: String): Flow<WalletAccount> = flow {
        val path = "users/$uid/wallet/account"
        emitAll(
            db.collection("users").document(uid).collection("wallet").document("account")
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) WalletAccount(userId = uid, balanceKgs = 0L)
                    else snap.toObject(FsWalletAccount::class.java)?.let {
                        WalletAccount(
                            userId = it.userId.ifBlank { uid },
                            balanceKgs = it.balanceKgs.coerceAtLeast(0L),
                            lastPurchaseId = it.lastPurchaseId
                        )
                    } ?: WalletAccount(userId = uid, balanceKgs = 0L)
                }
                .catch { handleStreamError(it, OperationType.GET, path, uid) }
        )
    }

    suspend fun ensureWalletInitialized(): Result<Unit> {
        var docPath = "users/unknown/wallet/account"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("wallet").document("account")
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "balanceKgs" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observePurchases(uid: String): Flow<List<PurchaseItem>> = flow {
        val path = "users/$uid/purchases"
        emitAll(
            db.collection("users").document(uid).collection("purchases")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsPurchase::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { dto ->
                            PurchaseItem(
                                id = dto.id,
                                itemType = enumValues<UploadContentType>().firstOrNull { it.name == dto.itemType } ?: UploadContentType.PDF,
                                itemId = dto.itemId,
                                title = dto.title,
                                priceKgs = dto.priceKgs.toInt(),
                                purchasedAtMillis = dto.purchasedAt?.toDate()?.time ?: 0L
                            )
                        }
                        .sortedByDescending { it.purchasedAtMillis }
                }
                .catch { handleStreamError(it, OperationType.LIST, path, uid) }
        )
    }

    suspend fun purchaseItemAtomically(target: PaywallTarget): Result<Unit> {
        var docPath = "users/unknown/purchases"
        return try {
            val uid = requireUserId()
            val purchaseId = PurchaseItem.keyFor(target.itemType, target.itemId)
            val walletRef = db.collection("users").document(uid).collection("wallet").document("account")
            val purchaseRef = db.collection("users").document(uid).collection("purchases").document(purchaseId)
            docPath = purchaseRef.path

            val collectionName = when (target.itemType) {
                UploadContentType.PDF -> "sharedPdfs"
                UploadContentType.VIDEO -> "sharedVideos"
                UploadContentType.COURSE -> "sharedCourses"
            }
            val itemRef = db.collection(collectionName).document(target.itemId)

            db.runTransaction { tx ->
                val itemSnap = tx.get(itemRef)
                check(itemSnap.exists()) { "Item not found" }
                val realPrice = (itemSnap.getLong("priceKgs") ?: 0L).coerceAtLeast(0L)
                check(realPrice > 0L) { "Item is free" }

                val existingPurchase = tx.get(purchaseRef)
                if (existingPurchase.exists()) return@runTransaction null

                val walletSnap = tx.get(walletRef)
                val currentBalance = walletSnap.getLong("balanceKgs") ?: 0L
                check(currentBalance >= realPrice) { "INSUFFICIENT_BALANCE" }

                tx.update(
                    walletRef,
                    mapOf(
                        "balanceKgs" to (currentBalance - realPrice),
                        "lastPurchaseId" to purchaseId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    purchaseRef,
                    mapOf(
                        "userId" to uid,
                        "itemType" to target.itemType.name,
                        "itemId" to target.itemId,
                        "title" to target.title.trim().take(120),
                        "priceKgs" to realPrice,
                        "purchasedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeUserTopUpRequests(uid: String): Flow<List<TopUpRequestItem>> = flow {
        val path = "topUpRequests"
        emitAll(
            db.collection("topUpRequests")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap -> snap.toObjects(FsTopUpRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).map(::mapTopUp).sortedByDescending { it.createdAtMillis } }
                .catch { handleStreamError(it, OperationType.LIST, path, uid) }
        )
    }

    fun observeAllTopUpRequests(uid: String): Flow<List<TopUpRequestItem>> = flow {
        val path = "topUpRequests"
        emitAll(
            db.collection("topUpRequests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FsTopUpRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map(::mapTopUp)
                        .sortedWith(compareBy<TopUpRequestItem> { if (it.status == TopUpStatus.PENDING) 0 else 1 }.thenByDescending { it.createdAtMillis })
                }
                .catch { handleStreamError(it, OperationType.LIST, path, uid) }
        )
    }

    private fun mapTopUp(dto: FsTopUpRequest): TopUpRequestItem = TopUpRequestItem(
        id = dto.id,
        userId = dto.userId,
        userName = dto.userName,
        userEmail = dto.userEmail,
        bank = enumValues<TopUpBank>().firstOrNull { it.name == dto.bank } ?: TopUpBank.MBANK,
        amountKgs = dto.amountKgs.toInt(),
        senderPhone = dto.senderPhone,
        receiptUrl = dto.receiptUrl,
        receiptThumbBase64 = dto.receiptThumbBase64,
        note = dto.note,
        status = enumValues<TopUpStatus>().firstOrNull { it.name == dto.status } ?: TopUpStatus.PENDING,
        createdAtMillis = dto.createdAt?.toDate()?.time ?: 0L
    )

    suspend fun submitTopUpRequest(
        userName: String,
        userEmail: String,
        bank: TopUpBank,
        amountKgs: Int,
        senderPhone: String,
        receiptUrl: String,
        receiptThumbBase64: String,
        note: String
    ): Result<Unit> {
        var docPath = "topUpRequests"
        return try {
            val uid = requireUserId()
            val ref = db.collection("topUpRequests").document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "bank" to bank.name,
                "amountKgs" to amountKgs.coerceIn(10, 1_000_000).toLong(),
                "status" to TopUpStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (userName.isNotBlank()) payload["userName"] = userName.trim().take(80)
            if (userEmail.isNotBlank()) payload["userEmail"] = userEmail.trim().take(120)
            if (senderPhone.isNotBlank()) payload["senderPhone"] = senderPhone.trim().take(40)
            if (receiptUrl.isNotBlank()) payload["receiptUrl"] = receiptUrl.trim().take(500)
            if (receiptThumbBase64.isNotBlank() && receiptThumbBase64.length <= 60_000) {
                payload["receiptThumbBase64"] = receiptThumbBase64
            }
            if (note.isNotBlank()) payload["note"] = note.trim().take(300)
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun approveTopUpRequest(request: TopUpRequestItem): Result<Unit> {
        val docPath = "topUpRequests/${request.id}"
        return try {
            requireUserId()
            val reqRef = db.collection("topUpRequests").document(request.id)
            val walletRef = db.collection("users").document(request.userId).collection("wallet").document("account")

            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                check(reqSnap.exists()) { "Request not found" }
                val currentStatus = reqSnap.getString("status") ?: "PENDING"
                check(currentStatus == TopUpStatus.PENDING.name) { "Already processed" }
                val amount = (reqSnap.getLong("amountKgs") ?: 0L).coerceAtLeast(0L)

                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) {
                    tx.set(
                        walletRef,
                        mapOf(
                            "userId" to request.userId,
                            "balanceKgs" to amount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val prevBal = walletSnap.getLong("balanceKgs") ?: 0L
                    tx.update(
                        walletRef,
                        mapOf(
                            "balanceKgs" to (prevBal + amount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.update(
                    reqRef,
                    mapOf(
                        "status" to TopUpStatus.APPROVED.name,
                        "processedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rejectTopUpRequest(request: TopUpRequestItem): Result<Unit> {
        val docPath = "topUpRequests/${request.id}"
        return try {
            requireUserId()
            db.collection("topUpRequests").document(request.id).update(
                mapOf(
                    "status" to TopUpStatus.REJECTED.name,
                    "processedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}

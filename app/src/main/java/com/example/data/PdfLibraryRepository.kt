package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Base64
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class PdfLibraryRepository(
    private val context: Context,
    private val dao: WellnessDao
) {
    private val pdfDir: File
        get() = File(context.filesDir, "pdfs").apply { if (!exists()) mkdirs() }

    private val renderMutex = Mutex()
    private val pageCache = object : LruCache<String, Bitmap>(28 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    val pdfsFlow: Flow<List<UserPdfEntity>> = dao.observeUserPdfs()

    fun getPdfFile(fileName: String): File = safeChildFile(fileName)
    fun getThumbFile(thumbFileName: String): File? =
        if (thumbFileName.isBlank()) null else safeChildFile(thumbFileName).takeIf { it.exists() }

    private fun safeChildFile(name: String): File {
        val clean = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val base = pdfDir.canonicalFile
        val target = File(base, clean).canonicalFile
        require(target.path.startsWith(base.path + File.separator)) { "Invalid file path" }
        return target
    }

    fun getSharedCacheFile(sharedId: String): File {
        val safeId = sharedId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return safeChildFile("cloud_$safeId.pdf")
    }

    fun hasSharedCache(sharedId: String): Boolean {
        val f = getSharedCacheFile(sharedId)
        return f.exists() && f.length() > 0L
    }

    suspend fun inspectSelectedPdf(uri: Uri): Result<Pair<String, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val rawName = queryDisplayName(uri) ?: "PDF Book"
            val title = rawName
                .removeSuffix(".pdf")
                .removeSuffix(".PDF")
                .replace("_", " ")
                .trim()
                .ifBlank { "PDF" }
                .take(80)
            val size = queryFileSize(uri)
            title to size
        }
    }

    suspend fun importPdf(uri: Uri, customTitle: String? = null): Result<UserPdfEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val id = UUID.randomUUID().toString().replace("-", "").take(16)
            val fileName = "$id.pdf"
            val destFile = File(pdfDir, fileName)

            val rawName = customTitle?.trim()?.takeIf { it.isNotBlank() } ?: queryDisplayName(uri) ?: "PDF Book"
            val title = rawName
                .removeSuffix(".pdf")
                .removeSuffix(".PDF")
                .replace("_", " ")
                .trim()
                .ifBlank { "PDF" }
                .take(80)

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: error("Cannot open selected PDF file")

            if (destFile.length() == 0L) {
                destFile.delete()
                error("Selected file is empty")
            }

            var pageCount = 0
            var thumbName = ""
            ParcelFileDescriptor.open(destFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount
                    if (pageCount <= 0) error("PDF has no pages")
                    thumbName = renderThumbnail(renderer, id)
                }
            }

            val entity = UserPdfEntity(
                id = id,
                title = title,
                fileName = fileName,
                thumbFileName = thumbName,
                pageCount = pageCount,
                currentPage = 0,
                bookmarkedPagesCsv = "",
                addedAtMillis = System.currentTimeMillis(),
                lastReadAtMillis = System.currentTimeMillis()
            )
            dao.upsertUserPdf(entity)
            entity
        }
    }

    private fun renderThumbnail(renderer: PdfRenderer, id: String): String {
        return runCatching {
            renderer.openPage(0).use { page ->
                val targetW = 320
                val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                val targetH = (targetW * ratio).toInt().coerceIn(200, 520)
                val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                val thumbFileName = "${id}_thumb.jpg"
                FileOutputStream(File(pdfDir, thumbFileName)).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
                }
                bitmap.recycle()
                thumbFileName
            }
        }.getOrDefault("")
    }

    suspend fun renderPage(pdf: UserPdfEntity, pageIndex: Int, targetWidthPx: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            if (pageIndex < 0 || pageIndex >= pdf.pageCount) return@withContext null
            val safeWidth = targetWidthPx.coerceIn(600, 1440)
            val cacheKey = "${pdf.id}_${pageIndex}_$safeWidth"
            pageCache.get(cacheKey)?.let { cached ->
                if (!cached.isRecycled) return@withContext cached
            }

            val file = getPdfFile(pdf.fileName)
            if (!file.exists()) return@withContext null

            renderMutex.withLock {
                pageCache.get(cacheKey)?.let { cached ->
                    if (!cached.isRecycled) return@withLock cached
                }
                runCatching {
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            if (pageIndex >= renderer.pageCount) return@use null
                            renderer.openPage(pageIndex).use { page ->
                                val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                                val w = safeWidth
                                val h = (w * ratio).toInt().coerceIn(300, 2400)
                                val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                bitmap.eraseColor(Color.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                pageCache.put(cacheKey, bitmap)
                                bitmap
                            }
                        }
                    }
                }.getOrNull()
            }
        }

    suspend fun updateCurrentPage(id: String, pageIndex: Int) = withContext(Dispatchers.IO) {
        dao.updatePdfPage(id, pageIndex.coerceAtLeast(0))
    }

    suspend fun toggleBookmarkPage(pdf: UserPdfEntity, pageIndex: Int): Set<Int> = withContext(Dispatchers.IO) {
        val updated = pdf.bookmarkedPages.toMutableSet()
        if (!updated.add(pageIndex)) updated.remove(pageIndex)
        val csv = updated.sorted().joinToString(",")
        dao.updatePdfBookmarks(pdf.id, csv)
        updated
    }

    suspend fun deletePdf(pdf: UserPdfEntity) = withContext(Dispatchers.IO) {
        runCatching { getPdfFile(pdf.fileName).delete() }
        if (pdf.thumbFileName.isNotBlank()) {
            runCatching { File(pdfDir, pdf.thumbFileName).delete() }
        }
        dao.deleteUserPdf(pdf.id)
    }

    suspend fun createTinyCoverBase64(pdf: UserPdfEntity): String = withContext(Dispatchers.IO) {
        val file = getPdfFile(pdf.fileName)
        if (!file.exists()) return@withContext ""
        runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return@use ""
                    renderer.openPage(0).use { page ->
                        val targetW = 180
                        val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                        val targetH = (targetW * ratio).toInt().coerceIn(120, 300)
                        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val out = ByteArrayOutputStream()
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 52, out)
                        bitmap.recycle()
                        val bytes = out.toByteArray()
                        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        if (encoded.length <= 40_000) encoded else ""
                    }
                }
            }
        }.getOrDefault("")
    }

    suspend fun registerSharedPdfCache(shared: SharedPdfItem, cachedFile: File): UserPdfEntity =
        withContext(Dispatchers.IO) {
            val localId = "cloud_${shared.id}"
            var pageCount = shared.pageCount.coerceAtLeast(1)
            var thumbName = ""
            runCatching {
                ParcelFileDescriptor.open(cachedFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        pageCount = renderer.pageCount.coerceAtLeast(1)
                        thumbName = renderThumbnail(renderer, localId)
                    }
                }
            }
            val entity = UserPdfEntity(
                id = localId,
                title = shared.title,
                fileName = cachedFile.name,
                thumbFileName = thumbName,
                pageCount = pageCount,
                currentPage = 0,
                bookmarkedPagesCsv = "",
                addedAtMillis = System.currentTimeMillis(),
                lastReadAtMillis = System.currentTimeMillis()
            )
            dao.upsertUserPdf(entity)
            entity
        }

    suspend fun removeSharedCache(sharedId: String) = withContext(Dispatchers.IO) {
        val localId = "cloud_$sharedId"
        runCatching { getSharedCacheFile(sharedId).delete() }
        runCatching { safeChildFile("${localId}_thumb.jpg").delete() }
        dao.deleteUserPdf(localId)
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    private fun queryFileSize(uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else 0L
                } else 0L
            } ?: 0L
        }.getOrDefault(0L)
    }
}

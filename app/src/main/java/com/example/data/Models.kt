package com.example.data

import com.example.ui.theme.ThemeMode

/**
 * Primary administrator account allowed to publish/remove shared PDFs, Shorts videos,
 * and custom exercises/courses. Enforced server-side in firestore.rules via verified email.
 */
const val ADMIN_EMAIL = "abdullaisaevv123@gmail.com"

enum class AppLanguage(val code: String, val nativeLabel: String, val shortCode: String) {
    KY("KY", "Кыргызча", "KY"),
    RU("RU", "Русский", "RU"),
    UZ("UZ", "O'zbekcha", "UZ")
}

/**
 * 5-tab navigation requested by the user:
 * 1. HOME (Башкы)
 * 2. BOOK (Китеп)
 * 3. VIDEO (Видео — Shorts feed)
 * 4. TRAINING (Тренинг — Exercises + Courses + Schedule + Journal + Timer)
 * 5. PROFILE (Профиль)
 */
enum class AppTab(val label: String) {
    HOME("Башкы"),
    BOOK("Китеп"),
    VIDEO("Видео"),
    TRAINING("Тренинг"),
    PROFILE("Профиль")
}

enum class UploadContentType {
    PDF,
    VIDEO,
    COURSE
}

enum class GuideTopicId {
    IDEA, LEVEL, SAFETY
}

enum class ExerciseId(val stepIndex: Int) {
    WARMUP(0),
    STRETCH(1),
    JELQ(2),
    KEGEL(3)
}

enum class ReaderThemeMode(val label: String) {
    LIGHT("Жарык"),
    SEPIA("Сепия"),
    DARK("Түнкү")
}

enum class ReaderLineSpacing(val label: String, val multiplier: Float) {
    COMPACT("Тыгыз", 1.45f),
    COMFORT("Ыңгайлуу", 1.68f),
    WIDE("Кенен", 1.92f)
}

data class MeasurementItem(
    val id: String,
    val recordedAtMillis: Long,
    val lengthCm: Float,
    val girthCm: Float,
    val note: String = ""
)

data class ReadingProgressItem(
    val chapterId: String,
    val lastBlockIndex: Int,
    val totalBlocks: Int
)

data class SharedPdfItem(
    val id: String,
    val title: String,
    val description: String = "",
    val previewText: String = "",
    val priceKgs: Int = 0,
    val secureUrl: String,
    val publicId: String,
    val pageCount: Int,
    val fileSizeBytes: Long,
    val coverThumbBase64: String = "",
    val coverImageUrl: String = "",
    val language: AppLanguage = AppLanguage.KY,
    val isAdultContent: Boolean = false,
    val uploadedByUid: String,
    val uploadedByName: String,
    val createdAtMillis: Long
)

data class SharedVideoItem(
    val id: String,
    val title: String,
    val description: String = "",
    val previewText: String = "",
    val priceKgs: Int = 0,
    val videoUrl: String,
    val videoPublicId: String,
    val coverImageUrl: String = "",
    val coverThumbBase64: String = "",
    val fileSizeBytes: Long = 0L,
    val durationSec: Int = 0,
    val language: AppLanguage = AppLanguage.KY,
    val isAdultContent: Boolean = false,
    val uploadedByUid: String,
    val uploadedByName: String,
    val createdAtMillis: Long
)

data class SharedCourseItem(
    val id: String,
    val title: String,
    val summary: String = "",
    val previewText: String = "",
    val priceKgs: Int = 0,
    val instructions: String = "",
    val durationMinutes: Int = 10,
    val category: String = "",
    val imageUrl: String = "",
    val imagePublicId: String = "",
    val imageThumbBase64: String = "",
    val language: AppLanguage = AppLanguage.KY,
    val isAdultContent: Boolean = false,
    val uploadedByUid: String,
    val uploadedByName: String,
    val createdAtMillis: Long
)

enum class TopUpBank(val label: String) {
    MBANK("MBank"),
    OBANK("O!Bank")
}

enum class TopUpStatus {
    PENDING,
    APPROVED,
    REJECTED
}

data class WalletAccount(
    val userId: String = "",
    val balanceKgs: Long = 0L,
    val lastPurchaseId: String = ""
)

data class PurchaseItem(
    val id: String,
    val itemType: UploadContentType,
    val itemId: String,
    val title: String,
    val priceKgs: Int,
    val purchasedAtMillis: Long
) {
    companion object {
        fun keyFor(type: UploadContentType, itemId: String): String =
            "${type.name.lowercase()}_${itemId}"
    }
}

data class TopUpRequestItem(
    val id: String,
    val userId: String,
    val userName: String = "",
    val userEmail: String = "",
    val bank: TopUpBank = TopUpBank.MBANK,
    val amountKgs: Int = 0,
    val senderPhone: String = "",
    val receiptUrl: String = "",
    val receiptThumbBase64: String = "",
    val note: String = "",
    val status: TopUpStatus = TopUpStatus.PENDING,
    val createdAtMillis: Long = 0L
)

data class PaymentSettings(
    val mbankNumber: String = "",
    val mbankName: String = "",
    val obankNumber: String = "",
    val obankName: String = "",
    val note: String = ""
) {
    val isConfigured: Boolean
        get() = mbankNumber.isNotBlank() || obankNumber.isNotBlank()
}

data class PaywallTarget(
    val itemType: UploadContentType,
    val itemId: String,
    val title: String,
    val previewText: String,
    val priceKgs: Int,
    val coverThumbBase64: String,
    val language: AppLanguage,
    val isAdultContent: Boolean
)

data class ExerciseInfo(
    val id: ExerciseId,
    val title: String,
    val shortTitle: String,
    val durationMinutes: Int,
    val levelRange: String,
    val summary: String,
    val steps: List<String>,
    val tip: String,
    val isOptional: Boolean = false
)

data class GuideItem(
    val id: GuideTopicId,
    val title: String,
    val subtitle: String,
    val badge: String,
    val bullets: List<String>,
    val warningText: String? = null
)

data class WeekSchedule(
    val weekNumber: Int,
    val title: String,
    val jelqRange: String,
    val guidance: String,
    val workoutDayIndices: Set<Int> = setOf(0, 2, 4) // Mon, Wed, Fri
)

sealed class BookBlock {
    data class Heading(val text: String) : BookBlock()
    data class Page(val label: String) : BookBlock()
    data class Paragraph(val text: String) : BookBlock()
}

data class BookChapter(
    val id: String,
    val order: Int,
    val title: String,
    val subtitle: String,
    val pageRange: String,
    val readMinutes: Int,
    val blocks: List<BookBlock>
)

data class ChapterSearchResult(
    val chapter: BookChapter,
    val matchCount: Int,
    val snippet: String
)

data class UserPrefs(
    val language: AppLanguage = AppLanguage.KY,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val readerFontSizeSp: Float = 16f,
    val readerTheme: ReaderThemeMode = ReaderThemeMode.LIGHT,
    val readerUseSerif: Boolean = true,
    val readerLineSpacing: ReaderLineSpacing = ReaderLineSpacing.COMFORT,
    val lastReadChapterId: String = "intro",
    val disclaimerAccepted: Boolean = false,
    // Onboarding & Profile fields
    val onboardingCompleted: Boolean = false,
    val displayName: String = "",
    val age: Int = 0,
    val country: String = "",
    val region: String = "",
    val city: String = "",
    val address: String = ""
) {
    val isAdult: Boolean
        get() = age >= 18

    val locationSummary: String
        get() = listOf(country, region, city)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(", ")
}

data class TimerState(
    val activeStepIndex: Int = 0,
    val secondsLeft: Int = 10 * 60,
    val totalSeconds: Int = 10 * 60,
    val isRunning: Boolean = false,
    val autoChain: Boolean = true,
    val sessionCompleted: Boolean = false,
    val isBreathingMode: Boolean = false,
    val breathingPhase: BreathingPhase = BreathingPhase.INHALE,
    val breathingSecondsLeft: Int = 4,
    val breathingCycleCount: Int = 0
)

enum class BreathingPhase(val label: String, val hint: String, val durationSec: Int) {
    INHALE("Дем алыңыз", "Мурдуңуз менен жай", 4),
    HOLD("Кармап туруңуз", "Тынч бошоңдоп", 7),
    EXHALE("Чыгарыңыз", "Оозуңуз менен акырын", 8)
}

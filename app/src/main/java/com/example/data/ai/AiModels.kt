package com.example.data.ai

import com.example.data.model.Birthday
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

enum class ExtractionState {
    READY,
    NEEDS_CLARIFICATION,
    DUPLICATE_SUSPECTED,
    INVALID
}

data class ClarificationOption(
    val id: String,
    val title: String,
    val description: String = "",
    val resolvedMonth: Int? = null,
    val resolvedDay: Int? = null,
    val resolvedYear: Int? = null,
    val resolvedName: String? = null
)

data class ExtractedBirthday(
    val tempId: String = UUID.randomUUID().toString(),
    var name: String = "",
    var birthMonth: Int = 0,
    var birthDay: Int = 0,
    var birthYear: Int? = null,
    var relationship: String = "",
    var notes: String = "",
    var isReminderEnabled: Boolean = true,
    var reminderDaysBefore: Int = 7,
    var reminderTimeHour: Int = 9,
    var reminderTimeMinute: Int = 0,

    // Validation & State
    var state: ExtractionState = ExtractionState.READY,
    var issues: List<String> = emptyList(),
    var missingName: Boolean = false,
    var isAmbiguousDate: Boolean = false,
    var ambiguousOptions: List<ClarificationOption> = emptyList(),

    // Duplicate tracking
    var isInternalDuplicate: Boolean = false,
    var isExistingDuplicate: Boolean = false,
    var duplicateMatchText: String = "",

    // Source context & exact location tracking
    var originalSourceText: String = "",
    var sectionHeading: String? = null,
    var entryIndexInSection: Int? = null,
    var lineNumberInInput: Int = 0,
    var surroundingContext: String = ""
) {
    val needsClarification: Boolean
        get() = state == ExtractionState.NEEDS_CLARIFICATION || missingName || isAmbiguousDate || birthMonth !in 1..12 || birthDay !in 1..31

    fun formattedDate(): String {
        if (birthMonth !in 1..12 || birthDay !in 1..31) return "Date pending"
        val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val monthName = months.getOrElse(birthMonth - 1) { "Month $birthMonth" }
        return if (birthYear != null && birthYear!! > 0) {
            "$monthName $birthDay, $birthYear"
        } else {
            "$monthName $birthDay"
        }
    }

    fun locationDescription(): String {
        val sb = StringBuilder()
        if (!sectionHeading.isNullOrBlank()) {
            sb.append(sectionHeading)
            if (entryIndexInSection != null) {
                sb.append(" → line $entryIndexInSection")
            }
        }
        if (lineNumberInInput > 0) {
            if (sb.isNotEmpty()) sb.append(" • ")
            sb.append("Input line $lineNumberInInput")
        }
        return if (sb.isNotEmpty()) sb.toString() else "Entry in input"
    }

    fun toBirthday(): Birthday {
        return Birthday(
            name = name.trim(),
            birthMonth = birthMonth.coerceIn(1, 12),
            birthDay = birthDay.coerceIn(1, 31),
            birthYear = birthYear,
            relationship = relationship.trim(),
            notes = notes.trim(),
            isReminderEnabled = isReminderEnabled,
            reminderDaysBefore = reminderDaysBefore,
            reminderTimeHour = reminderTimeHour,
            reminderTimeMinute = reminderTimeMinute
        )
    }
}

data class AiParseResult(
    val originalPrompt: String,
    val items: List<ExtractedBirthday>,
    val rawAiMessage: String = "",
    val error: String? = null
) {
    val totalCount: Int = items.size
    val readyCount: Int = items.count { it.state == ExtractionState.READY && !it.needsClarification }
    val needsClarificationCount: Int = items.count { it.needsClarification }
    val duplicateCount: Int = items.count { it.state == ExtractionState.DUPLICATE_SUSPECTED || it.isInternalDuplicate || it.isExistingDuplicate }
    val invalidCount: Int = items.count { it.state == ExtractionState.INVALID }
}

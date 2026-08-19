package com.example.data.ai

import com.example.BuildConfig
import com.example.data.model.Birthday
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import java.util.concurrent.TimeUnit

class BirthdayAiProcessor(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    private val monthMap = mapOf(
        "january" to 1, "jan" to 1,
        "february" to 2, "feb" to 2,
        "march" to 3, "mar" to 3,
        "april" to 4, "apr" to 4,
        "may" to 5,
        "june" to 6, "jun" to 6,
        "july" to 7, "jul" to 7,
        "august" to 8, "aug" to 8,
        "september" to 9, "sep" to 9, "sept" to 9,
        "october" to 10, "oct" to 10,
        "november" to 11, "nov" to 11,
        "december" to 12, "dec" to 12
    )

    private val relationships = listOf(
        "friend", "best friend", "brother", "sister", "mother", "mom", "father", "dad",
        "parent", "partner", "wife", "husband", "fiancé", "fiancée", "girlfriend", "boyfriend",
        "cousin", "aunt", "uncle", "niece", "nephew", "grandmother", "grandma",
        "grandfather", "grandpa", "son", "daughter", "colleague", "coworker", "boss", "manager", "neighbor"
    )

    /**
     * Process raw text input (large messy lists, sentences, bulleted entries).
     */
    suspend fun processInput(
        input: String,
        existingBirthdays: List<Birthday> = emptyList()
    ): AiParseResult = withContext(Dispatchers.IO) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return@withContext AiParseResult(
                originalPrompt = input,
                items = emptyList(),
                error = "Please enter some birthday information to process."
            )
        }

        // Process with local NLP engine that handles line-by-line section headings, bullets, and exact locations
        val result = parseStructuredText(input, existingBirthdays)
        result
    }

    /**
     * Complete line-by-line structured text parsing engine.
     */
    fun parseStructuredText(
        input: String,
        existingBirthdays: List<Birthday> = emptyList()
    ): AiParseResult {
        val rawLines = input.split(Regex("[\\r\\n]+"))
        val extractedItems = mutableListOf<ExtractedBirthday>()

        var currentSectionHeading: String? = null
        var currentSectionIndex = 0

        for ((lineIdx, rawLine) in rawLines.withIndex()) {
            val lineNumber = lineIdx + 1
            val trimmedLine = rawLine.trim()
            if (trimmedLine.isEmpty()) continue

            // 1. Check if line is a Month Heading (e.g. "January", "February", "## May", "Month: June")
            val possibleMonth = matchMonthHeading(trimmedLine)
            if (possibleMonth != null) {
                currentSectionHeading = possibleMonth
                currentSectionIndex = 0
                continue
            }

            // 2. Build surrounding context (up to 2 lines before and 2 lines after)
            val contextStart = (lineIdx - 2).coerceAtLeast(0)
            val contextEnd = (lineIdx + 2).coerceAtMost(rawLines.size - 1)
            val contextLines = mutableListOf<String>()
            for (c in contextStart..contextEnd) {
                val prefix = if (c == lineIdx) "→ " else "  "
                contextLines.add("$prefix${rawLines[c].trim()}")
            }
            val surroundingContext = contextLines.joinToString("\n")

            currentSectionIndex++

            // 3. Parse individual entry line
            val parsedItem = parseLineEntry(
                rawLine = trimmedLine,
                lineNumber = lineNumber,
                sectionHeading = currentSectionHeading,
                entryIndex = currentSectionIndex,
                surroundingContext = surroundingContext
            )

            if (parsedItem != null) {
                extractedItems.add(parsedItem)
            }
        }

        // Fallback: If no items were parsed line-by-line (e.g. single sentence without newlines)
        if (extractedItems.isEmpty()) {
            val singleParts = splitSentenceIntoEntries(input)
            for ((idx, part) in singleParts.withIndex()) {
                val parsed = parseLineEntry(
                    rawLine = part,
                    lineNumber = idx + 1,
                    sectionHeading = null,
                    entryIndex = idx + 1,
                    surroundingContext = part
                )
                if (parsed != null) extractedItems.add(parsed)
            }
        }

        // 4. Perform Duplicate Detection within batch and against existing DB
        checkDuplicates(extractedItems, existingBirthdays)

        return AiParseResult(
            originalPrompt = input,
            items = extractedItems
        )
    }

    private fun matchMonthHeading(line: String): String? {
        val clean = line.replace(Regex("^[#*\\-•]+\\s*"), "")
            .replace(Regex("[:;]$"), "")
            .trim()
            .lowercase(Locale.getDefault())

        val months = listOf(
            "january", "february", "march", "april", "may", "june",
            "july", "august", "september", "october", "november", "december"
        )

        for (m in months) {
            if (clean == m || clean == "month $m" || clean.startsWith("$m (") || clean.startsWith("$m -")) {
                return m.replaceFirstChar { it.uppercase() }
            }
        }
        return null
    }

    private fun splitSentenceIntoEntries(input: String): List<String> {
        val parts = input.split(Regex("(?<=[.!?])\\s+|;\\s*|,?\\s+and\\s+(?=[A-Z])|•\\s*"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return if (parts.isNotEmpty()) parts else listOf(input.trim())
    }

    private fun parseLineEntry(
        rawLine: String,
        lineNumber: Int,
        sectionHeading: String?,
        entryIndex: Int,
        surroundingContext: String
    ): ExtractedBirthday? {
        // Remove leading bullet characters
        val cleanLine = rawLine.replace(Regex("^[•\\-*+>0-9.)\\s]+"), "").trim()
        if (cleanLine.isEmpty()) return null

        var name = ""
        var birthMonth = 0
        var birthDay = 0
        var birthYear: Int? = null
        var relationship = ""
        var notes = ""
        var isReminderEnabled = true
        var reminderDaysBefore = 7

        var isMissingName = false
        var isAmbiguousDate = false
        val ambiguousOptions = mutableListOf<ClarificationOption>()
        val issues = mutableListOf<String>()

        val lower = cleanLine.lowercase(Locale.getDefault())

        // 1. Check reminder preferences
        if (lower.contains("no reminder") || lower.contains("don't remind") || lower.contains("do not remind")) {
            isReminderEnabled = false
        } else if (lower.contains("14 days") || lower.contains("2 weeks")) {
            reminderDaysBefore = 14
        } else if (lower.contains("7 days") || lower.contains("1 week")) {
            reminderDaysBefore = 7
        } else if (lower.contains("3 days")) {
            reminderDaysBefore = 3
        } else if (lower.contains("1 day") || lower.contains("day before")) {
            reminderDaysBefore = 1
        } else if (lower.contains("day of") || lower.contains("same day")) {
            reminderDaysBefore = 0
        }

        // 2. Check relationship keywords
        for (rel in relationships) {
            if (lower.contains(rel)) {
                relationship = rel.replaceFirstChar { it.uppercase() }
                break
            }
        }

        // 3. Separate Name and Date parts
        // Common separators: —, –, -, :, is, born, on, |
        var namePart = ""
        var datePart = cleanLine

        val sepPattern = Regex("^(.*?)(?:[—–\\-:\\|]|\\bis\\b|\\bwas born on\\b|\\bwas born\\b|\\bon\\b)(.*)$", RegexOption.IGNORE_CASE)
        val match = sepPattern.find(cleanLine)

        if (match != null) {
            val potentialName = match.groupValues[1].trim()
            val potentialDate = match.groupValues[2].trim()

            // Check if potentialName contains only a date (e.g. "5/2/2005" with no name before)
            if (isDateOnly(potentialName)) {
                namePart = ""
                datePart = cleanLine
            } else if (potentialName.isNotEmpty()) {
                namePart = potentialName
                datePart = potentialDate
            }
        } else if (isDateOnly(cleanLine)) {
            namePart = ""
            datePart = cleanLine
        } else {
            // Try matching leading name: e.g. "Arun May 12 1995"
            val leadingNameMatch = Regex("^([A-Z][a-zA-Z\\s]{1,25})\\s+([A-Za-z0-9/\\-,\\s]+)$").find(cleanLine)
            if (leadingNameMatch != null) {
                namePart = leadingNameMatch.groupValues[1].trim()
                datePart = leadingNameMatch.groupValues[2].trim()
            }
        }

        name = namePart.replace(Regex("['’]s(?:\\s+birthday)?", RegexOption.IGNORE_CASE), "").trim()

        // Validate Name
        if (name.isBlank() || isDateOnly(name) || monthMap.containsKey(name.lowercase())) {
            name = ""
            isMissingName = true
            issues.add("This birthday has a date, but no person's name.")
        }

        // 4. Parse Date
        // A. Check for Named Month Date: e.g. "March 5, 2006", "May 12", "12 August 2001", "29/03/2006"
        val namedPattern1 = Regex("(January|February|March|April|May|June|July|August|September|Sept|Sep|October|Nov|November|Dec|December)\\s+(\\d{1,2})(?:st|nd|rd|th)?(?:,?\\s+(\\d{4}))?", RegexOption.IGNORE_CASE)
        val namedPattern2 = Regex("(\\d{1,2})(?:st|nd|rd|th)?\\s+(?:of\\s+)?(January|February|March|April|May|June|July|August|September|Sept|Sep|October|Nov|November|Dec|December)(?:,?\\s+(\\d{4}))?", RegexOption.IGNORE_CASE)

        val mMatch1 = namedPattern1.find(datePart)
        val mMatch2 = namedPattern2.find(datePart)

        if (mMatch1 != null) {
            val mName = mMatch1.groupValues[1].lowercase()
            birthMonth = monthMap[mName] ?: 0
            birthDay = mMatch1.groupValues[2].toIntOrNull() ?: 0
            birthYear = mMatch1.groupValues.getOrNull(3)?.toIntOrNull()
        } else if (mMatch2 != null) {
            birthDay = mMatch2.groupValues[1].toIntOrNull() ?: 0
            val mName = mMatch2.groupValues[2].lowercase()
            birthMonth = monthMap[mName] ?: 0
            birthYear = mMatch2.groupValues.getOrNull(3)?.toIntOrNull()
        } else {
            // B. Numeric Date: e.g. 08/01/2005, 5/2/2005, 22/01/2006, 2005-01-08
            val isoPattern = Regex("(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})")
            val numPattern = Regex("(\\d{1,2})[-/](\\d{1,2})(?:[-/](\\d{2,4}))?")

            val isoM = isoPattern.find(datePart)
            val numM = numPattern.find(datePart)

            if (isoM != null) {
                birthYear = isoM.groupValues[1].toIntOrNull()
                birthMonth = isoM.groupValues[2].toIntOrNull() ?: 0
                birthDay = isoM.groupValues[3].toIntOrNull() ?: 0
            } else if (numM != null) {
                val num1 = numM.groupValues[1].toIntOrNull() ?: 0
                val num2 = numM.groupValues[2].toIntOrNull() ?: 0
                val yearVal = numM.groupValues.getOrNull(3)?.let {
                    val y = it.toIntOrNull()
                    if (y != null && y < 100) (if (y > 30) 1900 + y else 2000 + y) else y
                }
                birthYear = yearVal

                // Check Ambiguity: when both numbers are <= 12 and not equal (e.g. 2/3/2005)
                if (num1 in 1..12 && num2 in 1..12 && num1 != num2) {
                    isAmbiguousDate = true
                    val dateRaw = numM.value
                    val ySuffix = if (yearVal != null) " $yearVal" else ""
                    val m1Name = Month.of(num1).getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                    val m2Name = Month.of(num2).getDisplayName(TextStyle.FULL, Locale.ENGLISH)

                    // DD/MM interpretation: num1 is Day, num2 is Month -> e.g. "2 March 2005"
                    val ddMmTitle = "$num1 $m2Name$ySuffix"
                    // MM/DD interpretation: num1 is Month, num2 is Day -> e.g. "3 February 2005" (or "February 2, 2005")
                    val mmDdTitle = "$num2 $m1Name$ySuffix"

                    issues.add("$dateRaw is ambiguous because it could mean $ddMmTitle (DD/MM) or $mmDdTitle (MM/DD).")

                    ambiguousOptions.add(
                        ClarificationOption(
                            id = "opt_dm",
                            title = ddMmTitle,
                            description = "Format: Day/Month/Year (DD/MM/YYYY)",
                            resolvedMonth = num2,
                            resolvedDay = num1,
                            resolvedYear = yearVal
                        )
                    )
                    ambiguousOptions.add(
                        ClarificationOption(
                            id = "opt_md",
                            title = mmDdTitle,
                            description = "Format: Month/Day/Year (MM/DD/YYYY)",
                            resolvedMonth = num1,
                            resolvedDay = num2,
                            resolvedYear = yearVal
                        )
                    )

                    // Provide section heading context if applicable
                    if (sectionHeading != null) {
                        val sectionMonthNum = monthMap[sectionHeading.lowercase()]
                        if (sectionMonthNum == num1) {
                            birthMonth = num1
                            birthDay = num2
                        } else if (sectionMonthNum == num2) {
                            birthMonth = num2
                            birthDay = num1
                        } else {
                            birthMonth = num1
                            birthDay = num2
                        }
                    } else {
                        birthMonth = num1
                        birthDay = num2
                    }
                } else if (num1 in 1..12 && num2 in 1..31) {
                    // Month/Day or Day/Month where num2 > 12 -> DD/MM if num2 > 12 is Day
                    if (num2 > 12) {
                        // num1 is month, num2 is day (e.g. 08/22/2005 -> invalid month 22) -> num1=8, num2=22
                        birthMonth = num1
                        birthDay = num2
                    } else {
                        birthMonth = num1
                        birthDay = num2
                    }
                } else if (num1 in 13..31 && num2 in 1..12) {
                    // Unambiguous Day/Month (e.g. 22/01/2006 -> Day=22, Month=1)
                    birthDay = num1
                    birthMonth = num2
                } else if (sectionHeading != null && monthMap.containsKey(sectionHeading.lowercase())) {
                    val sMonth = monthMap[sectionHeading.lowercase()]!!
                    if (num1 == sMonth && num2 in 1..31) {
                        birthMonth = num1
                        birthDay = num2
                    } else if (num2 == sMonth && num1 in 1..31) {
                        birthMonth = num2
                        birthDay = num1
                    }
                }
            } else if (sectionHeading != null && monthMap.containsKey(sectionHeading.lowercase())) {
                // Check if datePart contains just a day number: e.g. "David — 11"
                val dayOnlyMatch = Regex("\\b(\\d{1,2})(?:st|nd|rd|th)?\\b").find(datePart)
                if (dayOnlyMatch != null) {
                    val d = dayOnlyMatch.groupValues[1].toIntOrNull() ?: 0
                    if (d in 1..31) {
                        birthMonth = monthMap[sectionHeading.lowercase()] ?: 0
                        birthDay = d
                    }
                }
            }
        }

        // If birthMonth is still missing, check section heading
        if (birthMonth == 0 && sectionHeading != null && monthMap.containsKey(sectionHeading.lowercase())) {
            birthMonth = monthMap[sectionHeading.lowercase()] ?: 0
        }

        val currentYear = LocalDate.now().year
        var isSuspiciousYear = false
        if (birthYear != null && (birthYear < 1900 || birthYear > currentYear)) {
            isSuspiciousYear = true
            issues.add("The year $birthYear appears to be outside the supported birthday range (1900–$currentYear).")
        }

        var isInvalidCalendarDate = false
        if (birthMonth in 1..12 && birthDay in 1..31) {
            try {
                LocalDate.of(birthYear ?: 2024, birthMonth, birthDay)
            } catch (e: Exception) {
                isInvalidCalendarDate = true
                val mName = Month.of(birthMonth).getDisplayName(TextStyle.FULL, Locale.getDefault())
                issues.add("$birthDay $mName is not a valid calendar date.")
            }
        }

        if (birthMonth !in 1..12 || birthDay !in 1..31) {
            if (!isAmbiguousDate) {
                issues.add("Date is invalid or incomplete ($datePart).")
            }
        }

        val state = when {
            isMissingName || isAmbiguousDate || isSuspiciousYear || isInvalidCalendarDate || birthMonth !in 1..12 || birthDay !in 1..31 -> ExtractionState.NEEDS_CLARIFICATION
            else -> ExtractionState.READY
        }

        return ExtractedBirthday(
            name = name,
            birthMonth = birthMonth,
            birthDay = birthDay,
            birthYear = birthYear,
            relationship = relationship,
            notes = notes,
            isReminderEnabled = isReminderEnabled,
            reminderDaysBefore = reminderDaysBefore,
            state = state,
            issues = issues,
            missingName = isMissingName,
            isAmbiguousDate = isAmbiguousDate,
            ambiguousOptions = ambiguousOptions,
            originalSourceText = rawLine,
            sectionHeading = sectionHeading,
            entryIndexInSection = entryIndex,
            lineNumberInInput = lineNumber,
            surroundingContext = surroundingContext
        )
    }

    private fun isDateOnly(str: String): Boolean {
        val trimmed = str.replace(Regex("^[•\\-*+>\\s]+"), "").trim()
        val pureDateRegex = Regex("^(?:\\d{1,2}[-/]\\d{1,2}(?:[-/]\\d{2,4})?|\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}|(?:January|February|March|April|May|June|July|August|September|Sept|Sep|October|Nov|November|Dec|December)\\s+\\d{1,2}(?:,?\\s+\\d{4})?|\\d{1,2}\\s+(?:January|February|March|April|May|June|July|August|September|Sept|Sep|October|Nov|November|Dec|December)(?:,?\\s+\\d{4})?)$", RegexOption.IGNORE_CASE)
        return pureDateRegex.matches(trimmed)
    }

    /**
     * Checks duplicates both internally within the import list and against existing database records.
     */
    fun checkDuplicates(
        candidates: List<ExtractedBirthday>,
        existingBirthdays: List<Birthday>
    ) {
        val seenSignatures = mutableMapOf<String, ExtractedBirthday>()

        for (item in candidates) {
            if (item.name.isBlank() || item.birthMonth !in 1..12 || item.birthDay !in 1..31) continue

            val normalizedName = item.name.trim().lowercase(Locale.getDefault())
            val sig = "$normalizedName|${item.birthMonth}|${item.birthDay}"

            // Check Internal Duplicates (same list)
            if (seenSignatures.containsKey(sig)) {
                val previous = seenSignatures[sig]!!
                item.isInternalDuplicate = true
                item.duplicateMatchText = "Duplicate of '${previous.name}' at line ${previous.lineNumberInInput}"
                if (item.state == ExtractionState.READY) {
                    item.state = ExtractionState.DUPLICATE_SUSPECTED
                }
            } else {
                seenSignatures[sig] = item
            }

            // Check Existing Duplicates (already in Database)
            val existingMatch = existingBirthdays.firstOrNull {
                it.name.trim().equals(item.name.trim(), ignoreCase = true) &&
                        it.birthMonth == item.birthMonth &&
                        it.birthDay == item.birthDay
            }

            if (existingMatch != null) {
                item.isExistingDuplicate = true
                item.duplicateMatchText = "Already exists in database: ${existingMatch.name} (${existingMatch.formattedDate()})"
                if (item.state == ExtractionState.READY) {
                    item.state = ExtractionState.DUPLICATE_SUSPECTED
                }
            }
        }
    }

    /**
     * Resolves combined clarification (person name and/or date) for an extracted record.
     */
    fun resolveUnifiedClarification(
        extracted: ExtractedBirthday,
        resolvedName: String?,
        chosenOption: ClarificationOption?,
        customMonth: Int?,
        customDay: Int?,
        customYear: Int?
    ): ExtractedBirthday {
        val updated = extracted.copy()

        if (!resolvedName.isNullOrBlank()) {
            updated.name = resolvedName.trim()
            updated.missingName = false
        }

        if (chosenOption != null) {
            if (chosenOption.resolvedMonth != null) updated.birthMonth = chosenOption.resolvedMonth
            if (chosenOption.resolvedDay != null) updated.birthDay = chosenOption.resolvedDay
            if (chosenOption.resolvedYear != null) updated.birthYear = chosenOption.resolvedYear
            updated.isAmbiguousDate = false
        } else if (customMonth != null && customDay != null) {
            updated.birthMonth = customMonth
            updated.birthDay = customDay
            if (customYear != null) updated.birthYear = customYear
            updated.isAmbiguousDate = false
        }

        // Re-evaluate state
        val isValid = updated.name.isNotBlank() &&
                updated.birthMonth in 1..12 &&
                updated.birthDay in 1..31

        if (isValid) {
            updated.state = ExtractionState.READY
            updated.issues = emptyList()
            updated.missingName = false
            updated.isAmbiguousDate = false
        }

        return updated
    }
}

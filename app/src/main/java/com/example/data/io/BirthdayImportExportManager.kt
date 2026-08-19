package com.example.data.io

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.Birthday
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader

data class ImportPreviewResult(
    val totalFound: Int,
    val validBirthdays: List<Birthday>,
    val duplicateBirthdays: List<Birthday>,
    val invalidRecordsCount: Int,
    val errorMessages: List<String> = emptyList()
)

enum class ExportFormat(val extension: String, val mimeType: String, val displayName: String) {
    JSON(".json", "application/json", "JSON Backup File (.json)"),
    CSV(".csv", "text/csv", "CSV Spreadsheet (.csv)")
}

class BirthdayImportExportManager(private val context: Context) {

    /**
     * Parses content from a selected file Uri and compares with existing birthdays.
     */
    suspend fun parseAndValidate(uri: Uri, existingBirthdays: List<Birthday>): ImportPreviewResult =
        withContext(Dispatchers.IO) {
            val content = StringBuilder()
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BufferedReader(InputStreamReader(stream)).use { reader ->
                        var line: String?
                        while (reader.readLine().also { line = it } != null) {
                            content.append(line).append("\n")
                        }
                    }
                }
            } catch (e: Exception) {
                return@withContext ImportPreviewResult(
                    totalFound = 0,
                    validBirthdays = emptyList(),
                    duplicateBirthdays = emptyList(),
                    invalidRecordsCount = 0,
                    errorMessages = listOf("Unable to read file: ${e.localizedMessage}")
                )
            }

            parseTextContent(content.toString(), existingBirthdays)
        }

    fun parseTextContent(text: String, existingBirthdays: List<Birthday>): ImportPreviewResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return ImportPreviewResult(0, emptyList(), emptyList(), 0, listOf("The selected file is empty."))
        }

        return if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            parseJson(trimmed, existingBirthdays)
        } else {
            parseCsv(trimmed, existingBirthdays)
        }
    }

    private fun parseJson(jsonStr: String, existing: List<Birthday>): ImportPreviewResult {
        val validList = mutableListOf<Birthday>()
        val dupList = mutableListOf<Birthday>()
        var invalidCount = 0
        val errors = mutableListOf<String>()

        try {
            val array = if (jsonStr.startsWith("[")) {
                JSONArray(jsonStr)
            } else {
                val obj = JSONObject(jsonStr)
                if (obj.has("birthdays")) obj.getJSONArray("birthdays")
                else JSONArray().put(obj)
            }

            for (i in 0 until array.length()) {
                try {
                    val item = array.getJSONObject(i)
                    val name = item.optString("name", "").trim()
                    val month = item.optInt("birthMonth", 0)
                    val day = item.optInt("birthDay", 0)
                    val year = if (item.has("birthYear") && !item.isNull("birthYear")) item.optInt("birthYear") else null
                    val relationship = item.optString("relationship", "")
                    val notes = item.optString("notes", "")
                    val isReminder = item.optBoolean("isReminderEnabled", true)
                    val reminderDays = item.optInt("reminderDaysBefore", 7)

                    if (name.isBlank() || month !in 1..12 || day !in 1..31) {
                        invalidCount++
                        errors.add("Row ${i + 1}: Missing name or invalid date ($month/$day)")
                        continue
                    }

                    val birthday = Birthday(
                        name = name,
                        birthMonth = month,
                        birthDay = day,
                        birthYear = if (year != null && year > 0) year else null,
                        relationship = relationship,
                        notes = notes,
                        isReminderEnabled = isReminder,
                        reminderDaysBefore = reminderDays
                    )

                    val isDup = existing.any {
                        it.name.equals(birthday.name, ignoreCase = true) &&
                                it.birthMonth == birthday.birthMonth &&
                                it.birthDay == birthday.birthDay
                    }

                    if (isDup) {
                        dupList.add(birthday)
                    } else {
                        validList.add(birthday)
                    }
                } catch (e: Exception) {
                    invalidCount++
                }
            }
        } catch (e: Exception) {
            return ImportPreviewResult(0, emptyList(), emptyList(), 1, listOf("Malformed JSON format: ${e.message}"))
        }

        return ImportPreviewResult(
            totalFound = validList.size + dupList.size + invalidCount,
            validBirthdays = validList,
            duplicateBirthdays = dupList,
            invalidRecordsCount = invalidCount,
            errorMessages = errors
        )
    }

    private fun parseCsv(csvStr: String, existing: List<Birthday>): ImportPreviewResult {
        val validList = mutableListOf<Birthday>()
        val dupList = mutableListOf<Birthday>()
        var invalidCount = 0
        val errors = mutableListOf<String>()

        val lines = csvStr.split(Regex("[\\r\\n]+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) {
            return ImportPreviewResult(0, emptyList(), emptyList(), 0, listOf("No lines found in CSV."))
        }

        val startIndex = if (lines[0].lowercase().contains("name")) 1 else 0

        for (i in startIndex until lines.size) {
            val line = lines[i]
            val cols = line.split(",").map { it.trim().trim('"', '\'') }
            if (cols.size < 3) {
                invalidCount++
                errors.add("Row ${i + 1}: Incomplete columns in CSV ($line)")
                continue
            }

            val name = cols[0]
            val month = cols.getOrNull(1)?.toIntOrNull() ?: 0
            val day = cols.getOrNull(2)?.toIntOrNull() ?: 0
            val year = cols.getOrNull(3)?.toIntOrNull()
            val relationship = cols.getOrNull(4) ?: ""
            val notes = cols.getOrNull(5) ?: ""

            if (name.isBlank() || month !in 1..12 || day !in 1..31) {
                invalidCount++
                errors.add("Row ${i + 1}: Invalid name or date ($name, $month/$day)")
                continue
            }

            val birthday = Birthday(
                name = name,
                birthMonth = month,
                birthDay = day,
                birthYear = if (year != null && year > 0) year else null,
                relationship = relationship,
                notes = notes,
                isReminderEnabled = true,
                reminderDaysBefore = 7
            )

            val isDup = existing.any {
                it.name.equals(birthday.name, ignoreCase = true) &&
                        it.birthMonth == birthday.birthMonth &&
                        it.birthDay == birthday.birthDay
            }

            if (isDup) dupList.add(birthday) else validList.add(birthday)
        }

        return ImportPreviewResult(
            totalFound = validList.size + dupList.size + invalidCount,
            validBirthdays = validList,
            duplicateBirthdays = dupList,
            invalidRecordsCount = invalidCount,
            errorMessages = errors
        )
    }

    /**
     * Serializes birthdays to a clean JSON string for export.
     */
    fun exportToJson(birthdays: List<Birthday>): String {
        val array = JSONArray()
        for (b in birthdays) {
            val obj = JSONObject().apply {
                put("name", b.name)
                put("birthMonth", b.birthMonth)
                put("birthDay", b.birthDay)
                if (b.birthYear != null) put("birthYear", b.birthYear)
                put("relationship", b.relationship)
                put("notes", b.notes)
                put("isReminderEnabled", b.isReminderEnabled)
                put("reminderDaysBefore", b.reminderDaysBefore)
                put("reminderTimeHour", b.reminderTimeHour)
                put("reminderTimeMinute", b.reminderTimeMinute)
            }
            array.put(obj)
        }
        return array.toString(2)
    }

    /**
     * Serializes birthdays to a CSV string.
     */
    fun exportToCsv(birthdays: List<Birthday>): String {
        val sb = java.lang.StringBuilder()
        sb.append("Name,Month,Day,Year,Relationship,Notes,ReminderEnabled,ReminderDaysBefore\n")
        for (b in birthdays) {
            sb.append("\"${b.name.replace("\"", "\"\"")}\",")
                .append("${b.birthMonth},")
                .append("${b.birthDay},")
                .append("${b.birthYear ?: ""},")
                .append("\"${b.relationship.replace("\"", "\"\"")}\",")
                .append("\"${b.notes.replace("\"", "\"\"")}\",")
                .append("${b.isReminderEnabled},")
                .append("${b.reminderDaysBefore}\n")
        }
        return sb.toString()
    }

    /**
     * Writes exported string content to an output Uri (such as when user selects a destination via SAF CreateDocument).
     */
    suspend fun writeContentToUri(uri: Uri, content: String): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(content.toByteArray(Charsets.UTF_8))
                outputStream.flush()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Creates an actual export file on cache disk and returns a secure FileProvider Uri.
     */
    suspend fun createExportFileUri(fileName: String, content: String): Uri? = withContext(Dispatchers.IO) {
        try {
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) {
                exportDir.mkdirs()
            }
            val file = File(exportDir, fileName)
            FileOutputStream(file).use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Shares the exported file as an actual file attachment (not raw text).
     */
    suspend fun shareExportedFile(fileName: String, content: String, mimeType: String): Boolean {
        val fileUri = createExportFileUri(fileName, content) ?: return false
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, fileUri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share $fileName").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        return true
    }
}

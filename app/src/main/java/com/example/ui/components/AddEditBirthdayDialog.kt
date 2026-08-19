package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Birthday
import com.example.ui.theme.AccentEmerald
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Formats a raw user input into DD/MM/YYYY with automatic '/' insertion.
 */
private fun formatBirthdayDateInput(newInput: String, oldInput: String): String {
    val isDeleting = newInput.length < oldInput.length
    if (isDeleting && oldInput.endsWith("/") && !newInput.endsWith("/")) {
        val cleanDigits = newInput.filter { it.isDigit() }.dropLast(1).take(8)
        return buildSlashDateString(cleanDigits)
    }

    val digits = newInput.filter { it.isDigit() }.take(8)
    return buildSlashDateString(digits)
}

private fun buildSlashDateString(digits: String): String {
    return when {
        digits.length <= 2 -> digits
        digits.length <= 4 -> "${digits.substring(0, 2)}/${digits.substring(2)}"
        else -> "${digits.substring(0, 2)}/${digits.substring(2, 4)}/${digits.substring(4)}"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditBirthdayDialog(
    initialBirthday: Birthday? = null,
    onSave: (Birthday) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialBirthday?.name ?: "") }
    var nameError by remember { mutableStateOf<String?>(null) }

    // Initial Date string in DD/MM/YYYY format
    val initialDateStr = if (initialBirthday != null) {
        val d = String.format("%02d", initialBirthday.birthDay)
        val m = String.format("%02d", initialBirthday.birthMonth)
        if (initialBirthday.birthYear != null) "$d/$m/${initialBirthday.birthYear}" else "$d/$m"
    } else {
        ""
    }

    var dateInput by remember { mutableStateOf(initialDateStr) }
    var dateError by remember { mutableStateOf<String?>(null) }
    var parsedDatePreview by remember { mutableStateOf<String?>(null) }

    var relationship by remember { mutableStateOf(initialBirthday?.relationship ?: "") }
    var notes by remember { mutableStateOf(initialBirthday?.notes ?: "") }

    var isReminderEnabled by remember { mutableStateOf(initialBirthday?.isReminderEnabled ?: true) }
    var reminderDaysBefore by remember { mutableIntStateOf(initialBirthday?.reminderDaysBefore ?: 7) }
    var reminderHour by remember { mutableIntStateOf(initialBirthday?.reminderTimeHour ?: 9) }

    var showDatePickerDialog by remember { mutableStateOf(false) }

    val commonRelationships = listOf("Friend", "Family", "Partner", "Colleague", "Mother", "Father", "Sibling")

    // Function to validate DD/MM/YYYY or DD/MM
    fun validateAndParseDate(input: String): Triple<Int, Int, Int?>? {
        val trimmed = input.trim()
        if (trimmed.isBlank()) {
            dateError = "Birthday date is required in DD/MM/YYYY format."
            parsedDatePreview = null
            return null
        }

        val parts = trimmed.split(Regex("[/\\-.]"))
        if (parts.size !in 2..3) {
            dateError = "Please enter date as DD/MM/YYYY (e.g. 05/03/2005)."
            parsedDatePreview = null
            return null
        }

        val day = parts[0].toIntOrNull()
        val month = parts[1].toIntOrNull()
        val year = if (parts.size == 3) parts[2].toIntOrNull() else null

        if (day == null || day !in 1..31) {
            dateError = "${parts[0]} is not a valid day. Please enter a day from 1–31."
            parsedDatePreview = null
            return null
        }

        if (month == null || month !in 1..12) {
            dateError = "${parts[1]} is not a valid month. Please enter a month from 1–12."
            parsedDatePreview = null
            return null
        }

        val currentYear = LocalDate.now().year
        if (year != null && (year < 1900 || year > currentYear)) {
            dateError = "$year is outside the supported birthday range (1900–$currentYear). Please check the year."
            parsedDatePreview = null
            return null
        }

        // Validate calendar validity (e.g. leap year, 31 Feb)
        val checkYear = year ?: 2024 // 2024 is a leap year for checking Feb 29
        try {
            val localDate = LocalDate.of(checkYear, month, day)
            val monthName = Month.of(month).getDisplayName(TextStyle.FULL, Locale.getDefault())
            val preview = if (year != null) "$day $monthName $year" else "$day $monthName"
            dateError = null
            parsedDatePreview = "Interpreted: $preview"
            return Triple(day, month, year)
        } catch (e: Exception) {
            val monthName = Month.of(month).getDisplayName(TextStyle.FULL, Locale.getDefault())
            dateError = "$day $monthName is not a valid calendar date."
            parsedDatePreview = null
            return null
        }
    }

    // Material 3 Date Picker Dialog
    if (showDatePickerDialog) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        if (selectedMillis != null) {
                            val localDate = Instant.ofEpochMilli(selectedMillis)
                                .atZone(ZoneId.of("UTC"))
                                .toLocalDate()
                            val d = String.format("%02d", localDate.dayOfMonth)
                            val m = String.format("%02d", localDate.monthValue)
                            val y = localDate.year
                            dateInput = "$d/$m/$y"
                            validateAndParseDate(dateInput)
                        }
                        showDatePickerDialog = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Cake,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = if (initialBirthday == null) "Add Birthday" else "Edit Birthday",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Name
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (it.isNotBlank()) nameError = null
                    },
                    label = { Text("Person's Name *") },
                    placeholder = { Text("e.g. Alice, Bob, Charlie") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    isError = nameError != null,
                    supportingText = {
                        if (nameError != null) {
                            Text(nameError!!, color = MaterialTheme.colorScheme.error)
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("birthday_name_input")
                )

                // Date Input in default DD/MM/YYYY format
                Column {
                    OutlinedTextField(
                        value = dateInput,
                        onValueChange = { raw ->
                            val formatted = formatBirthdayDateInput(raw, dateInput)
                            dateInput = formatted
                            if (formatted.isNotBlank()) {
                                validateAndParseDate(formatted)
                            } else {
                                dateError = null
                                parsedDatePreview = null
                            }
                        },
                        label = { Text("Birthday (DD/MM/YYYY) *") },
                        placeholder = { Text("DD/MM/YYYY e.g. 05/03/2005") },
                        leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showDatePickerDialog = true }) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = "Open Calendar Date Picker",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        isError = dateError != null,
                        supportingText = {
                            if (dateError != null) {
                                Text(dateError!!, color = MaterialTheme.colorScheme.error)
                            } else if (parsedDatePreview != null) {
                                Text(parsedDatePreview!!, color = AccentEmerald, fontWeight = FontWeight.SemiBold)
                            } else {
                                Text("Format: DD/MM/YYYY (e.g. 05/03/2005 for 5 March 2005)")
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("birthday_date_input")
                    )
                }

                // Relationship Chips
                Column {
                    Text(
                        text = "Relationship",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        commonRelationships.forEach { rel ->
                            FilterChip(
                                selected = relationship.equals(rel, ignoreCase = true),
                                onClick = {
                                    relationship = if (relationship.equals(rel, ignoreCase = true)) "" else rel
                                },
                                label = { Text(rel, fontSize = 12.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                    if (!commonRelationships.any { it.equals(relationship, ignoreCase = true) } && relationship.isNotBlank()) {
                        OutlinedTextField(
                            value = relationship,
                            onValueChange = { relationship = it },
                            label = { Text("Custom Relationship") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                        )
                    }
                }

                // Reminder Settings
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Reminder Notification",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        Switch(
                            checked = isReminderEnabled,
                            onCheckedChange = { isReminderEnabled = it },
                            modifier = Modifier.testTag("dialog_reminder_switch")
                        )
                    }

                    if (isReminderEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Remind me before:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                0 to "Day of",
                                1 to "1d before",
                                3 to "3d before",
                                7 to "7d before",
                                14 to "14d before"
                            ).forEach { (days, label) ->
                                FilterChip(
                                    selected = reminderDaysBefore == days,
                                    onClick = { reminderDaysBefore = days },
                                    label = { Text(label, fontSize = 11.sp) },
                                    shape = RoundedCornerShape(8.dp)
                                )
                            }
                        }
                    }
                }

                // Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes & Gift Ideas (Optional)") },
                    placeholder = { Text("e.g. Loves mystery novels and coffee") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isBlank()) {
                        nameError = "Person's name is required."
                        return@Button
                    }

                    val dateResult = validateAndParseDate(dateInput) ?: return@Button
                    val (day, month, year) = dateResult

                    val resultBirthday = Birthday(
                        id = initialBirthday?.id ?: 0L,
                        name = trimmedName,
                        birthMonth = month,
                        birthDay = day,
                        birthYear = year,
                        relationship = relationship.trim(),
                        notes = notes.trim(),
                        isReminderEnabled = isReminderEnabled,
                        reminderDaysBefore = reminderDaysBefore,
                        reminderTimeHour = reminderHour,
                        reminderTimeMinute = 0
                    )
                    onSave(resultBirthday)
                },
                modifier = Modifier.testTag("dialog_save_birthday_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.ClarificationOption
import com.example.data.ai.ExtractedBirthday
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentRed
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/**
 * Formats a raw user input into DD/MM/YYYY with automatic '/' insertion.
 */
private fun formatClarificationDateInput(newInput: String, oldInput: String): String {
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

@Composable
fun ClarificationDialog(
    extractedItem: ExtractedBirthday,
    onResolve: (
        resolvedName: String,
        chosenOption: ClarificationOption?,
        customMonth: Int?,
        customDay: Int?,
        customYear: Int?
    ) -> Unit,
    onSkip: () -> Unit,
    onDismiss: () -> Unit
) {
    // Preserve known name
    var enteredName by remember(extractedItem) { mutableStateOf(extractedItem.name) }
    var selectedOptionId by remember(extractedItem) {
        mutableStateOf(extractedItem.ambiguousOptions.firstOrNull()?.id ?: "")
    }

    var isCustomDateSelected by remember(extractedItem) {
        mutableStateOf(extractedItem.ambiguousOptions.isEmpty())
    }

    // Default prefilled custom date in DD/MM/YYYY if available
    val initialDateString = remember(extractedItem) {
        if (extractedItem.birthDay in 1..31 && extractedItem.birthMonth in 1..12) {
            val yr = extractedItem.birthYear ?: LocalDate.now().year
            String.format(Locale.US, "%02d/%02d/%04d", extractedItem.birthDay, extractedItem.birthMonth, yr)
        } else ""
    }

    var customDateInput by remember(extractedItem) { mutableStateOf(initialDateString) }
    var showContextSection by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val scrollState = rememberScrollState()

    val dialogTitle = when {
        extractedItem.name.isNotBlank() && extractedItem.isAmbiguousDate ->
            "Please clarify ${extractedItem.name}'s birthday"
        extractedItem.name.isNotBlank() ->
            "Please check ${extractedItem.name}'s birthday"
        else ->
            "Please clarify this birthday"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = dialogTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = extractedItem.locationDescription(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Original entry & context
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ENTRY TO CLARIFY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (extractedItem.surroundingContext.isNotBlank()) {
                                Text(
                                    text = if (showContextSection) "Hide Context" else "View Context",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { showContextSection = !showContextSection }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = extractedItem.originalSourceText.ifBlank { "Unidentified entry" },
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(8.dp)
                            )
                        }

                        if (showContextSection && extractedItem.surroundingContext.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Surrounding Context:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = extractedItem.surroundingContext,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                }

                // 2. Identified issues
                if (extractedItem.issues.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        extractedItem.issues.forEach { issue ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("•", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                Text(
                                    text = issue,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // 3. Person Name (Preserved if known)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (extractedItem.name.isNotBlank()) "Person Name (Preserved)" else "Person's Name *",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = enteredName,
                        onValueChange = {
                            enteredName = it
                            errorMessage = null
                        },
                        placeholder = { Text("e.g. Alice, Bob, Charlie") },
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clarification_name_input")
                    )
                }

                // 4. Date Selection / Correction
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Which date did you mean?",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )

                    // Radio options for ambiguous dates
                    extractedItem.ambiguousOptions.forEach { option ->
                        val isSelected = !isCustomDateSelected && selectedOptionId == option.id
                        Card(
                            onClick = {
                                isCustomDateSelected = false
                                selectedOptionId = option.id
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected)
                                    MaterialTheme.colorScheme.primaryContainer
                                else
                                    MaterialTheme.colorScheme.surfaceVariant
                            ),
                            border = if (isSelected)
                                androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        isCustomDateSelected = false
                                        selectedOptionId = option.id
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = option.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (option.description.isNotBlank()) {
                                        Text(
                                            text = option.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Option: Enter / Correct Date (DD/MM/YYYY)
                    Card(
                        onClick = { isCustomDateSelected = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCustomDateSelected)
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surfaceVariant
                        ),
                        border = if (isCustomDateSelected)
                            androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RadioButton(
                                    selected = isCustomDateSelected,
                                    onClick = { isCustomDateSelected = true }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (extractedItem.ambiguousOptions.isNotEmpty()) "Enter another date" else "Enter corrected date",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }

                            if (isCustomDateSelected) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = customDateInput,
                                    onValueChange = { raw ->
                                        val formatted = formatClarificationDateInput(raw, customDateInput)
                                        customDateInput = formatted
                                        errorMessage = null
                                    },
                                    label = { Text("Date (DD/MM/YYYY) *") },
                                    placeholder = { Text("DD/MM/YYYY e.g. 05/03/2005") },
                                    leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                                    supportingText = { Text("Display: DD/MM/YYYY (Slashes added automatically)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = enteredName.trim()
                    if (trimmedName.isBlank()) {
                        errorMessage = "Please enter the person's name before continuing."
                        return@Button
                    }

                    if (isCustomDateSelected) {
                        val parts = customDateInput.trim().split(Regex("[/.-]"))
                        if (parts.size != 3 || parts[2].length != 4) {
                            errorMessage = "Please enter full date in DD/MM/YYYY format (e.g. 05/03/2005)."
                            return@Button
                        }

                        val d = parts[0].toIntOrNull()
                        val m = parts[1].toIntOrNull()
                        val y = parts[2].toIntOrNull()

                        if (d == null || m == null || y == null) {
                            errorMessage = "Please enter valid numbers for DD/MM/YYYY."
                            return@Button
                        }

                        if (m !in 1..12) {
                            errorMessage = "$m is not a valid month (must be 1–12)."
                            return@Button
                        }

                        if (d !in 1..31) {
                            errorMessage = "$d is not a valid day (must be 1–31)."
                            return@Button
                        }

                        val curYear = LocalDate.now().year
                        if (y < 1900 || y > curYear) {
                            errorMessage = "The year $y is outside the supported birthday range (1900–$curYear)."
                            return@Button
                        }

                        try {
                            LocalDate.of(y, m, d)
                        } catch (e: Exception) {
                            errorMessage = "$d ${Month.of(m).getDisplayName(TextStyle.FULL, Locale.ENGLISH)} $y is not a valid calendar date."
                            return@Button
                        }

                        onResolve(trimmedName, null, m, d, y)
                    } else {
                        val chosenOpt = extractedItem.ambiguousOptions.firstOrNull { it.id == selectedOptionId }
                        if (chosenOpt != null) {
                            onResolve(trimmedName, chosenOpt, null, null, null)
                        } else if (extractedItem.birthMonth in 1..12 && extractedItem.birthDay in 1..31) {
                            onResolve(
                                trimmedName,
                                null,
                                extractedItem.birthMonth,
                                extractedItem.birthDay,
                                extractedItem.birthYear
                            )
                        } else {
                            errorMessage = "Please select or enter a valid date."
                        }
                    }
                },
                modifier = Modifier.testTag("clarification_save_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Confirm", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onSkip) {
                    Text("Skip Entry")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

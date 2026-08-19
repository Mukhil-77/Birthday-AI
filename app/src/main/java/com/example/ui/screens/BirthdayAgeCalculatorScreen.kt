package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Birthday
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentRed
import com.example.ui.viewmodel.BirthdayViewModel
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Month
import java.time.Period
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

data class AgeCalculationResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalYears: Long,
    val totalMonths: Long,
    val totalWeeks: Long,
    val totalDays: Long,
    val totalHours: Long,
    val nextBirthdayDate: LocalDate,
    val daysUntilNextBirthday: Long,
    val nextBirthdayAge: Int,
    val isBirthdayToday: Boolean,
    val dayOfWeekBorn: String,
    val birthStone: String,
    val halfBirthdayDate: LocalDate
)

/**
 * Formats a raw user input into DD/MM/YYYY with automatic '/' insertion.
 */
fun formatDobInputWithSlashes(newInput: String, oldInput: String): String {
    // If backspacing a slash, drop the previous digit as well for natural deletion
    val isDeleting = newInput.length < oldInput.length
    if (isDeleting && oldInput.endsWith("/") && !newInput.endsWith("/")) {
        val cleanDigits = newInput.filter { it.isDigit() }.dropLast(1).take(8)
        return buildSlashDate(cleanDigits)
    }

    val digits = newInput.filter { it.isDigit() }.take(8)
    return buildSlashDate(digits)
}

private fun buildSlashDate(digits: String): String {
    return when {
        digits.length <= 2 -> digits
        digits.length <= 4 -> "${digits.substring(0, 2)}/${digits.substring(2)}"
        else -> "${digits.substring(0, 2)}/${digits.substring(2, 4)}/${digits.substring(4)}"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BirthdayAgeCalculatorScreen(
    birthdayViewModel: BirthdayViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allActiveBirthdays by birthdayViewModel.allActiveBirthdays.collectAsStateWithLifecycle()

    // Live System Date & Time
    var currentDateTime by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentDateTime = LocalDateTime.now()
            delay(1000)
        }
    }

    val today = currentDateTime.toLocalDate()

    var dobInput by remember { mutableStateOf("05/03/2005") }
    var selectedPersonName by remember { mutableStateOf<String?>(null) }
    var inputError by remember { mutableStateOf<String?>(null) }
    var calculatedResult by remember { mutableStateOf<AgeCalculationResult?>(null) }
    var showDatePickerDialog by remember { mutableStateOf(false) }

    fun calculateAge(input: String) {
        val trimmed = input.trim()
        if (trimmed.isBlank()) {
            inputError = null
            calculatedResult = null
            return
        }

        val parts = trimmed.split(Regex("[/.-]"))
        if (parts.size != 3 || parts[2].length != 4) {
            inputError = "Please enter full date in DD/MM/YYYY format (e.g. 05/03/2005)"
            calculatedResult = null
            return
        }

        val day = parts[0].toIntOrNull()
        val month = parts[1].toIntOrNull()
        val year = parts[2].toIntOrNull()

        if (day == null || month == null || year == null) {
            inputError = "Date must contain valid numbers in DD/MM/YYYY format."
            calculatedResult = null
            return
        }

        if (month !in 1..12) {
            inputError = "$month is not a valid month. Please enter a month between 01 and 12."
            calculatedResult = null
            return
        }

        if (day !in 1..31) {
            inputError = "$day is not a valid day. Please enter a day between 01 and 31."
            calculatedResult = null
            return
        }

        if (year < 1900) {
            inputError = "The year $year is outside the supported birthday range (1900–${today.year})."
            calculatedResult = null
            return
        }

        val birthDate = try {
            LocalDate.of(year, month, day)
        } catch (e: Exception) {
            inputError = "$day ${Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH)} $year is not a valid calendar date."
            calculatedResult = null
            return
        }

        if (birthDate.isAfter(today)) {
            inputError = "Birth date cannot be in the future. Today is ${today.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))}."
            calculatedResult = null
            return
        }

        inputError = null

        // Exact age calculation
        val period = Period.between(birthDate, today)
        val isTodayBirthday = birthDate.monthValue == today.monthValue && birthDate.dayOfMonth == today.dayOfMonth

        // Next Birthday calculation
        var nextBday = birthDate.withYear(today.year)
        if (nextBday.isBefore(today)) {
            nextBday = nextBday.plusYears(1)
        }

        val daysUntilNext = ChronoUnit.DAYS.between(today, nextBday)
        val turningAge = if (isTodayBirthday) period.years else period.years + 1

        val totalDays = ChronoUnit.DAYS.between(birthDate, today)
        val totalMonths = ChronoUnit.MONTHS.between(birthDate, today)
        val totalWeeks = totalDays / 7
        val totalHours = ChronoUnit.HOURS.between(birthDate.atStartOfDay(), currentDateTime)

        val dayOfWeekBorn = birthDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        val birthStone = getBirthStone(month)
        val halfBday = birthDate.plusMonths(6).withYear(today.year)

        calculatedResult = AgeCalculationResult(
            years = period.years,
            months = period.months,
            days = period.days,
            totalYears = period.years.toLong(),
            totalMonths = totalMonths,
            totalWeeks = totalWeeks,
            totalDays = totalDays,
            totalHours = totalHours,
            nextBirthdayDate = nextBday,
            daysUntilNextBirthday = daysUntilNext,
            nextBirthdayAge = turningAge,
            isBirthdayToday = isTodayBirthday,
            dayOfWeekBorn = dayOfWeekBorn,
            birthStone = birthStone,
            halfBirthdayDate = halfBday
        )
    }

    // Initial calculation on load
    LaunchedEffect(Unit) {
        calculateAge(dobInput)
    }

    // Material 3 Date Picker Dialog
    if (showDatePickerDialog) {
        val initialEpoch = try {
            val parts = dobInput.split(Regex("[/.-]"))
            if (parts.size == 3) {
                val d = parts[0].toInt()
                val m = parts[1].toInt()
                val y = parts[2].toInt()
                LocalDate.of(y, m, d).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
            } else null
        } catch (e: Exception) {
            null
        }

        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialEpoch ?: System.currentTimeMillis()
        )

        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMillis = datePickerState.selectedDateMillis
                        if (selectedMillis != null) {
                            val selectedLocalDate = Instant.ofEpochMilli(selectedMillis)
                                .atZone(ZoneId.of("UTC"))
                                .toLocalDate()
                            val formatted = String.format(
                                Locale.US,
                                "%02d/%02d/%04d",
                                selectedLocalDate.dayOfMonth,
                                selectedLocalDate.monthValue,
                                selectedLocalDate.year
                            )
                            dobInput = formatted
                            selectedPersonName = null
                            calculateAge(formatted)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Birthday Age Calculator",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Live System Date & Time Card (Always Automatic)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Event,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "CURRENT SYSTEM DATE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = currentDateTime.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccessTime,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "LIVE TIME",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = currentDateTime.format(DateTimeFormatter.ofPattern("hh:mm:ss a")),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Date of Birth Input Card with Automatic '/' insertion
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Date of Birth (DD/MM/YYYY)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = dobInput,
                            onValueChange = { raw ->
                                val formatted = formatDobInputWithSlashes(raw, dobInput)
                                dobInput = formatted
                                selectedPersonName = null
                                calculateAge(formatted)
                            },
                            label = { Text("Date of Birth (DD/MM/YYYY) *") },
                            placeholder = { Text("DD/MM/YYYY e.g. 05/03/2005") },
                            leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showDatePickerDialog = true }) {
                                    Icon(
                                        Icons.Default.DateRange,
                                        contentDescription = "Pick Date",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            isError = inputError != null,
                            supportingText = {
                                if (inputError != null) {
                                    Text(inputError!!, color = AccentRed)
                                } else {
                                    Text("Display: DD/MM/YYYY (Slashes added automatically)")
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("age_calc_date_input")
                        )

                        // Quick calculate from saved birthdays
                        if (allActiveBirthdays.isNotEmpty()) {
                            Text(
                                text = "Or calculate for a saved contact:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                allActiveBirthdays.take(8).forEach { b ->
                                    val isSelected = selectedPersonName == b.name
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedPersonName = b.name
                                            val yr = b.birthYear ?: 2000
                                            val formatted = String.format(Locale.US, "%02d/%02d/%04d", b.birthDay, b.birthMonth, yr)
                                            dobInput = formatted
                                            calculateAge(formatted)
                                        },
                                        label = { Text(b.name, fontSize = 12.sp) },
                                        leadingIcon = if (isSelected) {
                                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                        } else null,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Calculation Output Section
            val result = calculatedResult
            if (result != null) {
                // Birthday Today Celebration Banner
                if (result.isBirthdayToday) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = AccentGold.copy(alpha = 0.2f)
                            ),
                            border = androidx.compose.foundation.BorderStroke(2.dp, AccentGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = AccentGold,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Cake,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = "🎂 Happy Birthday!",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Text(
                                    text = if (selectedPersonName != null)
                                        "${selectedPersonName} is ${result.years} years old today!"
                                    else
                                        "You are ${result.years} years old today.",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentGold
                                )
                            }
                        }
                    }
                }

                // Primary Current Age Hero Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Current Age",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                if (selectedPersonName != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = selectedPersonName!!,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            // Large formatted age: e.g. "21 Years, 5 Months, 14 Days"
                            Text(
                                text = "${result.years} Years, ${result.months} Months, ${result.days} Days",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            // 3 Unit Pill Stats
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AgePill(
                                    value = "${result.years}",
                                    unit = "Years",
                                    modifier = Modifier.weight(1f)
                                )
                                AgePill(
                                    value = "${result.months}",
                                    unit = "Months",
                                    modifier = Modifier.weight(1f)
                                )
                                AgePill(
                                    value = "${result.days}",
                                    unit = "Days",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Next Birthday Information Card
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Cake,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Next Birthday",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = result.nextBirthdayDate.format(DateTimeFormatter.ofPattern("d MMMM yyyy")),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = result.nextBirthdayDate.format(DateTimeFormatter.ofPattern("EEEE")),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (result.isBirthdayToday) AccentGold else MaterialTheme.colorScheme.primary
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = if (result.isBirthdayToday) "Today 🎉" else "in ${result.daysUntilNextBirthday} days",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Will turn ${result.nextBirthdayAge}",
                                            fontSize = 11.sp,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Total Summary Breakdown Grid
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val numFormat = NumberFormat.getNumberInstance(Locale.US)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Total Lifetime Statistics",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatBox(
                                    label = "Total Months",
                                    value = numFormat.format(result.totalMonths),
                                    modifier = Modifier.weight(1f)
                                )
                                StatBox(
                                    label = "Total Weeks",
                                    value = numFormat.format(result.totalWeeks),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatBox(
                                    label = "Total Days",
                                    value = numFormat.format(result.totalDays),
                                    modifier = Modifier.weight(1f)
                                )
                                StatBox(
                                    label = "Total Hours",
                                    value = numFormat.format(result.totalHours),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Birthday Profile & Half-Birthday Card (No Zodiac)
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Stars,
                                    contentDescription = null,
                                    tint = AccentGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Birth Profile & Milestones",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Born on Day of Week:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(result.dayOfWeekBorn, fontWeight = FontWeight.Bold)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Birthstone:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(result.birthStone, fontWeight = FontWeight.Bold)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Half-Birthday (6 mo):", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(result.halfBirthdayDate.format(DateTimeFormatter.ofPattern("d MMMM")), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgePill(
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = unit,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun StatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun getBirthStone(month: Int): String {
    return when (month) {
        1 -> "Garnet"
        2 -> "Amethyst"
        3 -> "Aquamarine"
        4 -> "Diamond"
        5 -> "Emerald"
        6 -> "Pearl / Alexandrite"
        7 -> "Ruby"
        8 -> "Peridot"
        9 -> "Sapphire"
        10 -> "Opal / Tourmaline"
        11 -> "Topaz / Citrine"
        12 -> "Turquoise / Tanzanite"
        else -> "Unknown"
    }
}

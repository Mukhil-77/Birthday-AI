package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.io.BirthdayImportExportManager
import com.example.data.model.Birthday
import com.example.ui.components.AddEditBirthdayDialog
import com.example.ui.components.AiAddModalBottomSheet
import com.example.ui.components.ClarificationDialog
import com.example.ui.components.DuplicateCheckDialog
import com.example.ui.components.ImportReviewModal
import com.example.ui.navigation.Screen
import com.example.ui.screens.BirthdayAgeCalculatorScreen
import com.example.ui.screens.BirthdaysListScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RecycleBinScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TutorialScreen
import com.example.ui.screens.VisualizationScreen
import com.example.ui.theme.BirthdayAITheme
import com.example.ui.viewmodel.BirthdayViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.UiEvent
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val birthdayViewModel: BirthdayViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by settingsViewModel.settings.collectAsStateWithLifecycle()

            BirthdayAITheme(
                themeMode = settings.themeMode,
                accentChoice = settings.accentColor
            ) {
                MainAppContent(
                    birthdayViewModel = birthdayViewModel,
                    settingsViewModel = settingsViewModel
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppContent(
    birthdayViewModel: BirthdayViewModel,
    settingsViewModel: SettingsViewModel
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val importExportManager = remember { BirthdayImportExportManager(context) }

    // Dialog & Sheet States
    var showAddChoiceSheet by remember { mutableStateOf(false) }
    var showManualAddDialog by remember { mutableStateOf(false) }
    var showAiAddSheet by remember { mutableStateOf(false) }

    val editingBirthday by birthdayViewModel.editingBirthday.collectAsStateWithLifecycle()
    val duplicateAlert by birthdayViewModel.duplicateAlert.collectAsStateWithLifecycle()
    val activeClarification by birthdayViewModel.activeClarificationItem.collectAsStateWithLifecycle()
    val activeParseResult by birthdayViewModel.activeParseResult.collectAsStateWithLifecycle()
    val isAiProcessing by birthdayViewModel.isAiProcessing.collectAsStateWithLifecycle()
    val allActiveBirthdays by birthdayViewModel.allActiveBirthdays.collectAsStateWithLifecycle()

    // File picker launcher for Quick Import
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val preview = importExportManager.parseAndValidate(uri, allActiveBirthdays)
                if (preview.validBirthdays.isNotEmpty()) {
                    birthdayViewModel.importBirthdays(preview.validBirthdays)
                } else if (preview.errorMessages.isNotEmpty()) {
                    snackbarHostState.showSnackbar("Import failed: ${preview.errorMessages.first()}")
                } else {
                    snackbarHostState.showSnackbar("No valid new birthdays found in file.")
                }
            }
        }
    }

    // Handle ViewModel snackbar events
    LaunchedEffect(Unit) {
        birthdayViewModel.uiEvents.collect { event ->
            when (event) {
                is UiEvent.ShowSnackbar -> {
                    coroutineScope.launch {
                        if (event.actionLabel != null && event.action != null) {
                            val result = snackbarHostState.showSnackbar(
                                message = event.message,
                                actionLabel = event.actionLabel,
                                duration = SnackbarDuration.Short
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                event.action.invoke()
                            }
                        } else {
                            snackbarHostState.showSnackbar(
                                message = event.message,
                                duration = SnackbarDuration.Short
                            )
                        }
                    }
                }
                is UiEvent.ShowToast -> {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(event.message)
                    }
                }
            }
        }
    }

    val bottomNavRoutes = listOf(
        Screen.Home.route,
        Screen.Birthdays.route,
        Screen.Visualization.route,
        Screen.Settings.route
    )

    val showBottomBar = currentRoute in bottomNavRoutes

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                // Requirement 7, 8, 9: Fixed Bottom Navigation Bar with Centered + Add Birthday Button
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .testTag("bottom_nav_bar")
                ) {
                    // 1. Home
                    val isHome = currentRoute == Screen.Home.route
                    NavigationBarItem(
                        selected = isHome,
                        onClick = { navigateToTab(Screen.Home.route) },
                        icon = {
                            Icon(
                                if (isHome) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = "Home"
                            )
                        },
                        label = { Text("Home") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_item_home")
                    )

                    // 2. Birthdays
                    val isBirthdays = currentRoute == Screen.Birthdays.route
                    NavigationBarItem(
                        selected = isBirthdays,
                        onClick = { navigateToTab(Screen.Birthdays.route) },
                        icon = {
                            Icon(
                                if (isBirthdays) Icons.Filled.Cake else Icons.Outlined.Cake,
                                contentDescription = "Birthdays"
                            )
                        },
                        label = { Text("Birthdays") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_item_birthdays")
                    )

                    // 3. Center Prominent + Add Birthday Action Button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showAddChoiceSheet = true }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                .testTag("nav_item_add_birthday")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add Birthday",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Add",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // 4. Insights
                    val isInsights = currentRoute == Screen.Visualization.route
                    NavigationBarItem(
                        selected = isInsights,
                        onClick = { navigateToTab(Screen.Visualization.route) },
                        icon = {
                            Icon(
                                if (isInsights) Icons.Filled.Insights else Icons.Outlined.Insights,
                                contentDescription = "Insights"
                            )
                        },
                        label = { Text("Insights") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_item_insights")
                    )

                    // 5. Settings
                    val isSettings = currentRoute == Screen.Settings.route
                    NavigationBarItem(
                        selected = isSettings,
                        onClick = { navigateToTab(Screen.Settings.route) },
                        icon = {
                            Icon(
                                if (isSettings) Icons.Filled.Settings else Icons.Outlined.Settings,
                                contentDescription = "Settings"
                            )
                        },
                        label = { Text("Settings") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_item_settings")
                    )
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    viewModel = birthdayViewModel,
                    onNavigateToVisualization = { navigateToTab(Screen.Visualization.route) },
                    onNavigateToSettings = { navigateToTab(Screen.Settings.route) },
                    onOpenManualAdd = { showManualAddDialog = true },
                    onOpenAiAdd = { showAiAddSheet = true },
                    onOpenImport = {
                        filePickerLauncher.launch(arrayOf("application/json", "text/csv", "text/plain", "*/*"))
                    }
                )
            }

            composable(Screen.Birthdays.route) {
                BirthdaysListScreen(
                    viewModel = birthdayViewModel,
                    onOpenManualAdd = { showManualAddDialog = true },
                    onOpenAiAdd = { showAiAddSheet = true },
                    onOpenImport = {
                        filePickerLauncher.launch(arrayOf("application/json", "text/csv", "text/plain", "*/*"))
                    }
                )
            }

            composable(Screen.Visualization.route) {
                VisualizationScreen(
                    viewModel = birthdayViewModel,
                    onOpenManualAdd = { showManualAddDialog = true },
                    onOpenAiAdd = { showAiAddSheet = true },
                    onOpenImport = {
                        filePickerLauncher.launch(arrayOf("application/json", "text/csv", "text/plain", "*/*"))
                    }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    settingsViewModel = settingsViewModel,
                    birthdayViewModel = birthdayViewModel,
                    onNavigateBack = {
                        if (!navController.popBackStack()) {
                            navigateToTab(Screen.Home.route)
                        }
                    },
                    onNavigateToRecycleBin = { navController.navigate(Screen.RecycleBin.route) },
                    onNavigateToTutorial = { navController.navigate(Screen.Tutorial.route) },
                    onNavigateToAgeCalculator = { navController.navigate(Screen.AgeCalculator.route) }
                )
            }

            composable(Screen.RecycleBin.route) {
                RecycleBinScreen(
                    viewModel = birthdayViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.AgeCalculator.route) {
                BirthdayAgeCalculatorScreen(
                    birthdayViewModel = birthdayViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Tutorial.route) {
                TutorialScreen(
                    onFinishTutorial = {
                        settingsViewModel.setTutorialCompleted(true)
                        navController.popBackStack()
                    }
                )
            }
        }
    }

    // Add Birthday Choice Sheet (when Center + is tapped)
    if (showAddChoiceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddChoiceSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Add Birthday",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Choose how you'd like to add birthday information:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Option 1: Manual Add
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAddChoiceSheet = false
                            showManualAddDialog = true
                        }
                        .testTag("choice_manual_add")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Cake,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Manual Entry (DD/MM/YYYY)",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Enter name, birthday date & set reminders",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Option 2: AI Natural Language / Messy List
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAddChoiceSheet = false
                            showAiAddSheet = true
                        }
                        .testTag("choice_ai_add")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI Natural Language & List",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Paste a messy list or describe in plain words",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Option 3: Import from File
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showAddChoiceSheet = false
                            filePickerLauncher.launch(arrayOf("application/json", "text/csv", "text/plain", "*/*"))
                        }
                        .testTag("choice_file_import")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.FileUpload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Import from File",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Load backup JSON, CSV, or TXT file",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // Manual Add / Edit Dialog
    if (showManualAddDialog || editingBirthday != null) {
        AddEditBirthdayDialog(
            initialBirthday = editingBirthday,
            onSave = { birthday ->
                birthdayViewModel.saveBirthday(birthday)
                showManualAddDialog = false
            },
            onDismiss = {
                showManualAddDialog = false
                birthdayViewModel.setEditingBirthday(null)
            }
        )
    }

    // AI Natural Language Add BottomSheet
    if (showAiAddSheet) {
        AiAddModalBottomSheet(
            isProcessing = isAiProcessing,
            onProcessPrompt = { prompt ->
                showAiAddSheet = false
                birthdayViewModel.processNaturalLanguageInput(prompt)
            },
            onDismiss = {
                showAiAddSheet = false
            }
        )
    }

    // Batch Import Review Modal
    if (activeParseResult != null) {
        ImportReviewModal(
            parseResult = activeParseResult!!,
            onFixItem = { item ->
                birthdayViewModel.openClarificationForItem(item)
            },
            onRemoveItem = { item ->
                birthdayViewModel.removeExtractedCandidate(item)
            },
            onSaveReadyOnly = {
                birthdayViewModel.saveReadyEntries()
            },
            onSaveAll = {
                birthdayViewModel.saveReadyEntries()
            },
            onDismiss = {
                birthdayViewModel.clearParseResult()
            }
        )
    }

    // Unified Clarification Dialog for ambiguous dates or details
    if (activeClarification != null) {
        ClarificationDialog(
            extractedItem = activeClarification!!,
            onResolve = { name, option, month, day, year ->
                birthdayViewModel.resolveClarification(name, option, month, day, year)
            },
            onSkip = {
                birthdayViewModel.dismissClarification()
            },
            onDismiss = {
                birthdayViewModel.dismissClarification()
            }
        )
    }

    // Duplicate Check Warning Dialog
    if (duplicateAlert != null) {
        val alert = duplicateAlert!!
        DuplicateCheckDialog(
            candidate = alert.candidate,
            existingMatch = alert.existingMatch,
            onViewExisting = {
                birthdayViewModel.clearDuplicateAlert()
                birthdayViewModel.setEditingBirthday(alert.existingMatch)
            },
            onUpdateExisting = { updated ->
                birthdayViewModel.saveBirthday(updated, forceDuplicate = true)
            },
            onAddAnyway = { candidate ->
                birthdayViewModel.saveBirthday(candidate, forceDuplicate = true)
            },
            onCancel = {
                birthdayViewModel.clearDuplicateAlert()
            }
        )
    }
}

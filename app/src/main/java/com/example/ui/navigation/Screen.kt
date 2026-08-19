package com.example.ui.navigation

sealed class Screen(val route: String, val title: String) {
    object Home : Screen("home", "Home")
    object Birthdays : Screen("birthdays", "Birthdays")
    object Visualization : Screen("visualization", "Insights")
    object Settings : Screen("settings", "Settings")
    object RecycleBin : Screen("recycle_bin", "Recycle Bin")
    object Tutorial : Screen("tutorial", "Tutorial")
    object AgeCalculator : Screen("age_calculator", "Birthday Age Calculator")
}

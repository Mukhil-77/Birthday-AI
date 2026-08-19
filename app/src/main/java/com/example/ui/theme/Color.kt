package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.repository.AccentColorChoice

// Base surfaces and neutrals
val DarkCanvas = Color(0xFF0F0E17)
val DarkSurface = Color(0xFF181622)
val DarkSurfaceVariant = Color(0xFF232032)
val DarkSurfaceElevated = Color(0xFF2D2940)
val DarkBorder = Color(0xFF38334E)
val DarkOnBackground = Color(0xFFF3F1FD)
val DarkOnSurfaceVariant = Color(0xFFA5A0BC)

val LightCanvas = Color(0xFFF8F9FE)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEFF1F9)
val LightSurfaceElevated = Color(0xFFE4E7F5)
val LightBorder = Color(0xFFD6DBEC)
val LightOnBackground = Color(0xFF131523)
val LightOnSurfaceVariant = Color(0xFF5E657D)

// Status colors
val AccentGold = Color(0xFFF59E0B)
val AccentAmber = Color(0xFFF59E0B)
val AccentRed = Color(0xFFEF4444)
val AccentGreen = Color(0xFF10B981)
val AccentEmerald = Color(0xFF10B981)
val AccentBlue = Color(0xFF3B82F6)
val AccentPurple = Color(0xFF8B5CF6)
val AccentCoral = Color(0xFFFB923C)

fun getPrimaryForAccent(accent: AccentColorChoice, dark: Boolean): Color {
    return when (accent) {
        AccentColorChoice.VIOLET -> if (dark) Color(0xFFC084FC) else Color(0xFF7E22CE)
        AccentColorChoice.INDIGO -> if (dark) Color(0xFF818CF8) else Color(0xFF4338CA)
        AccentColorChoice.CYAN -> if (dark) Color(0xFF38BDF8) else Color(0xFF0284C7)
        AccentColorChoice.EMERALD -> if (dark) Color(0xFF34D399) else Color(0xFF059669)
        AccentColorChoice.CORAL -> if (dark) Color(0xFFFB923C) else Color(0xFFEA580C)
        AccentColorChoice.ROSE -> if (dark) Color(0xFFFB7185) else Color(0xFFE11D48)
    }
}

fun getSecondaryForAccent(accent: AccentColorChoice, dark: Boolean): Color {
    return when (accent) {
        AccentColorChoice.VIOLET -> if (dark) Color(0xFFE9D5FF) else Color(0xFF9333EA)
        AccentColorChoice.INDIGO -> if (dark) Color(0xFFC7D2FE) else Color(0xFF4F46E5)
        AccentColorChoice.CYAN -> if (dark) Color(0xFFBAE6FD) else Color(0xFF0EA5E9)
        AccentColorChoice.EMERALD -> if (dark) Color(0xFFA7F3D0) else Color(0xFF10B981)
        AccentColorChoice.CORAL -> if (dark) Color(0xFFFED7AA) else Color(0xFFF97316)
        AccentColorChoice.ROSE -> if (dark) Color(0xFFFECDD3) else Color(0xFFF43F5E)
    }
}

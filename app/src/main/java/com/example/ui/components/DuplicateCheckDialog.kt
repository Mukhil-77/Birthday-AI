package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Birthday
import com.example.ui.theme.AccentGold

@Composable
fun DuplicateCheckDialog(
    candidate: Birthday,
    existingMatch: Birthday,
    onViewExisting: (Birthday) -> Unit,
    onUpdateExisting: (Birthday) -> Unit,
    onAddAnyway: (Birthday) -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = AccentGold,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Possible duplicate",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "This birthday may already exist in your records.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Comparison Cards
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Existing Record:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${existingMatch.name} • ${existingMatch.formattedDate()}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        if (existingMatch.relationship.isNotBlank()) {
                            Text(
                                text = "Relationship: ${existingMatch.relationship}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "New Candidate:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${candidate.name} • ${candidate.formattedDate()}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        if (candidate.relationship.isNotBlank()) {
                            Text(
                                text = "Relationship: ${candidate.relationship}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val updated = existingMatch.copy(
                                relationship = candidate.relationship.ifBlank { existingMatch.relationship },
                                notes = if (candidate.notes.isNotBlank()) candidate.notes else existingMatch.notes,
                                birthYear = candidate.birthYear ?: existingMatch.birthYear,
                                isReminderEnabled = candidate.isReminderEnabled,
                                reminderDaysBefore = candidate.reminderDaysBefore
                            )
                            onUpdateExisting(updated)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("duplicate_update_existing_btn")
                    ) {
                        Text("Update Existing Record")
                    }

                    FilledTonalButton(
                        onClick = { onAddAnyway(candidate) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("duplicate_add_anyway_btn")
                    ) {
                        Text("Add Anyway (Keep Both)")
                    }

                    OutlinedButton(
                        onClick = { onViewExisting(existingMatch) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("View Existing Record")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(20.dp)
    )
}

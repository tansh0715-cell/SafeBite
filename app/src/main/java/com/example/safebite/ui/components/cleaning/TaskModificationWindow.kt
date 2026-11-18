package com.example.safebite.ui.components.cleaning

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private const val EDIT_WINDOW_MILLIS = 60_000L

@Composable
fun TaskModificationWindow(
    createdAtMillis: Long,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var remainingMillis by remember(createdAtMillis) {
        mutableLongStateOf(
            (EDIT_WINDOW_MILLIS -
                    (System.currentTimeMillis() - createdAtMillis))
                .coerceIn(0L, EDIT_WINDOW_MILLIS)
        )
    }

    LaunchedEffect(createdAtMillis) {
        while (remainingMillis > 0L) {
            delay(1000L)

            remainingMillis = (
                    EDIT_WINDOW_MILLIS -
                            (System.currentTimeMillis() - createdAtMillis)
                    ).coerceIn(0L, EDIT_WINDOW_MILLIS)
        }
    }

    val canModify = remainingMillis > 0L
    val progress = remainingMillis / EDIT_WINDOW_MILLIS.toFloat()

    val seconds = (remainingMillis + 999L) / 1000L
    val timeText = "00:%02d".format(seconds)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Task Modification Window",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = if (canModify) "Available" else "Expired",
                    color = if (canModify)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Time remaining",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = timeText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = if (canModify)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.error,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onEdit,
                    enabled = canModify,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Edit Task")
                }

                OutlinedButton(
                    onClick = onDelete,
                    enabled = canModify,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Delete Task")
                }
            }

            Text(
                text = if (canModify) {
                    "You can edit or delete this task within 60 seconds after creation."
                } else {
                    "Modification time has expired."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
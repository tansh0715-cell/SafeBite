package com.example.safebite.ui.screen.cleaning.manager

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.safebite.ui.theme.*

@Composable
fun TaskSuccessNotification(
    remainingSeconds: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    showEditAction: Boolean = true,
    isRescheduling: Boolean = false
) {
    val progress = (remainingSeconds / 60f).coerceIn(0f, 1f)
    val timeText = "00:%02d".format(remainingSeconds.coerceAtLeast(0))

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = BackgroundWhite
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 10.dp
            ),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(21.dp)
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    text = if (isRescheduling) {
                        "Task rescheduled successfully"
                    } else {
                        "Task created successfully"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = timeText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (remainingSeconds <= 10) ErrorRed else PrimaryBlue
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isRescheduling) {
                        "Edit within 60 seconds"
                    } else {
                        "Edit or delete within 60 seconds"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showEditAction) {
                        TextButton(
                            onClick = onEdit,
                            enabled = remainingSeconds > 0,
                            contentPadding = PaddingValues(
                                horizontal = 6.dp,
                                vertical = 0.dp
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text("Edit")
                        }
                    }

                    if (!isRescheduling) {
                        TextButton(
                            onClick = onDelete,
                            enabled = remainingSeconds > 0,
                            contentPadding = PaddingValues(
                                horizontal = 6.dp,
                                vertical = 0.dp
                            ),
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = ErrorRed
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text("Delete")
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFDBEAFE))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(
                            if (remainingSeconds <= 10) ErrorRed
                            else PrimaryBlue
                        )
                )
            }
        }
    }
}
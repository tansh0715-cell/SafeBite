
package com.example.safebite.ui.screen.cleaning.manager

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.safebite.model.CleaningTask
import com.example.safebite.ui.components.SafeCard
import com.example.safebite.ui.components.StatusLabel
import com.example.safebite.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CleaningTaskManagerCard(
    task: CleaningTask,
    staffName: String,
    displayStatus: String,
    isHighlighted: Boolean = false,
    onClick: () -> Unit
){
    val statusColor = when (displayStatus) {
        "Completed" -> SuccessGreen
        "Overdue" -> ErrorRed
        else -> WarningOrange
    }

    val parsedDate = runCatching {
        LocalDate.parse(task.dueDate.take(10))
    }.getOrNull()

    val displayDate = parsedDate?.format(
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    ) ?: task.dueDate

    val displayTime = task.dueTime.take(5)

    val cardBackground by animateColorAsState(
        targetValue = if (isHighlighted) LightBlue else BackgroundWhite,
        label = "taskCardBackground"
    )

    val cardBorder by animateColorAsState(
        targetValue = if (isHighlighted) PrimaryBlue else BorderLight,
        label = "taskCardBorder"
    )

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = cardBackground
        ),
        border = BorderStroke(
            width = if (isHighlighted) 2.dp else 1.dp,
            color = cardBorder
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            // Task Name and Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = task.taskName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )

                Spacer(Modifier.width(8.dp))

                StatusLabel(
                    text = displayStatus,
                    color = statusColor
                )
            }

            Spacer(Modifier.height(8.dp))

            // Task Description
            Text(
                text = task.description ?: "",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1
            )

            Spacer(Modifier.height(10.dp))

            // Cleaning Area
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Cleaning area",
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )

                Spacer(Modifier.width(4.dp))

                Text(
                    text = task.cleaningArea,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )

                Spacer(Modifier.width(12.dp))

                // Assigned Staff
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Assigned staff",
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )

                Spacer(Modifier.width(4.dp))

                Text(
                    text = staffName,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1
                )
            }

            Spacer(Modifier.height(6.dp))

            // Due Date and Time
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )

                Spacer(Modifier.width(4.dp))

                Text(
                    text = "$displayDate  .  $displayTime",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.height(12.dp))

            HorizontalDivider(color = BorderLight)

            Spacer(Modifier.height(10.dp))

            // View Details
            Text(
                text = "View details",
                color = PrimaryBlue,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
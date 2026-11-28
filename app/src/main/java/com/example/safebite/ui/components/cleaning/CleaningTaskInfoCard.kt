package com.example.safebite.ui.components.cleaning

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.safebite.model.CleaningTask
import com.example.safebite.ui.components.InfoRow
import com.example.safebite.ui.components.SafeCard
import com.example.safebite.ui.components.StatusLabel
import com.example.safebite.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CleaningTaskInfoCard(
    task: CleaningTask,
    staffName: String,
    displayStatus: String
) {

    val statusColor = when (displayStatus) {
        "Completed" -> SuccessGreen
        "In Progress" -> PrimaryBlue
        "Overdue" -> ErrorRed
        else -> WarningOrange
    }

    // Format due date
    val parsedDate = runCatching {
        LocalDate.parse(task.dueDate.take(10))
    }.getOrNull()

    val displayDate = parsedDate?.format(
        DateTimeFormatter.ofPattern(
            "dd MMM yyyy",
            Locale.ENGLISH
        )
    ) ?: task.dueDate

    // Format due time
    val displayTime = task.dueTime.take(5)

    SafeCard {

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
                modifier = Modifier.weight(1f)
            )

            Spacer(Modifier.width(8.dp))

            StatusLabel(
                text = displayStatus,
                color = statusColor
            )
        }

        Spacer(Modifier.height(12.dp))

        HorizontalDivider(color = BorderLight)

        Spacer(Modifier.height(12.dp))

        // Cleaning Area
        InfoRow(
            icon = {
                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            },
            label = "Cleaning Area",
            value = task.cleaningArea
        )

        Spacer(Modifier.height(12.dp))

        // Assigned Staff
        InfoRow(
            icon = {
                Icon(
                    Icons.Default.Person,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            },
            label = "Assigned Staff",
            value = staffName
        )

        Spacer(Modifier.height(12.dp))

        // Due Date and Time
        InfoRow(
            icon = {
                Icon(
                    Icons.Default.DateRange,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            },
            label = "Due Date & Time",
            value = "$displayDate · $displayTime"
        )

        Spacer(Modifier.height(12.dp))

        HorizontalDivider(color = BorderLight)

        Spacer(Modifier.height(12.dp))

        // Task Description
        Text(
            text = "Task Description",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )

        Spacer(Modifier.height(6.dp))

        ExpandableDescription(
            description = task.description
        )
    }
}

@Composable
fun ExpandableDescription(
    description: String?
) {
    val text = description?.takeIf { it.isNotBlank() }
        ?: "No description provided"

    var expanded by remember { mutableStateOf(false) }
    var hasOverflow by remember { mutableStateOf(false) }

    Column {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = if (expanded) Int.MAX_VALUE else 4,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result ->
                hasOverflow = result.hasVisualOverflow
            }
        )

        if (hasOverflow || expanded) {
            Text(
                text = if (expanded) "View Less" else "View More",
                style = MaterialTheme.typography.labelLarge,
                color = PrimaryBlue,
                modifier = Modifier
                    .clickable {
                        expanded = !expanded
                    }
                    .padding(top = 4.dp)
            )
        }
    }
}
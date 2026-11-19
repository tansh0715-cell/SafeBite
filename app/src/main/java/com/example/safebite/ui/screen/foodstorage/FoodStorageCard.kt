package com.example.safebite.ui.screen.foodstorage

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.safebite.model.FoodStorageRecord
import com.example.safebite.ui.components.SafeCard
import com.example.safebite.ui.components.StatusLabel
import com.example.safebite.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun FoodStorageCard(
    record: FoodStorageRecord,
    onClick: () -> Unit
) {
    val expiryDate = runCatching {
        LocalDate.parse(record.expiryDate.take(10))
    }.getOrNull()

    val today = LocalDate.now()

    val expiryText = expiryDate?.format(
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    ) ?: record.expiryDate

    val expiryLabel = when {
        expiryDate == null -> "Exp $expiryText"
        expiryDate.isBefore(today) -> "Expired"
        else -> "Exp $expiryText"
    }

    val expiryColor = when {
        expiryDate == null -> PrimaryBlue
        expiryDate.isBefore(today) -> ErrorRed
        expiryDate.isBefore(today.plusDays(7)) -> WarningOrange
        else -> PrimaryBlue
    }

    SafeCard(
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = SecondaryBlue,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "📦",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = record.foodName,
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = record.storageLocation,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(Modifier.width(8.dp))

            StatusLabel(
                text = expiryLabel,
                color = expiryColor
            )
        }
    }
}
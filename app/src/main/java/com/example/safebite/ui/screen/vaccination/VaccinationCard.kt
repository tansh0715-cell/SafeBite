package com.example.safebite.ui.screen.vaccination

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.safebite.model.CertStatus
import com.example.safebite.model.Vaccination
import com.example.safebite.model.displayStatus
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*

/** One record in a list. showName = true on the manager side. */
@Composable
fun VaccinationCard(record: Vaccination, showName: Boolean, isLatest: Boolean = true, onClick: () -> Unit) {
    val status = record.displayStatus(isLatest)
    SafeCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (showName) record.staffName else "Typhoid vaccination",
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            StatusLabel(status.label, statusColor(status))
        }
        Spacer(Modifier.height(4.dp))
        Text("Certificate no: ${record.certificateNumber}", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        Text(
            "Vaccinated ${Formats.date(record.vaccinationDate)} · Expires ${Formats.date(record.expiryDate)}",
            color = TextSecondary,
            style = MaterialTheme.typography.bodyMedium
        )
        if (status == CertStatus.REJECTED && record.rejectionReason != null) {
            Spacer(Modifier.height(4.dp))
            Text("Reason: ${record.rejectionReason}", color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(8.dp))
        Text("View certificate", color = PrimaryBlue, style = MaterialTheme.typography.labelLarge)
    }
}

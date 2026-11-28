package com.example.safebite.ui.components.cleaning

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.safebite.model.CleaningTask
import com.example.safebite.ui.theme.*

@Composable
fun StaffCompletionEvidenceCard(
    task: CleaningTask,
    photoUrl: String?,
    onUploadPhoto: () -> Unit,
    isCompleted: Boolean = false
) {
    val hasUploadedPhoto = !task.completionPhotoUrl.isNullOrBlank()
    val hasPhotoPreview = !photoUrl.isNullOrBlank()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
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
                    text = "Completion Evidence",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = if (hasUploadedPhoto)
                        "PHOTO UPLOADED"
                    else
                        "PHOTO REQUIRED",
                    color = if (hasUploadedPhoto)
                        SuccessGreen
                    else
                        WarningOrange,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            HorizontalDivider()

            if (hasPhotoPreview) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = "Cleaning completion photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            BackgroundLight,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(40.dp)
                        )

                        Text(
                            text = if (hasUploadedPhoto)
                                "Photo uploaded, preview unavailable"
                            else
                                "No photo uploaded",
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = if (hasUploadedPhoto)
                                "Please wait or reopen the task to load the photo."
                            else
                                "Upload a photo as proof of completed cleaning.",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (!isCompleted) {
                OutlinedButton(
                    onClick = onUploadPhoto,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        if (hasUploadedPhoto) "Change Photo"
                        else "Upload Photo"
                    )
                }
            }
        }
    }
}
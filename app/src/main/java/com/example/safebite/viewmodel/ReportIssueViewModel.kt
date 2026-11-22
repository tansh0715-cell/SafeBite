package com.example.safebite.viewmodel

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.safebite.data.hygiene.HygieneReportRepository
import com.example.safebite.model.HYGIENE_DESCRIPTION_MAX_LENGTH
import com.example.safebite.model.HYGIENE_DESCRIPTION_MIN_LENGTH
import com.example.safebite.model.HYGIENE_PHOTO_MAX_BYTES
import io.github.jan.supabase.exceptions.HttpRequestException
import kotlinx.coroutines.launch

class ReportIssueViewModel : ViewModel() {
    private val repo = HygieneReportRepository()

    var problemType by mutableStateOf("")
    var description by mutableStateOf("")
    var photoUri by mutableStateOf<Uri?>(null)
    var photoName by mutableStateOf<String?>(null)

    var problemTypeError by mutableStateOf<String?>(null)
    var descriptionError by mutableStateOf<String?>(null)
    var photoError by mutableStateOf<String?>(null)

    var isSubmitting by mutableStateOf(false)
    var isUploadingPhoto by mutableStateOf(false)
    var dirty by mutableStateOf(false)

    fun onProblemTypeChange(value: String) {
        problemType = value
        problemTypeError = null
        dirty = true
    }

    fun onDescriptionChange(value: String) {
        description = value
        descriptionError = when {
            value.length > HYGIENE_DESCRIPTION_MAX_LENGTH ->
                "Description cannot exceed $HYGIENE_DESCRIPTION_MAX_LENGTH characters."
            else -> null
        }
        dirty = true
    }

    fun setPhoto(uri: Uri, name: String?) {
        photoUri = uri
        photoName = name
        photoError = null
        dirty = true
    }

    fun setPhotoSelectionError(message: String) {
        photoError = message
    }

    fun clearPhoto() {
        photoUri = null
        photoName = null
        photoError = null
        dirty = true
    }

    fun validate(): Boolean {
        val trimmedDescription = description.trim()

        problemTypeError = if (problemType.isBlank()) {
            "Please select a problem type."
        } else null

        descriptionError = when {
            trimmedDescription.isEmpty() -> "Description is required."
            trimmedDescription.length < HYGIENE_DESCRIPTION_MIN_LENGTH ->
                "Description must be at least $HYGIENE_DESCRIPTION_MIN_LENGTH characters."
            trimmedDescription.length > HYGIENE_DESCRIPTION_MAX_LENGTH ->
                "Description cannot exceed $HYGIENE_DESCRIPTION_MAX_LENGTH characters."
            else -> null
        }

        return problemTypeError == null && descriptionError == null
    }

    fun submit(
        staffId: String,
        readImage: suspend (Uri) -> Pair<ByteArray, String>,
        onDone: () -> Unit,
        onMessage: (String) -> Unit
    ) {
        if (!validate()) return

        viewModelScope.launch {
            isSubmitting = true
            photoError = null

            try {
                val photoUrl = photoUri?.let { uri ->
                    isUploadingPhoto = true
                    val (bytes, extension) = readImage(uri)

                    if (bytes.size > HYGIENE_PHOTO_MAX_BYTES) {
                        photoError = "The photo is larger than 5 MB. Please choose another photo."
                        isSubmitting = false
                        isUploadingPhoto = false
                        return@launch
                    }

                    repo.uploadPhoto(staffId, bytes, extension)
                }

                isUploadingPhoto = false
                repo.submitReport(
                    staffId = staffId,
                    problemType = problemType,
                    description = description.trim(),
                    photoUrl = photoUrl
                )
                onMessage("Hygiene report submitted.")
                onDone()
            } catch (e: HttpRequestException) {
                onMessage("No internet connection. Your report was not submitted. Please try again.")
            } catch (e: Exception) {
                onMessage("Could not submit the report. Please try again.")
            } finally {
                isSubmitting = false
                isUploadingPhoto = false
            }
        }
    }
}

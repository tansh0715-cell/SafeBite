package com.example.safebite.ui.screen.hygiene

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.safebite.model.HYGIENE_DESCRIPTION_MAX_LENGTH
import com.example.safebite.model.HYGIENE_DESCRIPTION_MIN_LENGTH
import com.example.safebite.model.HYGIENE_PHOTO_MAX_BYTES
import com.example.safebite.model.HYGIENE_PROBLEM_TYPES
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*
import com.example.safebite.viewmodel.ReportIssueViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ReportIssueFormScreen(
    staffId: String,
    onBack: () -> Unit,
    onSubmitted: () -> Unit,
    vm: ReportIssueViewModel = viewModel()
) {
    val context = LocalContext.current
    val messenger = LocalMessenger.current

    var showSubmitConfirmation by remember { mutableStateOf(false) }
    var showLeaveConfirmation by remember { mutableStateOf(false) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var pendingCameraName by rememberSaveable { mutableStateOf<String?>(null) }

    val descriptionRequester = remember { BringIntoViewRequester() }
    var descriptionFocused by remember { mutableStateOf(false) }

    LaunchedEffect(descriptionFocused) {
        if (descriptionFocused) {
            delay(350L)
            descriptionRequester.bringIntoView()
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val (name, size) = readImageInfo(context, uri)
            when {
                !isSupportedImage(context, uri, name) ->
                    vm.setPhotoSelectionError("Please choose a JPG, PNG or WEBP photo.")
                size > HYGIENE_PHOTO_MAX_BYTES ->
                    vm.setPhotoSelectionError("The photo is larger than 5 MB. Please choose another photo.")
                else -> vm.setPhoto(uri, name)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            val (_, size) = readImageInfo(context, uri)
            if (size > HYGIENE_PHOTO_MAX_BYTES) {
                vm.setPhotoSelectionError("The photo is larger than 5 MB. Please retake the photo.")
            } else {
                vm.setPhoto(uri, pendingCameraName ?: "hygiene-photo.jpg")
            }
        }
        pendingCameraUri = null
        pendingCameraName = null
    }

    fun takePhoto() {
        val file = createCameraFile(context)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        pendingCameraUri = uri
        pendingCameraName = file.name
        cameraLauncher.launch(uri)
    }

    val goBack: () -> Unit = {
        when {
            vm.isSubmitting -> Unit
            vm.dirty -> showLeaveConfirmation = true
            else -> onBack()
        }
    }
    BackHandler(onBack = goBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundLight)
            .imePadding()
    ) {
        SubScreenTopBar(
            title = "Report an issue",
            subtitle = "Staff workspace",
            onBack = goBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Tell the manager about a hygiene problem in the restaurant.",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )

            DropdownField(
                label = "Problem type",
                options = HYGIENE_PROBLEM_TYPES,
                selected = vm.problemType,
                onSelect = vm::onProblemTypeChange,
                required = true,
                error = vm.problemTypeError
            )

            val descriptionError = vm.descriptionError
            OutlinedTextField(
                value = vm.description,
                onValueChange = vm::onDescriptionChange,
                label = { Text("Description *") },
                placeholder = { Text("Describe the hygiene problem") },
                isError = descriptionError != null,
                supportingText = {
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            text = descriptionError
                                ?: "At least $HYGIENE_DESCRIPTION_MIN_LENGTH characters",
                            color = if (descriptionError != null) ErrorRed else TextSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${vm.description.length}/$HYGIENE_DESCRIPTION_MAX_LENGTH",
                            color = if (vm.description.length > HYGIENE_DESCRIPTION_MAX_LENGTH) {
                                ErrorRed
                            } else {
                                TextSecondary
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(descriptionRequester)
                    .onFocusChanged { descriptionFocused = it.isFocused },
                shape = RoundedCornerShape(10.dp)
            )

            Text("Photo (optional)", fontWeight = FontWeight.Medium, color = TextPrimary)
            Text(
                text = "JPG, PNG or WEBP, maximum 5 MB. You can take a photo or choose one from the gallery.",
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )

            if (vm.photoUri == null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LightBlue,
                    border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Add a photo of the problem",
                            color = TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = ::takePhoto) { Text("Camera") }
                            OutlinedButton(
                                onClick = {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            ) { Text("Gallery") }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box {
                        AsyncImage(
                            model = vm.photoUri,
                            contentDescription = "Selected hygiene photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )

                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(BackgroundWhite.copy(alpha = 0.92f))
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            TextButton(onClick = ::takePhoto) { Text("Retake") }
                            TextButton(
                                onClick = {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            ) { Text("Change") }
                            TextButton(onClick = vm::clearPhoto) {
                                Text("Remove", color = ErrorRed)
                            }
                        }
                    }
                    Text(
                        text = vm.photoName ?: "Selected photo",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (vm.photoError != null) {
                Text(
                    text = vm.photoError.orEmpty(),
                    color = ErrorRed,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            NoteBox(
                "A report ID, your name and the submission time are added automatically. "
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PrimaryButton(
                    text = "Submit",
                    onClick = {
                        if (vm.validate()) showSubmitConfirmation = true
                    },
                    modifier = Modifier.weight(1f),
                    loading = vm.isSubmitting
                )
                OutlinedButton(
                    onClick = goBack,
                    enabled = !vm.isSubmitting,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Cancel")
                }
            }

            if (vm.isUploadingPhoto) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = "Uploading ${vm.photoName ?: "photo"}...",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            } else if (vm.isSubmitting) {
                Text(
                    text = "Submitting report...",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    if (showSubmitConfirmation) {
        ConfirmDialog(
            title = "Submit this report?",
            text = "The report ID and submission time will be added automatically. " +
                    "You cannot edit the report after submitting it.",
            confirmText = "Submit",
            onConfirm = {
                showSubmitConfirmation = false
                vm.submit(
                    staffId = staffId,
                    readImage = { uri ->
                        withContext(Dispatchers.IO) {
                            val bytes = context.contentResolver.openInputStream(uri)
                                ?.use { it.readBytes() }
                                ?: throw IllegalStateException("Could not read the photo")
                            val extension = when (context.contentResolver.getType(uri)) {
                                "image/png" -> "png"
                                "image/webp" -> "webp"
                                else -> "jpg"
                            }
                            bytes to extension
                        }
                    },
                    onDone = onSubmitted,
                    onMessage = messenger::show
                )
            },
            onDismiss = { showSubmitConfirmation = false }
        )
    }

    if (showLeaveConfirmation) {
        ConfirmDialog(
            title = "Leave this page?",
            text = "The details and photo you entered will be lost.",
            confirmText = "Leave",
            danger = true,
            onConfirm = {
                showLeaveConfirmation = false
                onBack()
            },
            onDismiss = { showLeaveConfirmation = false }
        )
    }
}

private fun createCameraFile(context: Context): File {
    val directory = File(context.cacheDir, "images").apply { mkdirs() }
    return File.createTempFile("hygiene_", ".jpg", directory)
}

private fun readImageInfo(context: Context, uri: Uri): Pair<String, Long> {
    var name = "photo.jpg"
    var size = 0L

    runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIndex >= 0 && !cursor.isNull(nameIndex)) {
                    name = cursor.getString(nameIndex)
                }
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    size = cursor.getLong(sizeIndex)
                }
            }
        }
    }

    return name to size
}

private fun isSupportedImage(context: Context, uri: Uri, name: String): Boolean {
    val allowedTypes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
    val mimeType = context.contentResolver.getType(uri)
    if (mimeType != null && mimeType in allowedTypes) return true

    val extension = name.substringAfterLast('.', "").lowercase()
    return extension in setOf("jpg", "jpeg", "png", "webp")
}

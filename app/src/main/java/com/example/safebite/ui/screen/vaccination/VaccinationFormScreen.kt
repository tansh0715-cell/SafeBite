package com.example.safebite.ui.screen.vaccination

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.safebite.data.vaccination.VaccinationRepository
import com.example.safebite.ui.components.*
import com.example.safebite.ui.theme.*
import io.github.jan.supabase.exceptions.HttpRequestException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private const val MAX_FILE_BYTES = 5 * 1024 * 1024 // 5 MB

class VaccinationFormViewModel : ViewModel() {
    private val repo = VaccinationRepository()

    var loadedFor by mutableStateOf<String?>(null)
    var isLoading by mutableStateOf(false)
    var isSaving by mutableStateOf(false)

    var certificateNumber by mutableStateOf("")
    var vaccinationDate by mutableStateOf<LocalDate?>(null)
    var expiryDate by mutableStateOf<LocalDate?>(null)
    var existingDocUrl by mutableStateOf<String?>(null) // when renewing
    var pickedImage by mutableStateOf<Uri?>(null)
    var dirty by mutableStateOf(false)

    var certError by mutableStateOf<String?>(null)
    var vacDateError by mutableStateOf<String?>(null)
    var expDateError by mutableStateOf<String?>(null)
    var docError by mutableStateOf<String?>(null)

    val hasDocument: Boolean get() = pickedImage != null || existingDocUrl != null

    /** When renewing, fill the form with the old record. */
    fun loadExisting(recordId: String) {
        if (loadedFor == recordId) return
        loadedFor = recordId
        viewModelScope.launch {
            isLoading = true
            try {
                val r = repo.getRecord(recordId)
                certificateNumber = r.certificateNumber
                existingDocUrl = r.documentUrl
                // Dates are left empty on purpose: the staff enters the new dates
            } catch (e: Exception) {
                // keep the form empty if loading fails
            }
            isLoading = false
        }
    }

    fun validate(): Boolean {
        val today = LocalDate.now()
        certError = if (certificateNumber.isBlank()) "Certificate number is required" else null
        vacDateError = when {
            vaccinationDate == null -> "Vaccination date is required"
            vaccinationDate!!.isAfter(today) -> "Vaccination date cannot be in the future"
            else -> null
        }
        expDateError = when {
            expiryDate == null -> "Expiry date is required"
            vaccinationDate != null && !expiryDate!!.isAfter(vaccinationDate!!) -> "Expiry date must be after the vaccination date"
            else -> null
        }
        docError = if (!hasDocument) "Please upload a photo of your certificate" else null
        return listOf(certError, vacDateError, expDateError, docError).all { it == null }
    }

    fun save(
        userId: String,
        recordId: String?,
        readImage: suspend (Uri) -> Pair<ByteArray, String>,
        onDone: () -> Unit,
        onMessage: (String) -> Unit
    ) {
        viewModelScope.launch {
            isSaving = true
            try {
                // 1. Upload a new photo if one was picked
                val docUrl = pickedImage?.let { uri ->
                    val (bytes, ext) = readImage(uri)
                    if (bytes.size > MAX_FILE_BYTES) {
                        docError = "The photo is too big. Maximum size is 5 MB."
                        isSaving = false
                        return@launch
                    }
                    repo.uploadDocument(userId, bytes, ext)
                } ?: existingDocUrl!!

                // 2. Save the record
                if (recordId == null) {
                    repo.submit(userId, certificateNumber.trim(), vaccinationDate!!, expiryDate!!, docUrl)
                    onMessage("Vaccination record submitted. Waiting for manager approval.")
                } else {
                    repo.renew(recordId, certificateNumber.trim(), vaccinationDate!!, expiryDate!!, docUrl)
                    onMessage("Vaccination record renewed. Waiting for manager approval.")
                }
                onDone()
            } catch (e: HttpRequestException) {
                onMessage("No internet connection. Your input is kept, please try again.")
            } catch (e: Exception) {
                onMessage("Could not save the record. Please try again.")
            }
            isSaving = false
        }
    }
}

/** Add a new record (recordId = null) or renew an old one. */
@Composable
fun VaccinationFormScreen(
    userId: String,
    recordId: String?,
    onBack: () -> Unit,
    vm: VaccinationFormViewModel = viewModel()
) {
    val messenger = LocalMessenger.current
    val context = LocalContext.current
    val isRenew = recordId != null

    LaunchedEffect(recordId) { if (recordId != null) vm.loadExisting(recordId) }

    var confirmSubmit by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            vm.pickedImage = uri
            vm.docError = null
            vm.dirty = true
        }
    }

    val goBack: () -> Unit = {
        if (vm.dirty) {
            confirmLeave = true
        } else {
            onBack()
        }
    }
    BackHandler(onBack = goBack)

    Column(Modifier.fillMaxSize().background(BackgroundLight)) {
        SubScreenTopBar(
            if (isRenew) "Renew vaccination record" else "Add vaccination record",
            "Staff workspace",
            onBack = goBack
        )
        if (vm.isLoading) {
            LoadingBox()
        } else Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SafeCard {
                Text("Typhoid vaccination", fontWeight = FontWeight.SemiBold)
                Text("Required for all food handlers.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
            }

            FormField(
                "Certificate number", vm.certificateNumber,
                { vm.certificateNumber = it.uppercase(); vm.certError = null; vm.dirty = true },
                required = true, hint = "As printed on the certificate, e.g. TY20260451",
                error = vm.certError, keyboardType = KeyboardType.Ascii
            )
            DateField("Vaccination date", vm.vaccinationDate,
                { vm.vaccinationDate = it; vm.vacDateError = null; vm.dirty = true },
                required = true, error = vm.vacDateError)
            DateField("Expiry date", vm.expiryDate,
                { vm.expiryDate = it; vm.expDateError = null; vm.dirty = true },
                required = true, error = vm.expDateError)

            // Document upload
            Text("Certificate photo *", fontWeight = FontWeight.Medium)
            Text("JPG or PNG, maximum 5 MB", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            val shape = RoundedCornerShape(12.dp)
            val previewModel: Any? = vm.pickedImage ?: vm.existingDocUrl
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(shape)
                    .background(BackgroundWhite)
                    .border(1.dp, if (vm.docError != null) ErrorRed else BorderLight, shape)
                    .clickable {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
            ) {
                if (previewModel != null) {
                    AsyncImage(
                        model = previewModel,
                        contentDescription = "Certificate preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("Tap to choose a photo of your certificate", color = PrimaryBlue)
                }
            }
            if (vm.docError != null) Text(vm.docError!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
            if (vm.pickedImage != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text("Change photo") }
                    OutlinedButton(
                        onClick = { vm.pickedImage = null },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                    ) { Text("Remove") }
                }
            }

            NoteBox("Your record will be Pending until the manager checks and approves it.")

            PrimaryButton(
                if (isRenew) "Submit renewal" else "Submit record",
                onClick = { if (vm.validate()) confirmSubmit = true },
                loading = vm.isSaving
            )
            if (vm.isSaving) Text("Uploading, please wait...", color = TextSecondary, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = goBack, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
        }
    }

    if (confirmSubmit) {
        ConfirmDialog(
            title = "Submit this record?",
            text = "Please check that the certificate number and dates are correct.",
            confirmText = "Submit",
            onConfirm = {
                confirmSubmit = false
                vm.save(
                    userId = userId,
                    recordId = recordId,
                    readImage = { uri ->
                        withContext(Dispatchers.IO) {
                            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                ?: throw IllegalStateException("Could not read the photo")
                            val ext = if (context.contentResolver.getType(uri) == "image/png") "png" else "jpg"
                            bytes to ext
                        }
                    },
                    onDone = onBack,
                    onMessage = messenger::show
                )
            },
            onDismiss = { confirmSubmit = false }
        )
    }
    if (confirmLeave) {
        ConfirmDialog(
            title = "Leave this page?",
            text = "The details you entered will be lost.",
            confirmText = "Leave",
            danger = true,
            onConfirm = { confirmLeave = false; onBack() },
            onDismiss = { confirmLeave = false }
        )
    }
}

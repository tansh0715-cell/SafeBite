package com.example.safebite.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.safebite.model.CertStatus
import com.example.safebite.ui.theme.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------- Messages at the bottom of the screen ----------

/** Shows a short message at the bottom. It stays visible even after going back a page. */
class Messenger(private val scope: CoroutineScope, val host: SnackbarHostState) {
    fun show(message: String) {
        scope.launch {
            host.currentSnackbarData?.dismiss()
            host.showSnackbar(message)
        }
    }
}

val LocalMessenger = staticCompositionLocalOf<Messenger> { error("Messenger not provided") }

// ---------- Date format: DD/MM/YYYY and 12-hour time ----------

object Formats {
    private val dateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
    private val dateTimeFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy h:mm a", Locale.ENGLISH)

    fun date(value: LocalDate?): String = value?.format(dateFmt) ?: ""

    fun date(iso: String?): String =
        iso?.let { runCatching { LocalDate.parse(it.take(10)).format(dateFmt) }.getOrDefault(it) } ?: "-"

    fun dateTime(iso: String?): String =
        iso?.let {
            runCatching {
                OffsetDateTime.parse(it).atZoneSameInstant(ZoneId.systemDefault()).format(dateTimeFmt)
            }.getOrDefault(date(it))
        } ?: "-"
}

// ---------- Status labels ----------

fun statusColor(status: CertStatus): Color = when (status) {
    CertStatus.PENDING -> PrimaryBlue
    CertStatus.VALID -> SuccessGreen
    CertStatus.EXPIRING -> WarningOrange
    CertStatus.EXPIRED, CertStatus.REJECTED -> ErrorRed
}

@Composable
fun StatusLabel(text: String, color: Color) {
    Surface(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AccountStatusLabel(status: String) {
    if (status == "active") StatusLabel("Active", SuccessGreen)
    else StatusLabel("Inactive", ErrorRed)
}

// ---------- Layout pieces ----------

/** Top bar for inner pages (with a back arrow). */
@Composable
fun SubScreenTopBar(title: String, subtitle: String? = null, onBack: () -> Unit) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PrimaryBlue)
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
        HorizontalDivider(color = BorderLight)
    }
}

@Composable
fun SafeCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    val border = BorderStroke(1.dp, BorderLight)
    val shape = RoundedCornerShape(12.dp)
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), colors = colors, border = border, shape = shape) {
            Column(Modifier.padding(16.dp), content = content)
        }
    } else {
        Card(modifier = modifier.fillMaxWidth(), colors = colors, border = border, shape = shape) {
            Column(Modifier.padding(16.dp), content = content)
        }
    }
}

@Composable
fun InfoRow(
    label: String,
    value: String,
    icon: (@Composable () -> Unit)? = null
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            icon()
            Spacer(Modifier.width(8.dp))
        }
        Text(label, color = TextSecondary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.42f))
        Text(value, color = TextPrimary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.58f))
    }
    HorizontalDivider(color = BorderLight)
}

@Composable
fun NoteBox(text: String, color: Color = PrimaryBlue) {
    Surface(color = color.copy(alpha = 0.08f), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, color.copy(alpha = 0.25f))) {
        Text(text, color = color, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp).fillMaxWidth())
    }
}

@Composable
fun LoadingBox() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = PrimaryBlue) }
}

/** Loading spinner for use inside a scrolling list. */
@Composable
fun ListLoading() {
    Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = PrimaryBlue)
    }
}

@Composable
fun ErrorBox(message: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(message, color = ErrorRed, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onRetry) { Text("Try again") }
    }
}

@Composable
fun EmptyBox(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        Text(text, color = TextSecondary, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, loading: Boolean = false) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth().height(50.dp)
    ) {
        if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
        else Text(text)
    }
}

@Composable
fun FilterChipRow(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 8.dp
        val minChipWidth = 100.dp
        val fitsInOneRow = (maxWidth - gap * (options.size - 1)) / options.size >= minChipWidth

        if (fitsInOneRow) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                options.forEach { option ->
                    SafeFilterChip(option, option == selected, { onSelect(option) }, Modifier.weight(1f))
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                options.forEach { option ->
                    SafeFilterChip(option, option == selected, { onSelect(option) }, Modifier.widthIn(min = minChipWidth))
                }
            }
        }
    }
}

@Composable
private fun SafeFilterChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(36.dp)
            .clip(shape)
            .background(if (selected) SecondaryBlue else Color.Transparent)
            .border(1.dp, if (selected) SecondaryBlue else BorderLight, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
    ) {
        Text(
            text = text,
            color = if (selected) PrimaryBlue else TextPrimary,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

/**
 * Filter chips displayed in a single, horizontally scrollable row.
 */
@Composable
fun ScrollableFilterChipRow(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(options) { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(option) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SecondaryBlue,
                    selectedLabelColor = PrimaryBlue
                )
            )
        }
    }
}

// ---------- Form fields ----------

@Composable
fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    hint: String? = null,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isPassword: Boolean = false,
    placeholder: String? = null
) {
    var showPassword by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(if (required) "$label *" else label) },
        isError = error != null,
        supportingText = if (error != null || hint != null) {
            { Text(error ?: hint ?: "") }
        } else null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (isPassword && !showPassword) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = if (isPassword) {
            { TextButton(onClick = { showPassword = !showPassword }) { Text(if (showPassword) "Hide" else "Show") } }
        } else null,
        enabled = enabled,
        singleLine = singleLine,
        minLines = minLines,
        modifier = modifier.fillMaxWidth(),
        placeholder = placeholder?.let { { Text(it) } }
    )
}

@Composable
fun DropdownField(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    required: Boolean = false,
    error: String? = null,
    placeholder: String? = null,
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    var fieldWidth by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    Box {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(if (required) "$label *" else label) },
            placeholder = { Text("Select ${label.lowercase()}") },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { fieldWidth = with(density) { it.size.width.toDp() } }
        )
        if (enabled) {
            Box(Modifier.matchParentSize().clickable { expanded = true })
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(fieldWidth)
        ) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(option) }, onClick = {
                    onSelect(option)
                    expanded = false
                })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    value: LocalDate?,
    onValueChange: (LocalDate) -> Unit,
    required: Boolean = false,
    error: String? = null
) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedTextField(
            value = Formats.date(value),
            onValueChange = {},
            readOnly = true,
            label = { Text(if (required) "$label *" else label) },
            placeholder = { Text("DD/MM/YYYY") },
            trailingIcon = { Icon(Icons.Filled.DateRange, contentDescription = "Pick date") },
            isError = error != null,
            supportingText = { Text(error ?: "DD/MM/YYYY") },
            modifier = Modifier.fillMaxWidth()
        )
        Box(Modifier.matchParentSize().clickable { open = true })
    }
    if (open) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = value?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        onValueChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    open = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }
}

// ---------- Dialogs ----------

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = false
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText, color = if (danger) ErrorRed else PrimaryBlue)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
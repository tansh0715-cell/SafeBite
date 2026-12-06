package com.example.safebite.nav

import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.example.safebite.model.UserProfile
import com.example.safebite.model.UserRole
import com.example.safebite.notification.NotificationHelper
import com.example.safebite.notification.foodstorage.FoodStorageNotificationScheduler
import com.example.safebite.ui.components.LocalMessenger
import com.example.safebite.ui.components.Messenger
import com.example.safebite.ui.screen.foodstorage.FoodStorageScreen
import com.example.safebite.ui.screen.hygiene.HygieneReportDetailRoute
import com.example.safebite.ui.screen.hygiene.HygieneReportListScreen
import com.example.safebite.ui.screen.hygiene.ReportIssueFormScreen
import com.example.safebite.ui.screen.report.ReportGenerationScreen
import com.example.safebite.ui.screen.StaffManagementScreen
import com.example.safebite.ui.screen.VaccineCertificateScreen
import com.example.safebite.ui.screen.profile.ChangePasswordScreen
import com.example.safebite.ui.screen.profile.ProfileScreen
import com.example.safebite.ui.screen.staff.AddStaffScreen
import com.example.safebite.ui.screen.staff.StaffDetailScreen
import com.example.safebite.ui.screen.staff.StaffTaskSummaryScreen
import com.example.safebite.ui.screen.cleaning.manager.ManagerCleaningTaskListScreen
import com.example.safebite.ui.screen.cleaning.CleaningTaskDetailRoute
import com.example.safebite.ui.screen.cleaning.manager.AddCleaningTaskScreen
import com.example.safebite.ui.screen.cleaning.manager.CleaningTaskDraft
import com.example.safebite.ui.screen.cleaning.staff.StaffCleaningTaskListScreen
import com.example.safebite.ui.screen.foodstorage.FoodStorageDetailScreen
import com.example.safebite.ui.screen.foodstorage.FoodStorageFormScreen
import com.example.safebite.ui.screen.vaccination.ManagerVaccinationListScreen
import com.example.safebite.ui.screen.vaccination.VaccinationDetailScreen
import com.example.safebite.ui.screen.vaccination.VaccinationFormScreen
import com.example.safebite.ui.theme.BackgroundWhite
import com.example.safebite.ui.theme.PrimaryBlue
import com.example.safebite.ui.theme.TextSecondary
import com.example.safebite.viewmodel.CleaningTaskViewModel
import com.example.safebite.viewmodel.FoodStorageViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

// Inner pages (no bottom bar)
object Routes {
    const val STAFF_DETAIL = "STAFF_DETAIL/{staffId}"
    const val ADD_STAFF = "ADD_STAFF"
    const val STAFF_SUMMARY = "STAFF_SUMMARY"
    const val MANAGER_CERTS = "MANAGER_CERTS"
    const val VACCINATION_DETAIL = "VACCINATION_DETAIL/{recordId}"
    const val VACCINATION_FORM = "VACCINATION_FORM?recordId={recordId}"
    const val PROFILE = "PROFILE"
    const val CHANGE_PASSWORD = "CHANGE_PASSWORD"
    const val ADD_CLEANING_TASK = "ADD_CLEANING_TASK"
    const val CLEANING_TASK_DETAIL = "CLEANING_TASK_DETAIL/{taskId}"
    const val REPORT_ISSUE_FORM = "REPORT_ISSUE_FORM"
    const val HYGIENE_REPORT_DETAIL = "HYGIENE_REPORT_DETAIL/{reportId}"

    fun staffDetail(id: String) = "STAFF_DETAIL/$id"
    fun cleaningTaskDetail(id: String) = "CLEANING_TASK_DETAIL/$id"
    fun hygieneReportDetail(id: String) = "HYGIENE_REPORT_DETAIL/$id"
    fun vaccinationDetail(id: String) = "VACCINATION_DETAIL/$id"
    fun vaccinationForm(recordId: String? = null) =
        if (recordId == null) "VACCINATION_FORM" else "VACCINATION_FORM?recordId=$recordId"
}

private fun titleFor(route: String?, role: UserRole): String = when (route) {
    "STAFF_MANAGEMENT" -> "Staff accounts"
    "CLEANING_TASK" -> if (role == UserRole.MANAGER) "Cleaning tasks" else "My cleaning tasks"
    "REPORT_ISSUE" -> if (role == UserRole.MANAGER) "Hygiene issues" else "My hygiene reports"
    "VACCINE_CERT" -> "My vaccination record"
    "FOOD_STORAGE" -> "Food storage"
    "REPORT_GENERATION" -> "Generate report"
    else -> "SafeBite"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(
    navController: NavHostController,
    user: UserProfile,
    onLogout: () -> Unit,
    notificationTaskId: String? = null,
    onNotificationTaskNavigated: () -> Unit = {},
    notificationFoodId: String? = null,
    onNotificationFoodNavigated: () -> Unit = {}
){
    val userRole = user.toUserRole()
    val context = LocalContext.current
    val isManager = userRole == UserRole.MANAGER
    val cleaningTaskViewModel: CleaningTaskViewModel = viewModel()
    val foodStorageViewModel: FoodStorageViewModel = viewModel()
    val startDestination = when (userRole) {
        UserRole.MANAGER -> "STAFF_MANAGEMENT"
        UserRole.STAFF -> "CLEANING_TASK"
    }

    // Navigate to Food Storage Detail when notification is clicked
    LaunchedEffect(notificationFoodId) {
        val foodId = notificationFoodId

        if (!foodId.isNullOrBlank()) {
            navController.navigate("FOOD_STORAGE_DETAIL/$foodId") {
                popUpTo(startDestination) {
                    inclusive = false
                }
                launchSingleTop = true
            }

            onNotificationFoodNavigated()
        }
    }

    // Navigate to the specific Cleaning Task when notification is clicked
    LaunchedEffect(notificationTaskId) {
        val taskId = notificationTaskId

        if (!taskId.isNullOrBlank()) {
            navController.navigate(Routes.cleaningTaskDetail(taskId)) {
                popUpTo(startDestination) {
                    inclusive = false
                }
                launchSingleTop = true
            }

            onNotificationTaskNavigated()
        }
    }

    val snackbarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val messenger = remember { Messenger(scope, snackbarHost) }

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val mainRoutes = getNavigationItems(userRole).map { it.route }
    val onMainPage = currentRoute in mainRoutes

    // Temporary task notification state
    var showTaskSuccess by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(60) }
    var isTaskCountdownPaused by remember { mutableStateOf(false) }

    var createdTaskDraft by remember { mutableStateOf<CleaningTaskDraft?>(null) }
    var editingCreatedTask by remember { mutableStateOf(false) }

    // Existing Task Edit states
    var editingTaskId by remember { mutableStateOf<String?>(null) }
    var editingTaskDraft by remember { mutableStateOf<CleaningTaskDraft?>(null) }

    // Preserve the action during the 60-second countdown
    var pendingTaskDraft by remember { mutableStateOf<CleaningTaskDraft?>(null) }
    var pendingTaskId by remember { mutableStateOf<String?>(null) }
    var pendingTaskIsUpdate by remember { mutableStateOf(false) }

    var hygieneRefreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(showTaskSuccess, isTaskCountdownPaused) {
        while (
            showTaskSuccess &&
            !isTaskCountdownPaused &&
            remainingSeconds > 0
        ) {
            delay(1000L)

            if (!isTaskCountdownPaused) {
                remainingSeconds--
            }
        }

        if (showTaskSuccess && remainingSeconds <= 0) {
            showTaskSuccess = false

            val draft = pendingTaskDraft
            val taskId = pendingTaskId
            val isUpdate = pendingTaskIsUpdate

            if (draft != null) {

                if (isUpdate && taskId != null) {

                    // Update existing task
                    cleaningTaskViewModel.updateTask(
                        taskId = taskId,
                        cleaningArea = draft.cleaningArea,
                        taskName = draft.taskName,
                        description = draft.description,
                        assignedTo = draft.assignedStaff,
                        dueDate = draft.dueDate,
                        dueTime = draft.dueTime
                    )

                } else {

                    // Create new task
                    cleaningTaskViewModel.createTask(
                        cleaningArea = draft.cleaningArea,
                        taskName = draft.taskName,
                        description = draft.description,
                        assignedTo = draft.assignedStaff,
                        dueDate = draft.dueDate,
                        dueTime = draft.dueTime,
                        managerId = user.id
                    )
                }
            }

            // Clear pending action
            pendingTaskDraft = null
            pendingTaskId = null
            pendingTaskIsUpdate = false
        }
    }

    LaunchedEffect(
        cleaningTaskViewModel.createSuccess,
        cleaningTaskViewModel.createError
    ) {
        when {
            cleaningTaskViewModel.createSuccess -> {

                messenger.show("Task created successfully.")

                createdTaskDraft = null
                editingCreatedTask = false

                // Return to Manager Cleaning Task List
                if (navController.currentDestination?.route == Routes.ADD_CLEANING_TASK) {
                    navController.popBackStack()
                }

                cleaningTaskViewModel.resetCreateState()
            }

            cleaningTaskViewModel.createError != null -> {

                messenger.show(
                    cleaningTaskViewModel.createError!!
                )

                // Keep the draft so the manager can edit and retry
                editingCreatedTask = true

                if (navController.currentDestination?.route == "CLEANING_TASK") {
                    navController.navigate(Routes.ADD_CLEANING_TASK)
                }

                cleaningTaskViewModel.resetCreateState()
            }
        }
    }

    LaunchedEffect(
        cleaningTaskViewModel.updateSuccess,
        cleaningTaskViewModel.updateError
    ) {
        when {
            cleaningTaskViewModel.updateSuccess -> {

                messenger.show("Task updated successfully.")

                // Clear Update Draft
                createdTaskDraft = null
                editingTaskDraft = null
                editingTaskId = null

                // Return to Task Detail
                if (
                    navController.currentDestination?.route ==
                    Routes.ADD_CLEANING_TASK
                ) {
                    navController.popBackStack()
                }

                cleaningTaskViewModel.resetUpdateState()
            }

            cleaningTaskViewModel.updateError != null -> {

                messenger.show(
                    cleaningTaskViewModel.updateError!!
                )

                // Keep the draft and Task ID for retry
                cleaningTaskViewModel.resetUpdateState()
            }
        }
    }

    CompositionLocalProvider(LocalMessenger provides messenger) {
        Scaffold(
            topBar = {
                if (onMainPage) {
                    TopAppBar(
                        title = {
                            Column {
                                Text(titleFor(currentRoute, userRole), fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (isManager) "Manager workspace" else "Staff workspace",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { navController.navigate(Routes.PROFILE) }) {
                                Icon(Icons.Filled.AccountCircle, contentDescription = "My profile", tint = PrimaryBlue)
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundWhite)
                    )
                }
            },
            bottomBar = {
                if (onMainPage) AppNavigationBar(navController = navController, userRole = userRole)
            },
            snackbarHost = { SnackbarHost(snackbarHost) }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.padding(innerPadding)
            ) {
                // ----- Main pages (bottom bar) -----
                composable("CLEANING_TASK") {
                    if (isManager) {
                        ManagerCleaningTaskListScreen(
                            userId = user.id,
                            viewModel = cleaningTaskViewModel,

                            onAddTask = {
                                editingCreatedTask = false
                                editingTaskId = null
                                editingTaskDraft = null

                                navController.navigate(Routes.ADD_CLEANING_TASK)
                            },

                            onOpenTask = { taskId ->
                                navController.navigate(Routes.cleaningTaskDetail(taskId))
                            },

                            showTaskSuccess = showTaskSuccess, remainingSeconds = remainingSeconds,

                            onEditCreatedTask = {
                                editingCreatedTask = true
                                showTaskSuccess = false
                                remainingSeconds = 60
                                navController.navigate(Routes.ADD_CLEANING_TASK)
                            },

                            onDeleteDialogVisibilityChanged = { isVisible ->
                                isTaskCountdownPaused = isVisible
                            },

                            onDeleteCreatedTask = {
                                showTaskSuccess = false
                                isTaskCountdownPaused = false
                                remainingSeconds = 0

                                createdTaskDraft = null
                                editingCreatedTask = false

                                // Clear pending action
                                pendingTaskDraft = null
                                pendingTaskId = null
                                pendingTaskIsUpdate = false
                            }
                        )
                    } else {
                        StaffCleaningTaskListScreen(
                            userId = user.id,
                            staffId = user.id,
                            onOpenTask = { taskId -> navController.navigate(Routes.cleaningTaskDetail(taskId)) }
                        )
                    }
                }
                composable("FOOD_STORAGE") {
                    FoodStorageScreen(
                        userId = user.id,
                        viewModel = foodStorageViewModel,
                        onAddRecord = {
                            navController.navigate("ADD_FOOD_RECORD")
                        },
                        onEditRecord = { recordId ->
                            navController.navigate("ADD_FOOD_RECORD?recordId=$recordId")
                        },
                        onOpenRecord = { recordId ->
                            navController.navigate("FOOD_STORAGE_DETAIL/$recordId")
                        }
                    )
                }
                composable(
                    route = "ADD_FOOD_RECORD?recordId={recordId}",
                    arguments = listOf(
                        navArgument("recordId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { backStackEntry ->
                    val existingRecordId = backStackEntry.arguments?.getString("recordId")

                    FoodStorageFormScreen(
                        recordId = existingRecordId,
                        viewModel = foodStorageViewModel,
                        onBack = {
                            navController.popBackStack()
                        },
                        onSave = { formData ->
                            scope.launch {
                                try {
                                    val isEditing = existingRecordId != null
                                    val photoUriString = formData.foodPhotoUri

                                    val oldRecord = if (isEditing) {
                                        foodStorageViewModel.getRecord(existingRecordId!!)
                                    } else {
                                        null
                                    }

                                    val oldPhotoPath = oldRecord?.foodPhotoUrl

                                    //Insert new record or reuse existing ID
                                    val recordId = if (isEditing) {
                                        existingRecordId!!
                                    } else {
                                        foodStorageViewModel.insertRecord(
                                            foodName = formData.foodName,
                                            storageLocation = formData.storageLocation,
                                            purchaseDate = formData.purchaseDate,
                                            expiryDate = formData.expiryDate,
                                            remarks = formData.remarks,
                                            foodPhotoUrl = null,
                                            recordedBy = user.id
                                        )
                                    }

                                    //Upload new photo if selected
                                    val newPhotoPath = if (!photoUriString.isNullOrBlank()) {
                                        val photoUri = Uri.parse(photoUriString)

                                        val photoBytes = context.contentResolver
                                            .openInputStream(photoUri)
                                            ?.use { it.readBytes() }
                                            ?: throw Exception("Unable to read selected photo")

                                        val mimeType = context.contentResolver.getType(photoUri)

                                        val extension = MimeTypeMap
                                            .getSingleton()
                                            .getExtensionFromMimeType(mimeType)
                                            ?: "jpg"

                                        foodStorageViewModel.uploadFoodPhoto(
                                            recordId = recordId,
                                            userId = user.id,
                                            photoBytes = photoBytes,
                                            fileExtension = extension
                                        )
                                    } else {
                                        null
                                    }

                                    //Determine the photo path to save
                                    val photoPathToSave = when {
                                        formData.removePhoto -> null
                                        newPhotoPath != null -> newPhotoPath
                                        else -> oldPhotoPath
                                    }

                                    //Update the existing record or save the new photo path
                                    if (isEditing || newPhotoPath != null) {
                                        foodStorageViewModel.updateRecord(
                                            id = recordId,
                                            foodName = formData.foodName,
                                            storageLocation = formData.storageLocation,
                                            purchaseDate = formData.purchaseDate,
                                            expiryDate = formData.expiryDate,
                                            remarks = formData.remarks,
                                            foodPhotoUrl = photoPathToSave
                                        )
                                    }
                                    if (isEditing) {

                                        // Cancel old notifications only if expiry date changed
                                        if (oldRecord?.expiryDate != formData.expiryDate) {
                                            NotificationHelper.cancelFoodStorageNotifications(
                                                context = context,
                                                foodRecordId = recordId
                                            )
                                        }
                                    }

                                    // Check notifications after adding or updating a record
                                    FoodStorageNotificationScheduler.checkNow(
                                        context = context,
                                        userId = user.id,
                                        userRole = user.role
                                    )

                                    //Delete old photo only after database update succeeds
                                    val shouldDeleteOldPhoto =
                                        !oldPhotoPath.isNullOrBlank() &&
                                                oldPhotoPath != photoPathToSave

                                    if (shouldDeleteOldPhoto) {
                                        try {
                                            foodStorageViewModel.deleteFoodPhoto(oldPhotoPath)
                                        } catch (e: Exception) {
                                            messenger.show(
                                                "New photo saved, but old photo deletion failed: ${e.message}"
                                            )
                                        }
                                    }

                                    messenger.show(
                                        if (isEditing) {
                                            "Food record updated successfully."
                                        } else {
                                            "Food record added successfully."
                                        }
                                    )

                                    navController.popBackStack()

                                } catch (e: Exception) {
                                    messenger.show(
                                        "Failed to save food record: ${e.message}"
                                    )
                                }
                            }
                        }
                    )
                }
                composable(
                    route = "FOOD_STORAGE_DETAIL/{recordId}",
                    arguments = listOf(
                        navArgument("recordId") {
                            type = NavType.StringType
                        }
                    )
                ) { backStackEntry ->
                    FoodStorageDetailScreen(
                        recordId = backStackEntry.arguments?.getString("recordId") ?: "",
                        currentUserId = user.id,
                        viewModel = foodStorageViewModel,
                        onBack = {
                            navController.popBackStack()
                        },
                        onEdit = { recordId ->
                            navController.navigate("ADD_FOOD_RECORD?recordId=$recordId")
                        }
                    )
                }

                composable("REPORT_ISSUE") {
                    HygieneReportListScreen(
                        userId = user.id,
                        isManager = isManager,
                        refreshKey = hygieneRefreshKey,
                        onOpenReport = { reportId ->
                            navController.navigate(Routes.hygieneReportDetail(reportId))
                        },
                        onReportIssue = {
                            navController.navigate(Routes.REPORT_ISSUE_FORM)
                        }
                    )
                }

                composable(Routes.REPORT_ISSUE_FORM) {
                    ReportIssueFormScreen(
                        staffId = user.id,
                        onBack = { navController.popBackStack() },
                        onSubmitted = {
                            hygieneRefreshKey++
                            navController.popBackStack()
                        }
                    )
                }

                composable(
                    Routes.HYGIENE_REPORT_DETAIL,
                    arguments = listOf(navArgument("reportId") { type = NavType.StringType })
                ) { entry ->
                    HygieneReportDetailRoute(
                        reportId = entry.arguments?.getString("reportId") ?: "",
                        isManager = isManager,
                        onBack = { navController.popBackStack() },
                        onReportChanged = { hygieneRefreshKey++ }
                    )
                }

                composable("REPORT_GENERATION") { ReportGenerationScreen() }

                composable("STAFF_MANAGEMENT") {
                    StaffManagementScreen(
                        onOpenStaff = { navController.navigate(Routes.staffDetail(it)) },
                        onAddStaff = { navController.navigate(Routes.ADD_STAFF) },
                        onOpenSummary = { navController.navigate(Routes.STAFF_SUMMARY) },
                        onOpenCertificates = { navController.navigate(Routes.MANAGER_CERTS) }
                    )
                }

                composable("VACCINE_CERT") {
                    VaccineCertificateScreen(
                        userId = user.id,
                        onOpenRecord = { navController.navigate(Routes.vaccinationDetail(it)) },
                        onAddRecord = { navController.navigate(Routes.vaccinationForm()) }
                    )
                }

                // ----- Staff and Account Management -----
                composable(
                    Routes.STAFF_DETAIL,
                    arguments = listOf(navArgument("staffId") { type = NavType.StringType })
                ) { entry ->
                    StaffDetailScreen(
                        staffId = entry.arguments?.getString("staffId") ?: "",
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.ADD_STAFF) {
                    AddStaffScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.STAFF_SUMMARY) {
                    StaffTaskSummaryScreen(
                        onBack = { navController.popBackStack() },
                        onOpenStaff = { navController.navigate(Routes.staffDetail(it)) }
                    )
                }

                // ----- Vaccination Record -----
                composable(Routes.MANAGER_CERTS) {
                    ManagerVaccinationListScreen(
                        onBack = { navController.popBackStack() },
                        onOpenRecord = { navController.navigate(Routes.vaccinationDetail(it)) }
                    )
                }
                
                // ----- Cleaning Task Management -----
                composable(Routes.ADD_CLEANING_TASK) {
                    AddCleaningTaskScreen(
                        viewModel = cleaningTaskViewModel,
                        initialDraft = when {
                            editingTaskId != null -> editingTaskDraft
                            editingCreatedTask || showTaskSuccess -> createdTaskDraft
                            else -> null
                        },

                        startInEditMode = editingTaskId != null || editingCreatedTask,
                        isRescheduling = editingTaskId != null,
                        showTaskSuccess = showTaskSuccess,
                        remainingSeconds = remainingSeconds,

                        // Hide notification when user clicks Edit
                        onEditCreatedTask = {
                            editingCreatedTask = true
                            showTaskSuccess = false
                            remainingSeconds = 60
                        },

                        onDeleteDialogVisibilityChanged = { isVisible ->
                            isTaskCountdownPaused = isVisible
                        },

                        onBack = {
                            editingCreatedTask = false

                            if (!showTaskSuccess) {
                                editingTaskId = null
                                editingTaskDraft = null
                            }

                            navController.popBackStack()
                        },

                        onSave = { draft ->

                            // Save draft for countdown
                            createdTaskDraft = draft

                            // Capture the original action
                            pendingTaskDraft = draft
                            pendingTaskId = editingTaskId
                            pendingTaskIsUpdate = editingTaskId != null

                            if (editingTaskId != null) {
                                editingTaskDraft = draft
                                cleaningTaskViewModel.resetUpdateState()
                            } else {
                                cleaningTaskViewModel.resetCreateState()
                            }

                            // Start 60-second countdown
                            remainingSeconds = 60
                            showTaskSuccess = true

                            editingCreatedTask = false
                        },

                        onDeleteCreatedTask = {
                            showTaskSuccess = false
                            remainingSeconds = 0
                            isTaskCountdownPaused = false
                            createdTaskDraft = null
                            editingCreatedTask = false

                            pendingTaskDraft = null
                            pendingTaskId = null
                            pendingTaskIsUpdate = false

                            // Return to Cleaning Task List after deletion
                            navController.popBackStack()
                        }
                    )
                }

                composable(
                    Routes.CLEANING_TASK_DETAIL,
                    arguments = listOf(navArgument("taskId") { type = NavType.StringType })
                ) { entry ->
                    CleaningTaskDetailRoute(
                        taskId = entry.arguments?.getString("taskId") ?: "",
                        isManager = isManager,
                        onBack = { navController.popBackStack() },

                        onReschedule = { task ->

                            editingTaskId = task.id

                            editingTaskDraft = CleaningTaskDraft(
                                cleaningArea = task.cleaningArea,
                                taskName = task.taskName,
                                description = task.description.orEmpty(),
                                assignedStaff = task.assignedTo,

                                dueDate = LocalDate.parse(task.dueDate)
                                    .format(DateTimeFormatter.ofPattern("dd/MM/uuuu")),

                                dueTime = LocalTime.parse(task.dueTime.take(8))
                                    .format(
                                        DateTimeFormatter.ofPattern(
                                            "hh:mm a",
                                            Locale.ENGLISH
                                        )
                                    )
                            )

                            navController.navigate(Routes.ADD_CLEANING_TASK)
                        },

                        onDeleted = {
                            // Refresh Cleaning Task List
                            cleaningTaskViewModel.loadTasks(
                                isManager = isManager,
                                userId = user.id
                            )

                            // Return to Cleaning Task List
                            navController.popBackStack()
                        }
                    )
                }
                
                composable(
                    Routes.VACCINATION_DETAIL,
                    arguments = listOf(navArgument("recordId") { type = NavType.StringType })
                ) { entry ->
                    VaccinationDetailScreen(
                        recordId = entry.arguments?.getString("recordId") ?: "",
                        isManager = isManager,
                        currentUserId = user.id,
                        onBack = { navController.popBackStack() },
                        onRenew = { navController.navigate(Routes.vaccinationForm(it)) },
                        onOpenRecord = { navController.navigate(Routes.vaccinationDetail(it)) }
                    )
                }
                composable(
                    Routes.VACCINATION_FORM,
                    arguments = listOf(navArgument("recordId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    })
                ) { entry ->
                    VaccinationFormScreen(
                        userId = user.id,
                        recordId = entry.arguments?.getString("recordId"),
                        onBack = { navController.popBackStack() }
                    )
                }

                // ----- My profile -----
                composable(Routes.PROFILE) {
                    ProfileScreen(
                        onBack = { navController.popBackStack() },
                        onChangePassword = { navController.navigate(Routes.CHANGE_PASSWORD) },
                        onLogout = onLogout
                    )
                }
                composable(Routes.CHANGE_PASSWORD) {
                    ChangePasswordScreen(
                        user = user,
                        forced = false,
                        onDone = { navController.popBackStack() },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
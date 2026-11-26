package com.example.safebite.nav

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.example.safebite.model.UserProfile
import com.example.safebite.model.UserRole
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
import kotlinx.coroutines.delay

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
    onLogout: () -> Unit
) {
    val userRole = user.toUserRole()
    val isManager = userRole == UserRole.MANAGER
    val startDestination = when (userRole) {
        UserRole.MANAGER -> "STAFF_MANAGEMENT"
        UserRole.STAFF -> "CLEANING_TASK"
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
    var createdTaskDraft by remember { mutableStateOf<CleaningTaskDraft?>(null) }
    var editingCreatedTask by remember { mutableStateOf(false) }
    var hygieneRefreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(showTaskSuccess) {
        while (showTaskSuccess && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        }

        if (showTaskSuccess && remainingSeconds <= 0) {
            // Hide the temporary notification
            showTaskSuccess = false

            // Show success message ONLY after 60 s
            messenger.show("Task created successfully.")

            // Clear temporary task data
            createdTaskDraft = null
            editingCreatedTask = false

            // Automatically return to Manager Cleaning Task List
            if (navController.currentDestination?.route == Routes.ADD_CLEANING_TASK) {
                navController.popBackStack()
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

                            onAddTask = {
                                editingCreatedTask = false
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

                            onDeleteCreatedTask = {
                                showTaskSuccess = false
                                remainingSeconds = 60
                                createdTaskDraft = null
                                editingCreatedTask = false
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
                    FoodStorageFormScreen(
                        recordId = backStackEntry.arguments?.getString("recordId"),
                        onBack = {
                            navController.popBackStack()
                        },
                        onSave = { formData ->
                            navController.popBackStack()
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
                        initialDraft = if (editingCreatedTask || showTaskSuccess) {
                            createdTaskDraft
                        } else {
                            null
                        },

                        showTaskSuccess = showTaskSuccess,
                        remainingSeconds = remainingSeconds,
                        startInEditMode = editingCreatedTask,

                        // Hide notification when user clicks Edit
                        onEditCreatedTask = {
                            editingCreatedTask = true
                            showTaskSuccess = false
                            remainingSeconds = 60
                        },

                        onBack = {
                            editingCreatedTask = false
                            navController.popBackStack()
                        },

                        onSave = { draft ->
                            createdTaskDraft = draft
                            remainingSeconds = 60
                            showTaskSuccess = true
                            editingCreatedTask = false
                        },

                        onDeleteCreatedTask = {
                            showTaskSuccess = false
                            remainingSeconds = 0
                            createdTaskDraft = null
                            editingCreatedTask = false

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
                        onBack = { navController.popBackStack() }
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
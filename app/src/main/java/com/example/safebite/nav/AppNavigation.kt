package com.example.safebite.nav

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.safebite.model.UserRole
import com.example.safebite.ui.screen.CleaningTaskScreen
import com.example.safebite.ui.screen.FoodStorageScreen
import com.example.safebite.ui.screen.ReportGenerationScreen
import com.example.safebite.ui.screen.ReportIssueScreen
import com.example.safebite.ui.screen.StaffManagementScreen
import com.example.safebite.ui.screen.VaccineCertificateScreen

@Composable
fun AppNavigation(
    navController: NavHostController,
    userRole: UserRole
){
    val startDestination = when(userRole){
        UserRole.MANAGER -> "STAFF_MANAGEMENT"
        UserRole.STAFF -> "CLEANING_TASK"
    }
    Scaffold(
        bottomBar = {
            AppNavigationBar(
                navController = navController,
                userRole = userRole
            )
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ){
            composable("CLEANING_TASK") {
                CleaningTaskScreen()
            }

            composable("FOOD_STORAGE") {
                FoodStorageScreen()
            }

            composable("STAFF_MANAGEMENT") {
                StaffManagementScreen()
            }

            composable("VACCINE_CERT"){
                VaccineCertificateScreen()
            }

            composable("REPORT_ISSUE") {
                ReportIssueScreen()
            }

            composable("REPORT_GENERATION"){
                ReportGenerationScreen()
            }
        }
    }
}
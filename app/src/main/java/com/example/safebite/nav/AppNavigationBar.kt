package com.example.safebite.nav

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.safebite.R
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.safebite.model.UserRole
import com.example.safebite.ui.theme.BackgroundWhite
import com.example.safebite.ui.theme.PrimaryBlue
import com.example.safebite.ui.theme.SecondaryBlue
import com.example.safebite.ui.theme.TextSecondary
import kotlin.collections.listOf

@Composable
fun AppNavigationBar(
    navController: NavController,
    userRole: UserRole
){
    //control NavBar based on role
    val navigationItems = getNavigationItems(userRole)

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    NavigationBar(
        containerColor = BackgroundWhite,
        contentColor = PrimaryBlue,
        modifier = Modifier.shadow(
            2.dp,
            spotColor = Color.Black.copy(alpha = 0.08f),
            ambientColor = Color.Black.copy(alpha = 0.05f),
        )
    ) {
        navigationItems.forEach{ item ->
            NavigationBarItem(
                selected = currentRoute == item.route,
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = {
                    Icon(
                        painter = painterResource(id = item.icon),
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(item.label)
                },

                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PrimaryBlue,
                    selectedTextColor = PrimaryBlue,
                    indicatorColor = SecondaryBlue,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                )
            )
        }
    }
}

fun getNavigationItems(
    userRole: UserRole
):List<NavigationItem> {
    return when(userRole){
        UserRole.MANAGER -> listOf(
            NavigationItem(
                "STAFF_MANAGEMENT",
                "Staff",
                R.drawable.groups_24dp_cccccc_fill0_wght400_grad0_opsz24
            ),
            NavigationItem(
                "CLEANING_TASK",
                "Schedule",
                R.drawable.assignment_24dp_cccccc_fill0_wght400_grad0_opsz24
            ),
            NavigationItem(
                "REPORT_ISSUE",
                "Hygiene",
                R.drawable.gpp_maybe_24dp_cccccc_fill0_wght400_grad0_opsz24
            ),
            // Manager opens Certificates from a button on the Staff page
            NavigationItem(
                "REPORT_GENERATION",
                "Report",
                R.drawable.bar_chart_24dp_cccccc_fill0_wght400_grad0_opsz24
            )
        )

        UserRole.STAFF -> listOf(
            NavigationItem(
                "CLEANING_TASK",
                "My Task",
                R.drawable.assignment_24dp_cccccc_fill0_wght400_grad0_opsz24
            ),
            NavigationItem(
                "VACCINE_CERT",
                "Certificate",
                R.drawable.license_24dp_cccccc_fill0_wght400_grad0_opsz24
            ),
            NavigationItem(
                "FOOD_STORAGE",
                "Food",
                R.drawable.food_bank_24dp_cccccc_fill0_wght400_grad0_opsz24
            ),
            NavigationItem(
                "REPORT_ISSUE",
                "Report issue",
                R.drawable.report_24dp_cccccc_fill0_wght400_grad0_opsz24
            )
        )
    }
}

data class NavigationItem(
    val route: String,
    val label: String,
    val icon: Int
)
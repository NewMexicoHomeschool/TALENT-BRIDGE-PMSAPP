package com.example.talentbridge.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.talentbridge.DATA.LOCAL.WorkOrderStatus

@Composable
fun MainAppScaffold(viewModel: LandlordViewModel) {
    val navController = rememberNavController()
    val dashboardState by viewModel.uiState.collectAsState()
    val workOrders by viewModel.allWorkOrders.collectAsState()
    val activeShift by viewModel.activeShift.collectAsState()
    val timeLogs by viewModel.allTimeLogs.collectAsState()

    val navItems = listOf(
        BottomNavItem.Dashboard,
        BottomNavItem.WorkOrders,
        BottomNavItem.Calendar
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // Only show Bottom Bar on the 3 main top-level tabs
    val showBottomBar = navItems.any { it.route == currentDestination?.route }
    val pendingJobsCount = workOrders.count { it.status == WorkOrderStatus.ASSIGNED }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    navItems.forEach { item ->
                        val isSelected = currentDestination?.hierarchy?.any { it.route == item.route } == true

                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                if (item == BottomNavItem.WorkOrders && pendingJobsCount > 0) {
                                    BadgedBox(
                                        badge = { Badge { Text("$pendingJobsCount") } }
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.title
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.title
                                    )
                                }
                            },
                            label = { Text(item.title) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavItem.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // Tab 1: Financial Overview & Properties
            composable(BottomNavItem.Dashboard.route) {
                DashboardScreen(
                    viewModel = viewModel,
                    onPropertyClick = { propertyId ->
                        navController.navigate("property/$propertyId")
                    }
                )
            }

            // Tab 2: Employee Work Orders & Time Clock
            composable(BottomNavItem.WorkOrders.route) {
                WorkOrdersScreen(
                    workOrders = workOrders,
                    activeShift = activeShift,
                    timeLogs = timeLogs,
                    properties = dashboardState.properties,
                    onClockIn = { employeeName, propertyId ->
                        viewModel.clockIn(employeeName, propertyId)
                    },
                    onClockOut = { shift, notes ->
                        viewModel.clockOut(shift, notes)
                    },
                    onAcceptJob = { viewModel.acceptWorkOrder(it) },
                    onSubmitEstimate = { order, cost, notes ->
                        viewModel.submitWorkOrderEstimate(order, cost, notes)
                    },
                    onUpdateStatus = { order, status ->
                        viewModel.updateWorkOrderStatus(order, status)
                    },
                    onPhotoAdded = { order, path ->
                        viewModel.addPhotoToWorkOrder(order, path)
                    }
                )
            }

            // Tab 3: Shared Maintenance Calendar
            composable(BottomNavItem.Calendar.route) {
                MaintenanceCalendarScreen(
                    scheduledOrders = workOrders,
                    properties = dashboardState.properties,
                    onScheduleWorkOrder = { newOrder ->
                        viewModel.saveWorkOrder(newOrder)
                    },
                    onSelectWorkOrder = {
                        // Tapping an agenda item jumps straight to the Work Orders tab
                        navController.navigate(BottomNavItem.WorkOrders.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            // Drill-down: Property Details & Ledger (Bottom bar hides here)
            composable(
                route = "property/{propertyId}",
                arguments = listOf(navArgument("propertyId") { type = NavType.LongType })
            ) { backStackEntry ->
                val propertyId = backStackEntry.arguments?.getLong("propertyId") ?: return@composable
                PropertyDetailScreen(
                    propertyId = propertyId,
                    viewModel = viewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}

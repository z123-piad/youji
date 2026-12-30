package com.youji.fuellog.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.youji.fuellog.ui.components.YoujiBottomBar
import com.youji.fuellog.ui.screens.DetailScreen
import com.youji.fuellog.ui.screens.FormScreen
import com.youji.fuellog.ui.screens.HomeScreen
import com.youji.fuellog.ui.screens.LoginScreen
import com.youji.fuellog.ui.screens.ProfileScreen
import com.youji.fuellog.ui.screens.RecordsScreen
import com.youji.fuellog.ui.screens.StatsScreen
import com.youji.fuellog.ui.theme.YoujiTheme

object Routes {
    const val HOME = "home"
    const val RECORDS = "records"
    const val FORM = "form?recordId={recordId}&pendingId={pendingId}"
    const val DETAIL = "detail/{recordId}"
    const val STATS = "stats"
    const val PROFILE = "profile"

    fun form(recordId: String? = null, pendingId: String? = null): String {
        val params = buildList {
            if (recordId != null) add("recordId=$recordId")
            if (pendingId != null) add("pendingId=$pendingId")
        }
        return if (params.isEmpty()) "form" else "form?" + params.joinToString("&")
    }

    fun detail(recordId: String): String = "detail/$recordId"
}

@Composable
fun YoujiApp(viewModel: AppViewModel, state: AppUiState) {
    val navController = rememberNavController()
    val colors = YoujiTheme.colors
    val mainRoutes = setOf(Routes.HOME, Routes.RECORDS, Routes.STATS, Routes.PROFILE)
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    val isMainRoute = currentRoute in mainRoutes

    // 未登录（含游客未确认）时先展示登录页
    if (!state.authResolved) {
        Box(
            modifier = Modifier.fillMaxSize().padding(top = 240.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            androidx.compose.material3.CircularProgressIndicator(
                color = colors.accent,
                modifier = Modifier.size(28.dp)
            )
        }
        return
    }
    if (state.session == null) {
        LoginScreen(
            onSignIn = { provider, onDone -> viewModel.signIn(provider) { result -> onDone(result.map { }) } },
            onGuest = { viewModel.signInGuest() }
        )
        return
    }

    fun navigateMain(route: String) {
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = colors.bg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (isMainRoute) {
                YoujiBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = ::navigateMain,
                    onAdd = { navController.navigate(Routes.form()) }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    state = state,
                    viewModel = viewModel,
                    onAdd = { navController.navigate(Routes.form()) },
                    onOpenPending = { id -> navController.navigate(Routes.form(pendingId = id)) },
                    onOpenRecords = { navigateMain(Routes.RECORDS) },
                    onOpenDetail = { id -> navController.navigate(Routes.detail(id)) },
                    loadInvoiceBytes = { invoiceId -> viewModel.invoiceBytes(invoiceId) }
                )
            }
            composable(Routes.RECORDS) {
                RecordsScreen(
                    state = state,
                    onAdd = { navController.navigate(Routes.form()) },
                    onOpenDetail = { id -> navController.navigate(Routes.detail(id)) },
                    onEdit = { id -> navController.navigate(Routes.form(id)) },
                    onDelete = { id -> viewModel.deleteRecordSuspend(id) }
                )
            }
            composable(
                route = Routes.FORM,
                arguments = listOf(
                    navArgument("recordId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("pendingId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                val recordId = entry.arguments?.getString("recordId")
                val pendingId = entry.arguments?.getString("pendingId")
                FormScreen(
                    recordId = recordId,
                    pendingInvoiceId = pendingId,
                    state = state,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenProfile = { navigateMain(Routes.PROFILE) },
                    onSaved = { savedId, wasEdit ->
                        if (wasEdit) {
                            navController.popBackStack()
                        } else {
                            navController.popBackStack()
                            navController.navigate(Routes.detail(savedId))
                        }
                    }
                )
            }
            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("recordId") { type = NavType.StringType })
            ) { entry ->
                val recordId = entry.arguments?.getString("recordId").orEmpty()
                DetailScreen(
                    recordId = recordId,
                    state = state,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.form(recordId)) },
                    onDeleted = { navController.popBackStack() }
                )
            }
            composable(Routes.STATS) {
                StatsScreen(
                    state = state,
                    onAdd = { navController.navigate(Routes.form()) }
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    state = state,
                    viewModel = viewModel
                )
            }
        }
    }
}

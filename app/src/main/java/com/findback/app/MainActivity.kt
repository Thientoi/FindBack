package com.findback.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.findback.app.ui.AccountScreen
import com.findback.app.ui.AdminScreen
import com.findback.app.ui.AssistantScreen
import com.findback.app.ui.ConfirmScreen
import com.findback.app.ui.DetailScreen
import com.findback.app.ui.FindBackTheme
import com.findback.app.ui.HomeScreen
import com.findback.app.ui.IntakeScreen
import com.findback.app.ui.LockersScreen
import com.findback.app.ui.LoginScreen
import com.findback.app.ui.ReceiptScreen
import com.findback.app.ui.RegisterScreen
import com.findback.app.ui.ReportFormScreen
import com.findback.app.ui.ReportsScreen
import com.findback.app.ui.SearchScreen
import com.findback.app.ui.SplashScreen
import com.findback.app.ui.StatsScreen
import com.findback.app.ui.StudentHomeScreen
import com.findback.app.ui.StudentSearchScreen
import com.findback.app.ui.VerifyScreen
import com.findback.app.ui.rememberQrScanner

class MainActivity : ComponentActivity() {
    /** Màn cần mở khi người dùng chạm vào thông báo ghép đôi. */
    private var deepLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLink = intent?.getStringExtra(Notifier.EXTRA_ROUTE)
        setContent {
            val vm: AppViewModel = viewModel()
            FindBackTheme(dark = vm.darkMode) {
                var splash by rememberSaveable { mutableStateOf(savedInstanceState == null) }
                AnimatedContent(splash || !vm.ready, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "splash") { s ->
                    if (s) {
                        if (splash) SplashScreen { splash = false }
                        else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else FindBackApp(vm, deepLink) { deepLink = null }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(Notifier.EXTRA_ROUTE)?.let { deepLink = it }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

/** Mỗi vai trò có thanh điều hướng riêng. */
private fun tabsFor(role: Role?): List<Tab> = when (role) {
    Role.STUDENT -> listOf(
        Tab("student_home", "Đồ của tôi", Icons.Outlined.Inventory2),
        Tab("student_search", "Tìm đồ", Icons.Outlined.Search),
        Tab("account", "Tài khoản", Icons.Outlined.AccountCircle)
    )
    Role.ADMIN -> listOf(
        Tab("home", "Hồ sơ", Icons.Outlined.Inventory2),
        Tab("search", "Tra cứu", Icons.Outlined.Search),
        Tab("reports", "Báo mất", Icons.Outlined.Campaign),
        Tab("stats", "Thống kê", Icons.Outlined.BarChart),
        Tab("admin", "Quản trị", Icons.Outlined.AdminPanelSettings)
    )
    else -> listOf(
        Tab("home", "Hồ sơ", Icons.Outlined.Inventory2),
        Tab("search", "Tra cứu", Icons.Outlined.Search),
        Tab("reports", "Báo mất", Icons.Outlined.Campaign),
        Tab("lockers", "Tủ", Icons.Outlined.ViewModule),
        Tab("stats", "Thống kê", Icons.Outlined.BarChart)
    )
}

private fun homeOf(role: Role?) = if (role == Role.STUDENT) "student_home" else "home"

@Composable
private fun FindBackApp(vm: AppViewModel, deepLink: String?, onDeepLinkHandled: () -> Unit) {
    val ctx = LocalContext.current
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val tabs = tabsFor(vm.role)
    val onTab = vm.loggedIn && tabs.any { it.route == route }
    val staffSide = vm.role == Role.STAFF || vm.role == Role.ADMIN
    val matchCount = if (staffSide) vm.suggestions().size else 0

    // đăng xuất ở bất cứ đâu cũng quay về màn đăng nhập
    LaunchedEffect(vm.loggedIn, route) {
        if (!vm.loggedIn && route != null && route != "login" && route != "register") {
            nav.navigate("login") { popUpTo(0) { inclusive = true } }
        }
    }

    // Android 13+ cần xin quyền thông báo để nhân viên biết khi ghép đôi được đồ
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(staffSide) {
        if (staffSide && Build.VERSION.SDK_INT >= 33) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    LaunchedEffect(deepLink, staffSide, route) {
        if (deepLink != null && staffSide && route != null && route != "login") {
            nav.goTab(deepLink); onDeepLinkHandled()
        }
    }

    val scan = rememberQrScanner { id ->
        if (id != null && vm.item(id) != null) nav.navigate("detail/$id")
        else Toast.makeText(ctx, "Không phải tem FindBack hợp lệ", Toast.LENGTH_SHORT).show()
    }
    val afterLogin: (Role) -> Unit = { r -> nav.navigate(homeOf(r)) { popUpTo(0) { inclusive = true } } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (onTab) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = { nav.goTab(t.route) },
                            icon = {
                                if (t.route == "reports" && matchCount > 0) {
                                    BadgedBox(badge = { Badge { Text("$matchCount") } }) { Icon(t.icon, t.label) }
                                } else Icon(t.icon, t.label)
                            },
                            label = { Text(t.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                indicatorColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad).imePadding()) {
            NavHost(nav, startDestination = if (vm.loggedIn) homeOf(vm.role) else "login") {
                composable("login") { LoginScreen(vm, afterLogin) { nav.navigate("register") } }
                composable("register") { RegisterScreen(vm, { nav.popBackStack() }) { afterLogin(Role.STUDENT) } }
                composable("account") {
                    AccountScreen(vm, if (vm.role == Role.STUDENT) null else ({ nav.popBackStack() }))
                }

                // ----- phía sinh viên -----
                composable("student_home") { StudentHomeScreen(vm) { nav.navigate("student_report") } }
                composable("student_search") {
                    StudentSearchScreen(vm) { item -> nav.navigate("student_report?item=${item.id}") }
                }
                composable(
                    "student_report?item={item}",
                    arguments = listOf(navArgument("item") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { b ->
                    ReportFormScreen(vm, { nav.popBackStack() }, {}, student = true, presetItemId = b.arguments?.getString("item"))
                }

                // ----- phía nhân viên & quản trị -----
                composable("home") {
                    HomeScreen(
                        vm, { nav.navigate("detail/$it") }, { nav.navigate("intake") }, { nav.goTab("search") },
                        onScan = scan, onAssistant = { nav.navigate("assistant") }, onReports = { nav.goTab("reports") },
                        onAccount = { nav.navigate("account") },
                        onLockers = if (vm.role == Role.ADMIN) ({ nav.navigate("lockers") }) else null
                    )
                }
                composable("admin") { AdminScreen(vm) }
                composable("search") { SearchScreen(vm) { nav.navigate("detail/$it") } }
                composable("reports") {
                    ReportsScreen(vm, { nav.navigate("verify/$it") }, { nav.navigate("report_new") }, { nav.navigate("detail/$it") })
                }
                composable("report_new") {
                    ReportFormScreen(vm, { nav.popBackStack() }, { id -> nav.navigate("verify/$id") { popUpTo("reports") } })
                }
                composable("assistant") {
                    AssistantScreen(vm, { nav.popBackStack() }) { nav.navigate("detail/$it") }
                }
                composable("lockers") {
                    LockersScreen(vm, { nav.navigate("detail/$it") }, { slot -> nav.navigate("intake?slot=${android.net.Uri.encode(slot)}") })
                }
                composable("stats") {
                    StatsScreen(vm) { nav.navigate("receipt/$it") }
                }
                composable(
                    "intake?slot={slot}",
                    arguments = listOf(navArgument("slot") { type = NavType.StringType; nullable = true; defaultValue = null })
                ) { b ->
                    IntakeScreen(vm, b.arguments?.getString("slot"), { nav.popBackStack() }) { id ->
                        nav.navigate("detail/$id") { popUpTo("intake?slot={slot}") { inclusive = true } }
                    }
                }
                composable("detail/{id}") { b ->
                    val id = b.arguments?.getString("id") ?: ""
                    DetailScreen(vm, id, { nav.popBackStack() }, { nav.navigate("verify/$it") }, { nav.navigate("receipt/$it") })
                }
                composable("verify/{id}") { b ->
                    val id = b.arguments?.getString("id") ?: ""
                    VerifyScreen(vm, id, { nav.popBackStack() }, { nav.navigate("confirm/$it") }, { nav.popBackStack() })
                }
                composable("confirm/{id}") { b ->
                    val id = b.arguments?.getString("id") ?: ""
                    ConfirmScreen(vm, id, { nav.popBackStack() }) {
                        nav.navigate("receipt/$it") { popUpTo("home") }
                    }
                }
                composable("receipt/{id}") { b ->
                    val id = b.arguments?.getString("id") ?: ""
                    ReceiptScreen(vm, id, { nav.popBackStack() }) { nav.popBackStack("home", false) }
                }
            }
        }
    }
}

private fun NavHostController.goTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

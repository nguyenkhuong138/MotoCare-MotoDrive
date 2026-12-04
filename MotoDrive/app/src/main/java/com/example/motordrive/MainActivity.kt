package com.example.motordrive

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.motordrive.data.AuthRepo
import com.example.motordrive.data.LocationService
import com.example.motordrive.data.NotificationHelper
import com.example.motordrive.data.Order
import com.example.motordrive.data.OrderRepo
import com.example.motordrive.data.RemoteConfigRepo
import com.example.motordrive.ui.components.MessageToast
import com.example.motordrive.ui.screens.*
import com.example.motordrive.ui.theme.*

enum class AppTab(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Trang chủ", Icons.Outlined.Home),
    Orders("orders", "Đơn hàng", Icons.AutoMirrored.Outlined.Assignment),
    Income("income", "Thu nhập", Icons.Outlined.AccountBalanceWallet),
    Account("account", "Tài khoản", Icons.Outlined.Person)
}

@Composable
fun MainScaffold(
    onLogout: () -> Unit,
    onRefreshLocation: () -> Unit,
    onRequestLocationPermission: () -> Unit
) {
    MessageToast()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    val context = LocalContext.current

    val newOrders by remember {
        derivedStateOf { OrderRepo.pending.filter { it.id !in OrderRepo.rejected } }
    }
    val activeOrders by remember { derivedStateOf { OrderRepo.active.toList() } }
    val historyOrders by remember { derivedStateOf { OrderRepo.finished.toList() } }

    val openOrder: (Order) -> Unit = { nav.navigate("order/${Uri.encode(it.id)}") }
    val showBottomBar = AppTab.entries.any { it.route == current }

    Scaffold(
        containerColor = Bg,
        bottomBar = {
            if (showBottomBar) {
                BottomBar(current) { tab ->
                    nav.navigate(tab.route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        }
    ) { padding ->
        NavHost(nav, startDestination = AppTab.Home.route, modifier = Modifier.padding(padding)) {
            composable(AppTab.Home.route) {
                HomeScreen(newOrders, openOrder, onRefreshLocation, onRequestLocationPermission)
            }
            composable(AppTab.Orders.route) {
                OrdersScreen(newOrders, activeOrders, historyOrders, openOrder)
            }
            composable(AppTab.Income.route) { IncomeScreen() }
            composable(AppTab.Account.route) { AccountScreen(onLogout) }

            composable(
                "order/{orderId}",
                arguments = listOf(navArgument("orderId") { type = NavType.StringType })
            ) { e ->
                val orderId = Uri.decode(e.arguments?.getString("orderId") ?: "")
                val order = newOrders.find { it.id == orderId }
                    ?: activeOrders.find { it.id == orderId }
                    ?: historyOrders.find { it.id == orderId }
                if (order != null) {
                    val mode = when {
                        newOrders.any { it.id == orderId } -> OrderMode.NEW
                        activeOrders.any { it.id == orderId } -> OrderMode.ACTIVE
                        else -> OrderMode.DONE
                    }
                    OrderDetailScreen(
                        order = order,
                        mode = mode,
                        onBack = { nav.popBackStack() },
                        onReject = {
                            OrderRepo.reject(order.id)
                            Toast.makeText(context, "Đã từ chối đơn", Toast.LENGTH_SHORT).show()
                            nav.popBackStack()
                        },
                        onAccept = { OrderRepo.accept(order.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun BottomBar(currentRoute: String?, onSelect: (AppTab) -> Unit) {
    Surface(color = Color.White, shadowElevation = 8.dp) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(64.dp)) {
            AppTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                val color = if (selected) Blue else TextGray
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable { onSelect(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.width(28.dp).height(3.dp).background(
                            if (selected) Blue else Color.Transparent,
                            RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp)
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    Icon(tab.icon, null, tint = color, modifier = Modifier.size(24.dp))
                    Text(
                        tab.label,
                        color = color,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun MotorDriveApp(
    onRefreshLocation: () -> Unit,
    onRequestLocationPermission: () -> Unit
) {
    var loggedIn by remember { mutableStateOf(AuthRepo.isLoggedIn()) }

    LaunchedEffect(loggedIn) {
        if (loggedIn) {
            AuthRepo.loadProfile {
                OrderRepo.start()
                onRefreshLocation()
            }
        } else {
            OrderRepo.stop()
        }
    }

    if (loggedIn) {
        MainScaffold(
            onLogout = {
                AuthRepo.signOut()
                loggedIn = false
            },
            onRefreshLocation = onRefreshLocation,
            onRequestLocationPermission = onRequestLocationPermission
        )
    } else {
        AuthScreen(onLoginSuccess = { loggedIn = true })
    }
}

class MainActivity : ComponentActivity() {

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            val granted = result.values.any { it }
            OrderRepo.hasLocationPermission = granted
            if (granted) {
                refreshLocation()
            } else {
                Toast.makeText(this, "Bạn cần cấp quyền vị trí (GPS) để bật nhận đơn", Toast.LENGTH_LONG).show()
            }
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        RemoteConfigRepo.init()
        NotificationHelper.init(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        OrderRepo.hasLocationPermission = LocationService.hasPermission(this)
        setContent {
            MotorDriveTheme {
                MotorDriveApp(
                    onRefreshLocation = {
                        if (LocationService.hasPermission(this)) refreshLocation()
                        else requestLocationPermission()
                    },
                    onRequestLocationPermission = { requestLocationPermission() }
                )
            }
        }
    }

    private fun requestLocationPermission() {
        locationPermissionLauncher.launch(LocationService.PERMISSIONS)
    }

    private fun refreshLocation() {
        LocationService.fetchAndSyncLocation(
            ctx = this,
            onSuccess = { _, _, address ->
                Toast.makeText(this, "Đã cập nhật vị trí: $address", Toast.LENGTH_SHORT).show()
            },
            onError = { err ->
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        )
    }
}

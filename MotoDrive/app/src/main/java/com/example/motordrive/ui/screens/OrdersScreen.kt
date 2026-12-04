package com.example.motordrive.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.motordrive.data.AuthRepo
import com.example.motordrive.data.Order
import com.example.motordrive.data.OrderRepo
import com.example.motordrive.domain.OrderLogic
import com.example.motordrive.ui.components.OrderCard
import com.example.motordrive.ui.theme.*

@Composable
fun OrdersScreen(
    newOrders: List<Order>,
    activeOrders: List<Order>,
    historyOrders: List<Order>,
    onOrderClick: (Order) -> Unit
) {
    val canSeeNew = OrderRepo.online &&
        OrderLogic.canGoOnline(AuthRepo.profile.verificationStatus, OrderRepo.hasLocationPermission)
    val tabs = listOf(
        "Đơn mới (${if (canSeeNew) newOrders.size else 0})",
        "Đang làm (${activeOrders.size})",
        "Lịch sử"
    )
    var selected by remember { mutableIntStateOf(0) }
    val list = when (selected) {
        0 -> if (canSeeNew) newOrders else emptyList()
        1 -> activeOrders
        else -> historyOrders
    }

    Column(Modifier.fillMaxSize().background(Bg)) {
        PrimaryTabRow(selectedTabIndex = selected, containerColor = Color.White, contentColor = Blue) {
            tabs.forEachIndexed { i, title ->
                Tab(
                    selected = selected == i,
                    onClick = { selected = i },
                    selectedContentColor = Blue,
                    unselectedContentColor = TextGray,
                    text = { Text(title, fontWeight = FontWeight.SemiBold) }
                )
            }
        }
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    when {
                        selected == 0 && !canSeeNew ->
                            OrderLogic.onlineBlockerReason(AuthRepo.profile.verificationStatus, OrderRepo.hasLocationPermission)
                                ?: "Bạn đang tạm nghỉ. Hãy bật \"Sẵn sàng nhận đơn\" ở Trang chủ để thấy đơn mới."
                        selected == 0 -> "Chưa có yêu cầu mới từ khách hàng MotoCare."
                        selected == 1 -> "Bạn chưa có đơn nào đang thực hiện."
                        else -> "Chưa có đơn hàng trong lịch sử."
                    },
                    color = TextGray,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(list, key = { it.id }) { order ->
                    OrderCard(order) { onOrderClick(order) }
                }
            }
        }
    }
}

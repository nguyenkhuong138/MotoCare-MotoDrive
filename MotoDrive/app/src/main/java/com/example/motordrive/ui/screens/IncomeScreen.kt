package com.example.motordrive.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.motordrive.data.OrderRepo
import com.example.motordrive.data.RemoteConfigRepo
import com.example.motordrive.data.toDong
import com.example.motordrive.domain.OrderLogic
import com.example.motordrive.ui.components.IconBox
import com.example.motordrive.ui.theme.*

@Composable
fun IncomeScreen() {
    var week by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { RemoteConfigRepo.refresh() }
    val feePercent = RemoteConfigRepo.platformFeePercent
    val todayIncome = OrderRepo.todayIncome()
    val todayPlatformFee = OrderLogic.calculatePlatformFee(todayIncome, feePercent)
    val todayNetIncome = OrderLogic.calculateNetTechnicianIncome(todayIncome, feePercent)
    val todayCount = OrderRepo.todayCount()
    val avg = if (todayCount > 0) todayIncome / todayCount else 0
    val change = OrderRepo.changeVsYesterday()
    val chartTotals = if (week) OrderRepo.weekTotals() else OrderRepo.monthWeekTotals()
    val chartLabels = if (week) OrderRepo.weekLabels() else OrderRepo.monthWeekLabels()
    val maxVal = (chartTotals.maxOrNull() ?: 0).coerceAtLeast(1)
    val txs = OrderRepo.transactions()

    LazyColumn(Modifier.fillMaxSize().background(Bg), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Column(
                Modifier.padding(16.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF1B6FE0), Color(0xFF1256C4))))
                    .padding(20.dp)
            ) {
                Text("THU NHẬP HÔM NAY", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, letterSpacing = 1.sp)
                Spacer(Modifier.height(8.dp))
                Text(todayIncome.toDong(), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                if (change != null) {
                    Text(
                        (if (change >= 0) "+" else "") + "$change% so với hôm qua",
                        color = Color.White,
                        fontSize = 12.sp,
                        modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.2f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                HorizontalDivider(Modifier.padding(vertical = 14.dp), color = Color.White.copy(alpha = 0.25f))
                Row {
                    Column(Modifier.weight(1f)) {
                        Text("$todayCount", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Đơn hoàn thành", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(todayPlatformFee.toDong(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Phí nền tảng ($feePercent%)", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(todayNetIncome.toDong(), color = Color(0xFFA7F3D0), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Thực nhận", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                    }
                }
                if (todayCount > 0) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Trung bình: ${avg.toDong()} / đơn",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
            }
        }

        item {
            Row(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp)).background(Color(0xFFE6EAF2)).padding(4.dp)
            ) {
                listOf("Tuần này" to true, "Tháng này" to false).forEach { (label, isWeek) ->
                    val sel = week == isWeek
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                            .background(if (sel) Color.White else Color.Transparent)
                            .clickable { week = isWeek }.padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (sel) Blue else TextGray, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Card(
                Modifier.padding(16.dp).fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (week) "7 ngày gần nhất" else "4 tuần gần nhất", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(chartTotals.sum().toDong(), color = Blue, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier.fillMaxWidth().height(150.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        chartTotals.forEach { t ->
                            val v = (t.toFloat() / maxVal).coerceAtLeast(0.04f)
                            Box(
                                Modifier.weight(1f).fillMaxHeight(v)
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .background(Brush.verticalGradient(listOf(Color(0xFF4A93EE), Blue)))
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        chartLabels.forEach {
                            Text(it, Modifier.weight(1f), color = TextGray, fontSize = 10.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }

        item { Text("Giao dịch gần đây", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), fontSize = 16.sp, fontWeight = FontWeight.Bold) }

        if (txs.isEmpty()) {
            item {
                Text(
                    "Chưa có giao dịch. Khi xác nhận thanh toán hoàn tất đơn, thu nhập sẽ tự cộng vào đây.",
                    color = TextGray,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        items(txs) { t ->
            Column(Modifier.background(Color.White)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBox(Icons.Outlined.AccountBalanceWallet, Blue, BlueLight)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${t.code} • ${t.time}", color = TextGray, fontSize = 12.sp)
                    }
                    Text(t.amount, color = Green, fontWeight = FontWeight.Bold)
                }
                HorizontalDivider(color = Divider)
            }
        }
    }
}

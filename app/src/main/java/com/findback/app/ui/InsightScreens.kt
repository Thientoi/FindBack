package com.findback.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.findback.app.AppViewModel
import com.findback.app.CABINETS
import com.findback.app.HOLD_LIMIT_DAYS
import com.findback.app.PLACES
import com.findback.app.SLOTS_PER_CABINET
import com.findback.app.Status
import com.findback.app.daysSince
import com.findback.app.fmtDate
import com.findback.app.slotLabel
import java.util.Calendar

// ---------- Thống kê ----------
/** Màn hình thống kê theo tháng, tỷ lệ hoàn trả, bản đồ nhiệt điểm nóng và xuất CSV. */
@Composable
fun StatsScreen(vm: AppViewModel, onItem: (String) -> Unit) {
    val ctx = LocalContext.current
    val cal = Calendar.getInstance()
    var offset by rememberSaveable { mutableStateOf(0) }
    val shown = Calendar.getInstance().apply { add(Calendar.MONTH, offset) }
    val y = shown.get(Calendar.YEAR); val mo = shown.get(Calendar.MONTH)
    val s = vm.statsFor(y, mo)
    val history = vm.items.filter { it.status == Status.RETURNED }.sortedByDescending { it.returnedAt }
    val byPlace = PLACES.map { p -> p to vm.items.count { it.foundPlace == p } }.sortedByDescending { it.second }
    val maxPlace = (byPlace.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                ScreenHeader("Thống kê", "Tổng quan hoạt động tiếp nhận")
                Row(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton({ offset-- }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Tháng trước") }
                    Text("Tháng %02d/%d".format(mo + 1, y), style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    IconButton({ if (offset < 0) offset++ }, enabled = offset < 0) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Tháng sau") }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Đã tiếp nhận", s.received, fb.success, Modifier.weight(1f))
                    StatCard("Đang lưu giữ", s.holding, fb.info, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Đang xác minh", s.verifying, Orange, Modifier.weight(1f))
                    StatCard("Đã trao trả", s.returned, fb.success, Modifier.weight(1f))
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Donut(s.rate, "hoàn trả")
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("Tỷ lệ trao trả (lũy kế)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            when {
                                s.received == 0 -> "Chưa có hồ sơ trong tháng này."
                                s.rate >= 50 -> "Tốt – hơn một nửa món đồ đã về với chủ."
                                else -> "Còn nhiều món đang chờ. Hãy nhắc người báo mất liên hệ."
                            }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Tiếp nhận theo tuần", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    BarChart(s.weekly, listOf("Tuần 1", "Tuần 2", "Tuần 3", "Tuần 4"), Modifier.fillMaxWidth().height(140.dp))
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Điểm nóng thất lạc", style = MaterialTheme.typography.titleMedium)
                    Text("Nơi có nhiều đồ bị bỏ quên nhất – cân nhắc đặt biển nhắc.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    CampusHeatmap(byPlace.toMap(), Modifier.fillMaxWidth())
                    byPlace.forEach { (p, n) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(p, Modifier.width(92.dp), style = MaterialTheme.typography.bodySmall)
                            Box(Modifier.weight(1f).height(10.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50))) {
                                Box(Modifier.fillMaxWidth(n.toFloat() / maxPlace).height(10.dp).background(fb.success, RoundedCornerShape(50)))
                            }
                            Text("  $n", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Lịch sử bàn giao", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                androidx.compose.material3.TextButton({ shareText(ctx, vm.csv()) }) {
                    Icon(Icons.Outlined.FileDownload, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Xuất CSV")
                }
            }
        }
        if (history.isEmpty()) item { EmptyState("Chưa có bàn giao", "Các phiếu đã hoàn tất sẽ hiện ở đây.") }
        items(history.size) { i ->
            val it = history[i]
            Card(Modifier.fillMaxWidth().clickable { onItem(it.id) }) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    PhotoThumb(it, 44.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${it.id} · ${it.name}", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        Text("${it.receiverName} (${it.receiverId}) • ${it.returnedAt?.let(::fmtDate)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Tag("${it.matchScore ?: 0}%", fb.success, fb.successSoft)
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: Int, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text("$value", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------- Sơ đồ tủ lưu giữ ----------
/** Màn hình sơ đồ 3 tủ A/B/C (24 ngăn) hiển thị trạng thái lưu giữ và cho phép tiếp nhận nhanh từ ngăn trống. */
@Composable
fun LockersScreen(vm: AppViewModel, onItem: (String) -> Unit, onFreeSlot: (String) -> Unit) {
    val occ = vm.occupiedSlots()
    val total = CABINETS.size * SLOTS_PER_CABINET
    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { ScreenHeader("Sơ đồ tủ", "Còn ${total - occ.size}/$total ngăn trống • chạm ngăn trống để tiếp nhận") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Legend(fb.success, "Đang lưu"); Legend(fb.warn, "Xác minh"); Legend(fb.danger, "Quá hạn"); Legend(MaterialTheme.colorScheme.outline, "Trống")
            }
        }
        items(CABINETS) { c ->
            val used = (1..SLOTS_PER_CABINET).count { occ.containsKey(slotLabel(c, it)) }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Tủ $c", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text("$used/$SLOTS_PER_CABINET", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    (0 until 2).forEach { r ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (1..4).forEach { k ->
                                val n = r * 4 + k
                                val label = slotLabel(c, n)
                                val item = occ[label]
                                val color = when {
                                    item == null -> MaterialTheme.colorScheme.outline
                                    daysSince(item.foundAt) >= HOLD_LIMIT_DAYS -> fb.danger
                                    item.status == Status.VERIFYING -> fb.warn
                                    else -> fb.success
                                }
                                Column(
                                    Modifier.weight(1f).aspectRatio(0.85f)
                                        .background(if (item == null) androidx.compose.ui.graphics.Color.Transparent else color.copy(alpha = 0.14f), MaterialTheme.shapes.medium)
                                        .border(BorderStroke(if (item == null) 1.dp else 1.5.dp, color), MaterialTheme.shapes.medium)
                                        .clickable { if (item != null) onItem(item.id) else onFreeSlot(label) }
                                        .padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                                ) {
                                    if (item != null) {
                                        Icon(categoryIcon(item.category), null, tint = color, modifier = Modifier.size(22.dp))
                                        Text(item.id.substringAfter("-"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
                                    } else {
                                        Text("%02d".format(n), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Trống", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Legend(color: androidx.compose.ui.graphics.Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Dot(color, 10.dp); Spacer(Modifier.width(6.dp)); Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

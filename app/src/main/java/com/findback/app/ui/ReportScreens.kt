package com.findback.app.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.findback.app.AppViewModel
import com.findback.app.Category
import com.findback.app.DAY_MS
import com.findback.app.LostReport
import com.findback.app.PLACES
import com.findback.app.Suggestion
import com.findback.app.fmtDateTime
import com.findback.app.guessCategory

// ---------- Báo mất & ghép đôi ----------
@Composable
fun ReportsScreen(vm: AppViewModel, onVerify: (String) -> Unit, onNew: () -> Unit, onItem: (String) -> Unit) {
    val ctx = LocalContext.current
    val open = vm.openReports()
    val sugs = vm.suggestions()
    val resolved = vm.reports.filter { it.resolvedItemId != null }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { ScreenHeader("Báo mất & ghép đôi", "${open.size} báo mất đang mở • ${sugs.size} gợi ý ghép") }
            item {
                Row(
                    Modifier.fillMaxWidth().background(fb.successSoft, MaterialTheme.shapes.medium).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.AutoAwesome, null, tint = fb.success)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Hệ thống tự so mô tả, loại đồ, nơi mất và thời gian giữa báo mất của sinh viên với các hồ sơ đang lưu giữ.",
                        style = MaterialTheme.typography.bodySmall, color = fb.success
                    )
                }
            }
            if (sugs.isNotEmpty()) {
                item { Label("Gợi ý ghép đôi tự động") }
                items(sugs.take(6), key = { it.report.id + it.item.id }) { s ->
                    SuggestionCard(s, onItem) { vm.startFromSuggestion(s); onVerify(s.item.id) }
                }
            }
            item { Label("Báo mất đang mở") }
            if (open.isEmpty()) item { EmptyState("Không có báo mất nào", "Bấm “Ghi nhận báo mất” khi sinh viên đến trình báo.") }
            items(open, key = { it.id }) { r ->
                ReportRow(r, vm.matchesFor(r).size) {
                    ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + r.phone.filter { it.isDigit() })))
                }
            }
            if (resolved.isNotEmpty()) {
                item { Label("Đã tìm thấy") }
                items(resolved, key = { it.id }) { r ->
                    Card(Modifier.fillMaxWidth().clickable { onItem(r.resolvedItemId!!) }) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CheckCircle, null, tint = fb.success)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${r.id} · ${r.itemName}", style = MaterialTheme.typography.titleMedium)
                                Text("${r.name} đã nhận lại qua hồ sơ ${r.resolvedItemId}", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onNew, modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
            icon = { Icon(Icons.Outlined.Add, null) }, text = { Text("Ghi nhận báo mất") }
        )
    }
}

@Composable
fun SuggestionCard(s: Suggestion, onItem: (String) -> Unit, onVerify: () -> Unit) {
    val color = if (s.score >= 70) fb.success else fb.warn
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // bên trái: người báo mất
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Person, null, Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(s.report.name, style = MaterialTheme.typography.labelLarge, maxLines = 2)
                            Text(s.report.id, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                // giữa: điểm khớp
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(52.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) { Text("${s.score}%", color = color, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                    Icon(Icons.Outlined.Link, null, Modifier.size(16.dp), tint = color)
                }
                // bên phải: hồ sơ đang giữ
                Row(Modifier.weight(1f).clickable { onItem(s.item.id) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(s.item.name, style = MaterialTheme.typography.labelLarge, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                        Text("${s.item.id} · ${s.item.storage.substringBefore(" ·")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    PhotoThumb(s.item, 36.dp)
                }
            }
            s.reasons.forEach { r ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Dot(if (r.startsWith("Nhặt trước")) fb.danger else fb.success, 6.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(r, style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(onClick = onVerify, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
                Text("Xác minh ngay với ${s.report.name.substringAfterLast(" ")}")
            }
        }
    }
}

@Composable
private fun ReportRow(r: LostReport, matches: Int, onCall: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(MaterialTheme.shapes.medium).background(fb.warnSoft), contentAlignment = Alignment.Center) {
                Icon(categoryIcon(r.category), null, tint = fb.warn)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${r.itemName}", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text("${r.id} • ${r.name} • ${r.place} • ${fmtDateTime(r.lostAt)}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Spacer(Modifier.height(6.dp))
                if (matches > 0) Tag("$matches hồ sơ có thể khớp", fb.success, fb.successSoft)
                else Tag("Đang theo dõi – chưa có hồ sơ khớp", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
            }
            IconButton(onCall) { Icon(Icons.Outlined.Call, "Gọi ${r.phone}", tint = fb.success) }
        }
    }
}

// ---------- Ghi nhận báo mất ----------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportFormScreen(
    vm: AppViewModel, onBack: () -> Unit, onVerify: (String) -> Unit,
    student: Boolean = false, presetItemId: String? = null
) {
    val ctx = LocalContext.current
    // sinh viên bấm "Của tôi?" ở một món đồ: điền sẵn tên, loại, nơi; phần mô tả vẫn phải tự viết
    val preset = remember(presetItemId) { vm.item(presetItemId) }
    var name by rememberSaveable { mutableStateOf(if (student) vm.currentUser?.fullName ?: "" else "") }
    var sid by rememberSaveable { mutableStateOf(if (student) vm.currentUser?.studentId ?: "" else "") }
    var phone by rememberSaveable { mutableStateOf("") }
    var itemName by rememberSaveable { mutableStateOf(preset?.name ?: "") }
    var cat by rememberSaveable { mutableStateOf(preset?.category?.name ?: Category.OTHER.name) }
    var catTouched by rememberSaveable { mutableStateOf(preset != null) }
    var desc by rememberSaveable { mutableStateOf("") }
    var place by rememberSaveable { mutableStateOf(preset?.foundPlace ?: PLACES.first()) }
    var daysAgo by rememberSaveable { mutableStateOf(0) }
    var tried by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<List<Suggestion>?>(null) }

    Column(Modifier.fillMaxSize()) {
        if (student) ScreenHeader("Báo mất đồ", "Mô tả càng chi tiết càng dễ tìm lại", onBack)
        else ScreenHeader("Ghi nhận báo mất", "Sinh viên mô tả món đồ đã mất", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (student) {
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Person, null, tint = fb.success)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleMedium)
                            Text(sid, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Field(phone, { phone = it }, "Số điện thoại để liên hệ", placeholder = "09xx", number = true)
            } else {
                Field(name, { name = it }, "Họ tên sinh viên *", placeholder = "Nguyễn Văn A", error = tried && name.isBlank())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field(sid, { sid = it.uppercase() }, "Mã sinh viên *", Modifier.weight(1f), placeholder = "SV-1234", error = tried && sid.isBlank())
                    Field(phone, { phone = it }, "Số điện thoại", Modifier.weight(1f), placeholder = "09xx", number = true)
                }
            }
            Field(itemName, {
                itemName = it
                if (!catTouched) cat = guessCategory(it).name
            }, "Món đồ bị mất *", placeholder = "Ví dụ: Ví da nâu", error = tried && itemName.isBlank())
            Column {
                Label("Loại đồ", Modifier.padding(bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Category.entries.forEach { c ->
                        FilterChip(selected = cat == c.name, onClick = { cat = c.name; catTouched = true }, label = { Text(c.label) },
                            leadingIcon = { Icon(categoryIcon(c), null, Modifier.size(16.dp)) })
                    }
                }
            }
            Field(desc, { desc = it }, "Mô tả chi tiết *", minLines = 3, error = tried && desc.isBlank(),
                placeholder = "Màu sắc, số lượng, dấu hiệu riêng… càng chi tiết càng dễ ghép đúng")
            Column {
                Label("Nơi nghĩ là đã mất", Modifier.padding(bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PLACES.forEach { p -> FilterChip(selected = place == p, onClick = { place = p }, label = { Text(p) }) }
                }
            }
            Column {
                Label("Thời điểm mất", Modifier.padding(bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Hôm nay", 1 to "Hôm qua", 3 to "2–3 ngày trước", 7 to "Khoảng 1 tuần").forEach { (d, l) ->
                        FilterChip(selected = daysAgo == d, onClick = { daysAgo = d }, label = { Text(l) })
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Column(Modifier.padding(20.dp)) {
            PrimaryButton("Lưu & tìm hồ sơ khớp", {
                tried = true
                if (name.isBlank() || sid.isBlank() || itemName.isBlank() || desc.isBlank()) {
                    Toast.makeText(ctx, "Điền đủ các mục có dấu *", Toast.LENGTH_SHORT).show()
                } else {
                    val now = System.currentTimeMillis()
                    result = vm.addReport(
                        LostReport(vm.nextReportId(), name.trim(), sid.trim(), phone.trim(), itemName.trim(),
                            Category.valueOf(cat), desc.trim(), place, now - daysAgo * DAY_MS, now, byStudent = student)
                    )
                }
            }, icon = Icons.Outlined.AutoAwesome)
        }
    }

    if (student) {
        // sinh viên chỉ được biết là "có thể đã tìm thấy", không lộ vị trí hay đặc điểm của hồ sơ
        result?.let { found ->
            AlertDialog(
                onDismissRequest = { result = null; onBack() },
                icon = { Icon(if (found.isEmpty()) Icons.Outlined.CheckCircle else Icons.Outlined.AutoAwesome, null) },
                title = { Text(if (found.isEmpty()) "Đã gửi báo mất" else "Có thể đã tìm thấy đồ của bạn!") },
                text = {
                    Text(
                        if (found.isEmpty()) "Chưa có món nào khớp. Khi điểm tiếp nhận nhận được món đồ phù hợp, trạng thái trong mục “Đồ của tôi” sẽ tự cập nhật."
                        else "Có ${found.size} món đang lưu giữ giống mô tả của bạn. Hãy mang thẻ sinh viên đến Điểm tiếp nhận (Sảnh A) để nhân viên xác minh."
                    )
                },
                confirmButton = { TextButton({ result = null; onBack() }) { Text("Xong") } }
            )
        }
        return
    }
    result?.let { found ->
        AlertDialog(
            onDismissRequest = { result = null; onBack() },
            icon = { Icon(if (found.isEmpty()) Icons.Outlined.CheckCircle else Icons.Outlined.AutoAwesome, null) },
            title = { Text(if (found.isEmpty()) "Đã lưu báo mất" else "Tìm thấy ${found.size} hồ sơ có thể khớp!") },
            text = {
                if (found.isEmpty()) Text("Chưa có hồ sơ nào khớp. Khi bộ phận tiếp nhận được món đồ phù hợp, FindBack sẽ tự gửi thông báo.")
                else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    found.take(3).forEach { s -> Text("• ${s.item.id} ${s.item.name} – khớp ${s.score}% (${s.item.storage})") }
                }
            },
            confirmButton = {
                if (found.isNotEmpty()) TextButton({
                    val best = found.first(); result = null
                    vm.startFromSuggestion(best); onVerify(best.item.id)
                }) { Text("Xác minh ngay") }
                else TextButton({ result = null; onBack() }) { Text("Xong") }
            },
            dismissButton = { if (found.isNotEmpty()) TextButton({ result = null; onBack() }) { Text("Để sau") } }
        )
    }
}

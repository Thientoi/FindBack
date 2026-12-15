package com.findback.app.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.findback.app.AppViewModel
import com.findback.app.Category
import com.findback.app.DAY_MS
import com.findback.app.HOLD_LIMIT_DAYS
import com.findback.app.Item
import com.findback.app.PLACES
import com.findback.app.Status
import com.findback.app.daysSince
import com.findback.app.fmtDateTime
import com.findback.app.fmtHeaderDate
import com.findback.app.normalize

// ---------- Thanh tìm kiếm (hỗ trợ giọng nói) ----------
@Composable
fun SearchBar(query: String, onQuery: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val mic = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(onQuery)
        }
    }
    OutlinedTextField(
        value = query, onValueChange = onQuery, modifier = modifier.fillMaxWidth(), singleLine = true,
        placeholder = { Text(placeholder) }, shape = RoundedCornerShape(14.dp),
        leadingIcon = { Icon(Icons.Outlined.Search, null) },
        trailingIcon = {
            IconButton({
                runCatching {
                    mic.launch(
                        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                        ).putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                    )
                }
            }) { Icon(Icons.Outlined.Mic, "Tìm bằng giọng nói") }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface, unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline
        )
    )
}

/** Tìm kiếm không phân biệt dấu theo mã hồ sơ, tên, loại đồ, nơi nhặt, đặc điểm và vị trí tủ. */
fun matchesQuery(item: Item, q: String): Boolean {
    if (q.isBlank()) return true
    val hay = normalize("${item.id} ${item.name} ${item.category.label} ${item.foundPlace} ${item.features} ${item.storage}")
    return normalize(q).split(" ").filter { it.isNotBlank() }.all { hay.contains(it) }
}

@Composable
fun ItemRow(item: Item, onClick: () -> Unit, showAge: Boolean = true) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PhotoThumb(item, 56.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    "${item.id} • ${item.foundPlace} • ${fmtDateTime(item.foundAt)}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                )
                Spacer(Modifier.height(6.dp))
                StatusTag(item)
            }
            if (showAge && item.status != Status.RETURNED) AgeRing(daysSince(item.foundAt))
        }
    }
}

// ---------- Hồ sơ thất lạc (trang chủ) ----------
@Composable
fun HomeScreen(
    vm: AppViewModel, onItem: (String) -> Unit, onNew: () -> Unit, onSeeAll: () -> Unit,
    onScan: () -> Unit, onAssistant: () -> Unit, onReports: () -> Unit,
    onAccount: () -> Unit = {}, onLockers: (() -> Unit)? = null
) {
    var q by rememberSaveable { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    val sugs = vm.suggestions()
    var filter by rememberSaveable { mutableStateOf("all") }
    val active = vm.active()
    val verifying = active.count { it.status == Status.VERIFYING }
    val fresh = active.filter { daysSince(it.foundAt) < 2 }
    val overdue = vm.overdue()
    val list = active.filter { matchesQuery(it, q) }.filter {
        when (filter) {
            "verify" -> it.status == Status.VERIFYING
            "new" -> daysSince(it.foundAt) < 2
            "late" -> daysSince(it.foundAt) >= HOLD_LIMIT_DAYS
            else -> true
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ScreenHeader("Hồ sơ thất lạc", "${vm.currentUser?.fullName ?: "Điểm tiếp nhận"} • ${fmtHeaderDate(System.currentTimeMillis())}", actions = {
                    IconButton(onScan) { Icon(Icons.Outlined.QrCodeScanner, "Quét tem QR") }
                    IconButton(onAssistant) { Icon(Icons.Outlined.AutoAwesome, "Trợ lý FindBack", tint = MaterialTheme.colorScheme.primary) }
                    Box {
                        IconButton({ menu = true }) { Icon(Icons.Outlined.MoreVert, "Thêm") }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (vm.darkMode) "Giao diện sáng" else "Giao diện tối") },
                                leadingIcon = { Icon(if (vm.darkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode, null) },
                                onClick = { menu = false; vm.toggleDark() }
                            )
                            DropdownMenuItem(
                                text = { Text("Tài khoản của tôi") },
                                leadingIcon = { Icon(Icons.Outlined.AccountCircle, null) },
                                onClick = { menu = false; onAccount() }
                            )
                            if (onLockers != null) DropdownMenuItem(
                                text = { Text("Sơ đồ tủ lưu giữ") },
                                leadingIcon = { Icon(Icons.Outlined.ViewModule, null) },
                                onClick = { menu = false; onLockers() }
                            )
                            DropdownMenuItem(
                                text = { Text("Khôi phục dữ liệu demo") },
                                leadingIcon = { Icon(Icons.Outlined.Restore, null) },
                                onClick = { menu = false; vm.resetDemo() }
                            )
                            DropdownMenuItem(
                                text = { Text("Đăng xuất") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Logout, null) },
                                onClick = { menu = false; vm.logout() }
                            )
                        }
                    }
                })
            }
            item { SearchBar(q, { q = it }, "Tìm đồ, mã hồ sơ...") }
            item {
                Box(
                    Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Green, GreenDark)), RoundedCornerShape(20.dp)).padding(18.dp)
                ) {
                    Column {
                        Text("ĐANG LƯU GIỮ", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("${active.size}", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("món đồ đang chờ chủ", color = Color.White.copy(alpha = 0.9f), modifier = Modifier.padding(bottom = 10.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeroChip("$verifying đang xác minh")
                            HeroChip("${fresh.size} mới")
                            if (overdue.isNotEmpty()) HeroChip("${overdue.size} quá hạn", warn = true)
                        }
                    }
                }
            }
            if (sugs.isNotEmpty()) {
                item {
                    val best = sugs.first()
                    Row(
                        Modifier.fillMaxWidth().background(fb.successSoft, MaterialTheme.shapes.medium)
                            .clickable(onClick = onReports).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Link, null, tint = fb.success)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${sugs.size} gợi ý ghép đôi mới", style = MaterialTheme.typography.labelLarge, color = fb.success)
                            Text("${best.item.id} có thể là đồ của ${best.report.name} (khớp ${best.score}%)",
                                style = MaterialTheme.typography.bodySmall, color = fb.success)
                        }
                        Text("Xem", style = MaterialTheme.typography.labelLarge, color = fb.success)
                    }
                }
            }
            if (overdue.isNotEmpty()) {
                item {
                    Row(
                        Modifier.fillMaxWidth().background(fb.warnSoft, MaterialTheme.shapes.medium)
                            .clickable { filter = "late" }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.WarningAmber, null, tint = fb.warn)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "${overdue.size} hồ sơ đã lưu quá $HOLD_LIMIT_DAYS ngày – cần chuyển Phòng CTSV hoặc thanh lý.",
                            style = MaterialTheme.typography.bodySmall, color = fb.warn
                        )
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val chips = listOf(
                        "all" to "Tất cả ${active.size}", "verify" to "Xác minh $verifying",
                        "new" to "Mới tiếp nhận ${fresh.size}", "late" to "Quá hạn ${overdue.size}"
                    )
                    items(chips) { (k, label) ->
                        FilterChip(
                            selected = filter == k, onClick = { filter = k }, label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${list.size} hồ sơ", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onSeeAll) { Text("Xem tất cả") }
                }
            }
            if (list.isEmpty()) {
                item { EmptyState("Không có hồ sơ phù hợp", "Thử đổi từ khóa hoặc bộ lọc.") }
            }
            items(list, key = { it.id }) { ItemRow(it, { onItem(it.id) }) }
        }
        ExtendedFloatingActionButton(
            onClick = onNew, modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
            icon = { Icon(Icons.Outlined.Add, null) }, text = { Text("Tiếp nhận đồ mới") }
        )
    }
}

@Composable
private fun HeroChip(text: String, warn: Boolean = false) {
    Text(
        text, style = MaterialTheme.typography.labelMedium,
        color = if (warn) Color(0xFFFFE2A3) else Color.White,
        modifier = Modifier.background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
fun EmptyState(title: String, sub: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Outlined.Search, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------- Tra cứu đồ ----------
/** Màn hình tra cứu hồ sơ cho nhân viên và quản trị viên với bộ lọc loại đồ, nơi nhặt, thời gian và trạng thái. */
@Composable
fun SearchScreen(vm: AppViewModel, onItem: (String) -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    var cat by rememberSaveable { mutableStateOf<String?>(null) }
    var place by rememberSaveable { mutableStateOf<String?>(null) }
    var range by rememberSaveable { mutableStateOf(0) } // 0 tất cả, 7, 30
    var includeReturned by rememberSaveable { mutableStateOf(false) }
    val now = System.currentTimeMillis()

    val res = vm.items.filter { includeReturned || it.status != Status.RETURNED }
        .filter { matchesQuery(it, q) }
        .filter { cat == null || it.category.name == cat }
        .filter { place == null || it.foundPlace == place }
        .filter { range == 0 || now - it.foundAt <= range * DAY_MS }

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenHeader("Tra cứu đồ", "Đối chiếu thông tin người báo mất") }
        item { SearchBar(q, { q = it }, "Ví dụ: chìa khóa, sảnh A, móc xanh...") }
        item { Label("Loại đồ") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Category.entries.toList()) { c ->
                    FilterChip(selected = cat == c.name, onClick = { cat = if (cat == c.name) null else c.name }, label = { Text(c.label) },
                        leadingIcon = { Icon(categoryIcon(c), null, Modifier.size(16.dp)) })
                }
            }
        }
        item { Label("Nơi nhặt") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PLACES) { p ->
                    FilterChip(selected = place == p, onClick = { place = if (place == p) null else p }, label = { Text(p) },
                        leadingIcon = { Icon(Icons.Outlined.Place, null, Modifier.size(16.dp)) })
                }
            }
        }
        item { Label("Khoảng thời gian") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(7 to "7 ngày", 30 to "30 ngày", 0 to "Tất cả").forEach { (d, l) ->
                    FilterChip(selected = range == d, onClick = { range = d }, label = { Text(l) },
                        leadingIcon = { Icon(Icons.Outlined.Schedule, null, Modifier.size(16.dp)) })
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Switch(includeReturned, { includeReturned = it })
                Spacer(Modifier.width(8.dp))
                Text("Gồm cả hồ sơ đã trao trả", style = MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            Column {
                Text("${res.size} hồ sơ phù hợp", style = MaterialTheme.typography.titleMedium)
                Text("Kiểm tra đặc điểm trước khi lập yêu cầu.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (res.isEmpty()) item { EmptyState("Không tìm thấy", "Bỏ bớt bộ lọc hoặc đổi từ khóa (không cần gõ dấu).") }
        items(res, key = { it.id }) { ItemRow(it, { onItem(it.id) }) }
    }
}

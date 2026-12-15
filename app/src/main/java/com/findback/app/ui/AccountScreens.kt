package com.findback.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.findback.app.AppViewModel
import com.findback.app.Category
import com.findback.app.Item
import com.findback.app.LostReport
import com.findback.app.Role
import com.findback.app.fmtDate
import com.findback.app.fmtDateTime

private val DEMO_ACCOUNTS = listOf(
    Triple("Quản trị", "admin", "admin123"),
    Triple("Nhân viên", "tiepnhan", "123456"),
    Triple("Sinh viên", "sinhvien", "123456")
)

fun roleIcon(r: Role): ImageVector = when (r) {
    Role.ADMIN -> Icons.Outlined.AdminPanelSettings
    Role.STAFF -> Icons.Outlined.Badge
    Role.STUDENT -> Icons.Outlined.School
}

@Composable
fun Avatar(name: String, size: Int = 44, color: Color = fb.success) {
    val initials = name.trim().split(" ").filter { it.isNotBlank() }.let { p ->
        ((p.firstOrNull()?.take(1) ?: "") + (if (p.size > 1) p.last().take(1) else "")).uppercase()
    }
    Box(Modifier.size(size.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
        Text(initials, color = color, fontWeight = FontWeight.Bold, fontSize = (size * 0.36).sp)
    }
}

// ---------- Đăng nhập ----------
@Composable
fun LoginScreen(vm: AppViewModel, onDone: (Role) -> Unit, onRegister: () -> Unit) {
    var user by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(48.dp))
        Box(
            Modifier.size(64.dp).background(Brush.linearGradient(listOf(Green, GreenDark)), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Outlined.Inventory2, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
        Spacer(Modifier.height(20.dp))
        Text("FindBack", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text("Mỗi món đồ, một lần trở về.", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text("Quản lý đồ thất lạc trong trường học.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Label("Một ứng dụng – ba vai trò")
                RoleLine(Role.STAFF, "Ghi nhận rõ ràng. Xác minh cẩn thận. Trao trả đúng người.")
                RoleLine(Role.STUDENT, "Tự báo mất và theo dõi khi nào đồ được tìm thấy.")
                RoleLine(Role.ADMIN, "Quản lý tài khoản, phân quyền và nhật ký thao tác.")
            }
        }
        Spacer(Modifier.height(20.dp))
        Field(user, { user = it; error = null }, "Tài khoản", placeholder = "Nhập tên đăng nhập", error = error != null)
        Spacer(Modifier.height(14.dp))
        Field(
            pass, { pass = it; error = null }, "Mật khẩu", placeholder = "• • • • • • • •", error = error != null,
            visual = if (show) VisualTransformation.None else PasswordVisualTransformation(),
            trailing = {
                IconButton({ show = !show }) { Icon(if (show) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, "Hiện mật khẩu") }
            }
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp)) }
        Spacer(Modifier.height(18.dp))
        PrimaryButton("Đăng nhập", {
            error = vm.login(user, pass)
            if (error == null) vm.role?.let(onDone)
        })
        Spacer(Modifier.height(14.dp))
        Label("Tài khoản demo")
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DEMO_ACCOUNTS.forEach { (label, u, p) ->
                AssistChip(onClick = { user = u; pass = p; error = null }, label = { Text(label) })
            }
        }
        TextButton(onRegister, Modifier.align(Alignment.CenterHorizontally)) { Text("Sinh viên chưa có tài khoản? Đăng ký") }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun RoleLine(role: Role, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(roleIcon(role), null, Modifier.size(18.dp), tint = fb.success)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(role.label, style = MaterialTheme.typography.labelLarge)
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------- Đăng ký sinh viên ----------
@Composable
fun RegisterScreen(vm: AppViewModel, onBack: () -> Unit, onDone: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var sid by rememberSaveable { mutableStateOf("") }
    var user by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var pass2 by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Đăng ký sinh viên", "Tạo tài khoản để tự báo mất và theo dõi", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Field(name, { name = it }, "Họ tên *", placeholder = "Nguyễn Văn A")
            Field(sid, { sid = it.uppercase() }, "Mã sinh viên *", placeholder = "SV-1234")
            Field(user, { user = it.trim() }, "Tên đăng nhập *", placeholder = "4–20 ký tự, không dấu")
            Field(pass, { pass = it }, "Mật khẩu *", placeholder = "Tối thiểu 6 ký tự", visual = PasswordVisualTransformation())
            Field(pass2, { pass2 = it }, "Nhập lại mật khẩu *", visual = PasswordVisualTransformation(), error = pass2.isNotEmpty() && pass2 != pass)
            Row(Modifier.fillMaxWidth().background(fb.successSoft, MaterialTheme.shapes.medium).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Shield, null, tint = fb.success); Spacer(Modifier.width(10.dp))
                Text("Mật khẩu được băm SHA-256 trước khi lưu vào CSDL, không ai đọc được mật khẩu gốc.",
                    style = MaterialTheme.typography.bodySmall, color = fb.success)
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
        Column(Modifier.padding(20.dp)) {
            PrimaryButton("Tạo tài khoản", {
                error = if (pass != pass2) "Hai mật khẩu chưa khớp." else vm.registerStudent(name, sid, user, pass)
                if (error == null) onDone()
            })
        }
    }
}

// ---------- Tài khoản của tôi ----------
@Composable
fun AccountScreen(vm: AppViewModel, onBack: (() -> Unit)?) {
    val u = vm.currentUser ?: return
    var changing by remember { mutableStateOf(false) }
    var old by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Tài khoản", u.role.label, onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(u.fullName, 56)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(u.fullName, style = MaterialTheme.typography.titleLarge)
                        Text("@${u.username}" + (u.studentId?.let { " • $it" } ?: ""), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Tag(u.role.label, fb.success, fb.successSoft)
                    }
                }
            }
            if (u.role == Role.STUDENT) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniStat("Báo mất đã gửi", vm.myReports().size, Modifier.weight(1f))
                    MiniStat("Đồ đã nhận lại", vm.myReceived().size, Modifier.weight(1f))
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.DarkMode, null); Spacer(Modifier.width(12.dp))
                        Text("Giao diện tối", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        Switch(vm.darkMode, { vm.toggleDark() })
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth().clickable { changing = !changing; msg = null }, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Lock, null); Spacer(Modifier.width(12.dp))
                        Text("Đổi mật khẩu", Modifier.weight(1f).padding(vertical = 12.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                    if (changing) {
                        Field(old, { old = it }, "Mật khẩu hiện tại", visual = PasswordVisualTransformation())
                        Spacer(Modifier.height(10.dp))
                        Field(new, { new = it }, "Mật khẩu mới", visual = PasswordVisualTransformation())
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton("Lưu mật khẩu mới", {
                            val err = vm.changePassword(old, new)
                            msg = if (err == null) true to "Đã đổi mật khẩu." else false to err
                            if (err == null) { old = ""; new = ""; changing = false }
                        })
                    }
                    msg?.let { (ok, t) -> Text(t, color = if (ok) fb.success else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        Column(Modifier.padding(20.dp)) {
            GhostButton("Đăng xuất", vm::logout, danger = true, icon = Icons.AutoMirrored.Outlined.Logout)
        }
    }
}

@Composable
private fun MiniStat(label: String, value: Int, modifier: Modifier) {
    Card(modifier) {
        Column(Modifier.padding(14.dp)) {
            Text("$value", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = fb.success)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---------- Sinh viên: Đồ của tôi ----------
private val STEPS = listOf("Đã gửi", "Đang đối chiếu", "Có thể đã tìm thấy", "Đã nhận lại")

fun reportStep(vm: AppViewModel, r: LostReport): Int = when {
    r.resolvedItemId != null -> 3
    vm.matchesFor(r).isNotEmpty() -> 2
    else -> 1
}

@Composable
fun StudentHomeScreen(vm: AppViewModel, onReport: () -> Unit) {
    val u = vm.currentUser ?: return
    val mine = vm.myReports()
    val found = mine.filter { reportStep(vm, it) == 2 }
    val received = vm.myReceived()
    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { ScreenHeader("Chào, ${u.fullName.substringAfterLast(" ")} 👋", "Mã sinh viên ${u.studentId}") }
            item {
                Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Green, GreenDark)), RoundedCornerShape(20.dp)).padding(18.dp)) {
                    Column {
                        if (found.isNotEmpty()) {
                            Text("TIN VUI", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                            Text("Có thể đã tìm thấy đồ của bạn!", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text("Mang thẻ sinh viên đến Điểm tiếp nhận – Sảnh A (7:30–17:00) và nói mã ${found.first().id}.",
                                color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium)
                        } else {
                            Text("ĐANG THEO DÕI", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text("${mine.count { it.resolvedItemId == null }}", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text("báo mất đang chờ", color = Color.White.copy(alpha = 0.9f), modifier = Modifier.padding(bottom = 10.dp))
                            }
                            Text("FindBack tự so mô tả của bạn với mọi món đồ được nộp về.", color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item { Label("Báo mất của tôi") }
            if (mine.isEmpty()) item { EmptyState("Bạn chưa báo mất món nào", "Bấm “Báo mất đồ” nếu bạn vừa đánh rơi đồ trong trường.") }
            items(mine, key = { it.id }) { r -> MyReportCard(r, reportStep(vm, r)) }
            if (received.isNotEmpty()) {
                item { Label("Đã nhận lại") }
                items(received, key = { it.id }) { item ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CheckCircle, null, tint = fb.success); Spacer(Modifier.width(10.dp))
                            Column {
                                Text(item.name, style = MaterialTheme.typography.titleMedium)
                                Text("Nhận lúc ${item.returnedAt?.let(::fmtDateTime)} • phiếu ${item.id}", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = onReport, modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
            icon = { Icon(Icons.Outlined.Add, null) }, text = { Text("Báo mất đồ") }
        )
    }
}

@Composable
private fun MyReportCard(r: LostReport, step: Int) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(MaterialTheme.shapes.medium).background(if (step >= 2) fb.successSoft else fb.warnSoft), contentAlignment = Alignment.Center) {
                    Icon(categoryIcon(r.category), null, tint = if (step >= 2) fb.success else fb.warn)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.itemName, style = MaterialTheme.typography.titleMedium)
                    Text("${r.id} • ${r.place} • ${fmtDate(r.lostAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // thanh tiến trình 4 bước
            Row(verticalAlignment = Alignment.CenterVertically) {
                STEPS.indices.forEach { i ->
                    val done = i <= step
                    Box(Modifier.size(22.dp).clip(CircleShape).background(if (done) fb.success else MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
                        Text("${i + 1}", color = if (done) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    if (i < STEPS.lastIndex) Box(Modifier.weight(1f).height(3.dp).background(if (i < step) fb.success else MaterialTheme.colorScheme.surfaceVariant))
                }
            }
            Text(
                when (step) {
                    3 -> "Bạn đã nhận lại món đồ qua hồ sơ ${r.resolvedItemId}."
                    2 -> "Có món đồ giống mô tả của bạn. Mang thẻ sinh viên đến điểm tiếp nhận để xác minh."
                    else -> "Đang đối chiếu với các món đồ được nộp về. Bạn sẽ thấy cập nhật tại đây."
                },
                style = MaterialTheme.typography.bodySmall, color = if (step == 2) fb.success else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (step == 2) FontWeight.SemiBold else FontWeight.Normal
            )
            Text(STEPS[step], style = MaterialTheme.typography.labelMedium, color = fb.success)
        }
    }
}

// ---------- Sinh viên: tìm đồ (đã ẩn thông tin nhạy cảm) ----------
@Composable
fun StudentSearchScreen(vm: AppViewModel, onClaim: (Item) -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    var cat by rememberSaveable { mutableStateOf<String?>(null) }
    val list = vm.active().filter { matchesPublic(it, q) }.filter { cat == null || it.category.name == cat }
    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeader("Tìm đồ thất lạc", "${list.size} món đang được lưu giữ") }
        item { SearchBar(q, { q = it }, "Ví dụ: ví, chìa khóa, thư viện…") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Category.entries.toList()) { c ->
                    FilterChip(selected = cat == c.name, onClick = { cat = if (cat == c.name) null else c.name }, label = { Text(c.label) },
                        leadingIcon = { Icon(categoryIcon(c), null, Modifier.size(16.dp)) })
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().background(fb.warnSoft, MaterialTheme.shapes.medium).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Shield, null, tint = fb.warn); Spacer(Modifier.width(10.dp))
                Text("Đặc điểm riêng và vị trí lưu được ẩn để tránh nhận nhầm. Nếu thấy giống đồ của bạn, hãy gửi báo mất kèm mô tả.",
                    style = MaterialTheme.typography.bodySmall, color = fb.warn)
            }
        }
        if (list.isEmpty()) item { EmptyState("Không có món phù hợp", "Thử từ khóa khác hoặc gửi báo mất để được thông báo.") }
        items(list, key = { it.id }) { item ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(MaterialTheme.shapes.medium).background(fb.successSoft), contentAlignment = Alignment.Center) {
                        Icon(categoryIcon(item.category), null, tint = fb.success)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Place, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(" ${item.foundPlace} • nhặt ${fmtDate(item.foundAt)}", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    OutlinedButton({ onClaim(item) }, shape = MaterialTheme.shapes.medium) { Text("Của tôi?") }
                }
            }
        }
    }
}

/** Sinh viên chỉ tìm theo tên, loại và nơi nhặt – không tìm theo đặc điểm ẩn. */
internal fun matchesPublic(item: Item, q: String): Boolean {
    if (q.isBlank()) return true
    val hay = com.findback.app.normalize("${item.name} ${item.category.label} ${item.foundPlace}")
    return com.findback.app.normalize(q).split(" ").filter { it.isNotBlank() }.all { hay.contains(it) }
}

@Composable
fun RoleTag(r: Role) {
    val (c, bg) = when (r) {
        Role.ADMIN -> fb.danger to fb.dangerSoft
        Role.STAFF -> fb.success to fb.successSoft
        Role.STUDENT -> fb.info to MaterialTheme.colorScheme.surfaceVariant
    }
    Tag(r.label, c, bg)
}

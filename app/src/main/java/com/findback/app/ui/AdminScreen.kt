package com.findback.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.findback.app.AppViewModel
import com.findback.app.Role
import com.findback.app.Status
import com.findback.app.User
import com.findback.app.fmtDateTime

@Composable
fun AdminScreen(vm: AppViewModel) {
    val audit by remember { vm.auditLog(80) }.collectAsState(emptyList())
    val byStatus by remember { vm.statusCounts() }.collectAsState(emptyList())
    val byUser by remember { vm.actionsByUser() }.collectAsState(emptyList())
    var tab by rememberSaveable { mutableStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    var tempPass by remember { mutableStateOf<Pair<String, String>?>(null) }
    var who by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ScreenHeader("Quản trị hệ thống", "CSDL Room (SQLite) • ${vm.users.size} tài khoản") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Role.entries.forEach { r ->
                    Card(Modifier.weight(1f)) {
                        Column(Modifier.padding(12.dp)) {
                            Icon(roleIcon(r), null, tint = fb.success, modifier = Modifier.size(20.dp))
                            Text("${vm.users.count { it.role == r }}", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Text(
                                when (r) { Role.ADMIN -> "Quản trị"; Role.STAFF -> "Nhân viên"; Role.STUDENT -> "Sinh viên" },
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Tài khoản", "Nhật ký", "CSDL").forEachIndexed { i, l ->
                    FilterChip(selected = tab == i, onClick = { tab = i }, label = { Text(l) })
                }
            }
        }
        when (tab) {
            0 -> {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Tài khoản & phân quyền", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        TextButton({ adding = true }) {
                            Icon(Icons.Outlined.PersonAdd, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Thêm")
                        }
                    }
                }
                items(vm.users, key = { it.username }) { u ->
                    UserRow(u, isMe = u.username == vm.currentUser?.username,
                        onToggle = { vm.setActive(u.username, it) },
                        onReset = { vm.resetPassword(u.username)?.let { p -> tempPass = u.username to p } })
                }
            }
            1 -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = who == null, onClick = { who = null }, label = { Text("Tất cả") })
                        byUser.take(3).forEach { c -> FilterChip(selected = who == c.label, onClick = { who = c.label }, label = { Text("${c.label} ${c.total}") }) }
                    }
                }
                val shown = audit.filter { who == null || it.username == who }
                if (shown.isEmpty()) item { EmptyState("Chưa có thao tác", "Mọi đăng nhập, tiếp nhận, bàn giao… sẽ được ghi lại ở đây.") }
                items(shown, key = { it.id }) { e ->
                    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium).padding(12.dp)) {
                        Avatar(e.username, 34, if (e.username == "system") fb.warn else fb.success)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(e.action, style = MaterialTheme.typography.labelLarge)
                            if (e.detail.isNotBlank()) Text(e.detail, style = MaterialTheme.typography.bodySmall)
                            Text("${e.username} • ${fmtDateTime(e.time)}", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            else -> {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Storage, null, tint = fb.success); Spacer(Modifier.width(8.dp))
                                Text("Cấu trúc CSDL findback.db", style = MaterialTheme.typography.titleMedium)
                            }
                            listOf(
                                "users" to "tài khoản, vai trò, mật khẩu băm",
                                "items" to "hồ sơ đồ thất lạc",
                                "item_logs" to "nhật ký xử lý (FK → items, xoá theo dây chuyền)",
                                "claims" to "yêu cầu nhận đồ (FK → items)",
                                "lost_reports" to "báo mất của sinh viên",
                                "audit_log" to "nhật ký thao tác của người dùng"
                            ).forEach { (t, d) ->
                                Row {
                                    Text(t, fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(110.dp))
                                    Text(d, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Truy vấn trực tiếp", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "SELECT status, COUNT(*) FROM items\nGROUP BY status",
                                fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)).padding(10.dp)
                            )
                            val max = (byStatus.maxOfOrNull { it.total } ?: 1).coerceAtLeast(1)
                            byStatus.forEach { row ->
                                val label = runCatching { Status.valueOf(row.label).label }.getOrDefault(row.label)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(label, Modifier.width(110.dp), style = MaterialTheme.typography.bodySmall)
                                    Box(Modifier.weight(1f).height(10.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(50))) {
                                        Box(Modifier.fillMaxWidth(row.total.toFloat() / max).height(10.dp).background(fb.success, RoundedCornerShape(50)))
                                    }
                                    Text("  ${row.total}", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "SELECT username, COUNT(*) FROM audit_log\nGROUP BY username ORDER BY 2 DESC",
                                fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)).padding(10.dp)
                            )
                            byUser.forEach { row -> InfoRow(row.label, "${row.total} thao tác") }
                        }
                    }
                }
                item { GhostButton("Khôi phục dữ liệu demo", vm::resetDemo) }
            }
        }
    }

    if (adding) AddUserDialog(vm) { adding = false }
    tempPass?.let { (u, p) ->
        AlertDialog(
            onDismissRequest = { tempPass = null },
            icon = { Icon(Icons.Outlined.Key, null) },
            title = { Text("Mật khẩu tạm của $u") },
            text = { Text("Mật khẩu mới: $p\nHãy đưa cho người dùng và nhắc họ đổi lại sau khi đăng nhập.") },
            confirmButton = { TextButton({ tempPass = null }) { Text("Đã ghi lại") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserRow(u: User, isMe: Boolean, onToggle: (Boolean) -> Unit, onReset: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(u.fullName, 42, if (u.active) fb.success else MaterialTheme.colorScheme.outline)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(u.fullName + if (isMe) " (bạn)" else "", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text("@${u.username}" + (u.studentId?.let { " • $it" } ?: ""), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RoleTag(u.role)
                    if (!u.active) Tag("Đã khóa", fb.danger, fb.dangerSoft)
                }
            }
            if (!isMe) {
                IconButton(onReset) { Icon(Icons.Outlined.Key, "Đặt lại mật khẩu") }
                Switch(u.active, onToggle)
            }
        }
    }
}

@Composable
private fun AddUserDialog(vm: AppViewModel, onClose: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(Role.STAFF) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Thêm tài khoản") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Field(name, { name = it }, "Họ tên")
                Field(user, { user = it.trim() }, "Tên đăng nhập")
                Field(pass, { pass = it }, "Mật khẩu", visual = PasswordVisualTransformation())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Role.STAFF, Role.ADMIN).forEach { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton({
                error = vm.addStaff(name, user, pass, role)
                if (error == null) onClose()
            }) { Text("Tạo") }
        },
        dismissButton = { TextButton(onClose) { Text("Hủy") } }
    )
}

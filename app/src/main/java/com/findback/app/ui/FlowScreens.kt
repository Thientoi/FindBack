package com.findback.app.ui

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.findback.app.AppViewModel
import com.findback.app.Category
import com.findback.app.HOLD_LIMIT_DAYS
import com.findback.app.Item
import com.findback.app.PLACES
import com.findback.app.Status
import com.findback.app.daysSince
import com.findback.app.fmtFull
import com.findback.app.guessCategory
import com.findback.app.matchScore
import java.util.Calendar

// ---------- Tiếp nhận đồ ----------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntakeScreen(vm: AppViewModel, presetSlot: String?, onBack: () -> Unit, onSaved: (String) -> Unit) {
    val ctx = LocalContext.current
    var name by rememberSaveable { mutableStateOf("") }
    var cat by rememberSaveable { mutableStateOf(Category.OTHER.name) }
    var catTouched by rememberSaveable { mutableStateOf(false) }
    var place by rememberSaveable { mutableStateOf(PLACES.first()) }
    var features by rememberSaveable { mutableStateOf("") }
    var slot by rememberSaveable { mutableStateOf(presetSlot ?: "") }
    var photo by rememberSaveable { mutableStateOf<String?>(null) }
    var hoursAgo by rememberSaveable { mutableStateOf(0) }
    var tried by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            photo = uri.toString()
        }
    }
    val category = Category.valueOf(cat)
    val suggested = vm.suggestSlot(category)
    LaunchedEffect(suggested) { if (slot.isBlank()) slot = suggested }
    val dup = if (name.length >= 3) vm.duplicateOf(name, place) else null

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Tiếp nhận đồ", "Ghi thông tin món đồ được bàn giao", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card(Modifier.fillMaxWidth().clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (photo != null) PhotoThumb(Item("", name, category, "", 0, "", "", photo), 64.dp)
                    else Box(Modifier.size(64.dp).background(fb.successSoft, MaterialTheme.shapes.medium), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.AddAPhoto, null, tint = fb.success)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(if (photo == null) "Thêm ảnh món đồ" else "Đã thêm ảnh – chạm để đổi", style = MaterialTheme.typography.titleMedium)
                        Text("Chụp ảnh hoặc chọn từ thư viện", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Field(name, {
                name = it
                if (!catTouched) cat = guessCategory(it).name
            }, "Tên món đồ *", placeholder = "Ví dụ: Chùm chìa khóa", error = tried && name.isBlank())
            if (!catTouched && name.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(16.dp), tint = fb.success)
                    Spacer(Modifier.width(6.dp))
                    Text("Tự nhận diện loại đồ: ${category.label}", style = MaterialTheme.typography.bodySmall, color = fb.success)
                }
            }
            Column {
                Label("Loại đồ *", Modifier.padding(bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Category.entries.forEach { c ->
                        FilterChip(selected = cat == c.name, onClick = { cat = c.name; catTouched = true; slot = vm.suggestSlot(c) },
                            label = { Text(c.label) }, leadingIcon = { Icon(categoryIcon(c), null, Modifier.size(16.dp)) })
                    }
                }
            }
            Column {
                Label("Nơi nhặt được *", Modifier.padding(bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PLACES.forEach { p -> FilterChip(selected = place == p, onClick = { place = p }, label = { Text(p) }) }
                }
            }
            Column {
                Label("Thời gian nhặt được *", Modifier.padding(bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Vừa xong", 1 to "1 giờ trước", 3 to "3 giờ trước", 24 to "Hôm qua").forEach { (h, l) ->
                        FilterChip(selected = hoursAgo == h, onClick = { hoursAgo = h }, label = { Text(l) })
                    }
                }
            }
            Field(
                features, { features = it }, "Đặc điểm nhận dạng (ẩn với người nhận)", minLines = 3,
                placeholder = "Màu sắc, số lượng, dấu hiệu riêng… dùng để đối chiếu khi xác minh"
            )
            if (dup != null) {
                Row(Modifier.fillMaxWidth().background(fb.warnSoft, MaterialTheme.shapes.medium).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.ContentCopy, null, tint = fb.warn)
                    Spacer(Modifier.width(10.dp))
                    Text("Có thể trùng hồ sơ ${dup.id} (${dup.name} – ${dup.foundPlace}). Kiểm tra trước khi lưu.", style = MaterialTheme.typography.bodySmall, color = fb.warn)
                }
            }
            Column {
                Label("Vị trí lưu giữ *", Modifier.padding(bottom = 6.dp))
                val free = vm.freeSlots()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val shown = (listOf(suggested) + free.filter { it != suggested }.take(5)).filter { it != "Hết ngăn" }.distinct()
                    val all = if (slot.isNotBlank() && slot !in shown) listOf(slot) + shown else shown
                    all.forEach { s ->
                        FilterChip(
                            selected = slot == s, onClick = { slot = s },
                            label = { Text(if (s == suggested) "$s ★" else s) },
                            leadingIcon = { Icon(Icons.Outlined.Place, null, Modifier.size(16.dp)) }
                        )
                    }
                }
                Text("★ Gợi ý: ngăn trống gần các món cùng loại. Xem sơ đồ ở tab Tủ.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(4.dp))
        }
        Column(Modifier.padding(20.dp)) {
            PrimaryButton("Lưu hồ sơ", {
                tried = true
                if (name.isBlank() || slot.isBlank() || slot == "Hết ngăn") {
                    Toast.makeText(ctx, "Nhập tên món đồ và chọn vị trí lưu giữ", Toast.LENGTH_SHORT).show()
                } else {
                    val id = vm.nextId()
                    val found = System.currentTimeMillis() - hoursAgo * 3_600_000L
                    vm.addItem(
                        Item(
                            id, name.trim(), category, place, found, slot,
                            features.trim().ifBlank { "Chưa ghi đặc điểm." }, photo,
                            log = listOf(com.findback.app.LogEntry(System.currentTimeMillis(), "Tiếp nhận tại $place, lưu ở $slot"))
                        )
                    )
                    onSaved(id)
                }
            })
        }
    }
}

// ---------- Chi tiết hồ sơ ----------
@Composable
fun DetailScreen(vm: AppViewModel, id: String, onBack: () -> Unit, onVerify: (String) -> Unit, onReceipt: (String) -> Unit) {
    val ctx = LocalContext.current
    val item = vm.item(id)
    if (item == null) { ScreenHeader("Không tìm thấy hồ sơ", onBack = onBack); return }
    var editing by remember { mutableStateOf(false) }
    val days = daysSince(item.foundAt)

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Chi tiết hồ sơ", "${item.id} • Tiếp nhận ngày ${com.findback.app.fmtDate(item.foundAt)}", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.fillMaxWidth().height(180.dp)) {
                PhotoThumb(item, 180.dp, Modifier.fillMaxWidth())
                Tag(item.category.label.uppercase() + if (item.photoUri == null) " • MINH HỌA" else "", Color.White, Color.Black.copy(alpha = 0.45f), Modifier.align(Alignment.BottomStart).padding(10.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(4.dp)); StatusTag(item)
                }
                if (item.status != Status.RETURNED) AgeRing(days)
            }
            if (item.status != Status.RETURNED && days >= HOLD_LIMIT_DAYS) {
                Row(Modifier.fillMaxWidth().background(fb.dangerSoft, MaterialTheme.shapes.medium).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Gavel, null, tint = fb.danger); Spacer(Modifier.width(10.dp))
                    Text("Đã lưu $days ngày, quá thời hạn $HOLD_LIMIT_DAYS ngày. Cần chuyển Phòng CTSV hoặc thanh lý theo quy định.", style = MaterialTheme.typography.bodySmall, color = fb.danger)
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Thông tin tiếp nhận", style = MaterialTheme.typography.titleMedium)
                    InfoRow("Nơi nhặt", item.foundPlace)
                    InfoRow("Thời gian", fmtFull(item.foundAt))
                    InfoRow("Lưu giữ tại", item.storage)
                    if (item.status == Status.RETURNED) {
                        InfoRow("Người nhận", "${item.receiverName} (${item.receiverId})")
                        InfoRow("Trả lúc", item.returnedAt?.let(::fmtFull) ?: "")
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Đặc điểm món đồ", style = MaterialTheme.typography.titleMedium)
                    Text(item.features, style = MaterialTheme.typography.bodyMedium)
                    Text("Chỉ nhân viên có quyền xem. Không đọc cho người nhận.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Nhật ký xử lý", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    item.log.sortedBy { it.time }.forEachIndexed { i, e ->
                        Row {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Dot(if (i == item.log.lastIndex) fb.success else MaterialTheme.colorScheme.outline)
                                if (i != item.log.lastIndex) Box(Modifier.width(2.dp).height(34.dp).background(MaterialTheme.colorScheme.outline))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(e.text, style = MaterialTheme.typography.bodyMedium)
                                Text(fmtFull(e.time) + if (e.actor.isNotBlank() && e.actor != "system") " • ${e.actor}" else "",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Label("Tem nhãn dán lên món đồ • quét để mở hồ sơ")
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QrCode(qrPayload(item.id), Modifier.size(96.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("FINDBACK", color = Green, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                            Text(item.id, color = Color(0xFF14211C), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                            Text("${item.name} • ${item.storage}", color = Color(0xFF5A6B64), style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            Spacer(Modifier.height(6.dp))
                            Barcode(item.id, Modifier.fillMaxWidth().height(26.dp))
                        }
                    }
                    TextButton({ shareText(ctx, "Tem nhãn FindBack ${item.id}: ${item.name} – ${item.storage}") }) { Text("Chia sẻ thông tin tem") }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (item.status) {
                Status.RETURNED -> PrimaryButton("Xem phiếu bàn giao", { onReceipt(item.id) }, icon = Icons.Outlined.CheckCircle)
                else -> {
                    PrimaryButton("Tạo yêu cầu nhận đồ", { vm.openClaim(item.id); onVerify(item.id) })
                    GhostButton("Chỉnh sửa hồ sơ", { editing = true }, icon = Icons.Outlined.Edit)
                }
            }
        }
    }
    if (editing) EditDialog(item, vm) { editing = false }
}

@Composable
private fun EditDialog(item: Item, vm: AppViewModel, onClose: () -> Unit) {
    var name by remember { mutableStateOf(item.name) }
    var feat by remember { mutableStateOf(item.features) }
    AlertDialog(
        onDismissRequest = onClose, title = { Text("Chỉnh sửa hồ sơ ${item.id}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Field(name, { name = it }, "Tên món đồ")
                Field(feat, { feat = it }, "Đặc điểm", minLines = 3)
            }
        },
        confirmButton = {
            TextButton({
                vm.editItem(item, name, feat)
                onClose()
            }) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClose) { Text("Hủy") } }
    )
}

@Composable
fun InfoRow(k: String, v: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(k, Modifier.width(110.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(v, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

fun shareText(ctx: android.content.Context, text: String) {
    ctx.startActivity(
        Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Chia sẻ")
    )
}

// ---------- Xác minh người nhận ----------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VerifyScreen(vm: AppViewModel, id: String, onBack: () -> Unit, onAccept: (String) -> Unit, onRejected: () -> Unit) {
    val item = vm.item(id)
    if (item == null) { ScreenHeader("Không tìm thấy hồ sơ", onBack = onBack); return }
    val haptic = LocalHapticFeedback.current
    val pre = remember(id) { vm.takePrefill(id) }
    var name by rememberSaveable { mutableStateOf(pre?.name ?: "") }
    var sid by rememberSaveable { mutableStateOf(pre?.sid ?: "") }
    var said by rememberSaveable { mutableStateOf(pre?.said ?: "") }
    var place by rememberSaveable { mutableStateOf(pre?.place ?: "") }
    var checked by rememberSaveable { mutableStateOf(false) }
    var rejecting by remember { mutableStateOf(false) }

    val m = remember(said, place, item.features) { matchScore(item, said, place) }
    val prior = if (sid.length >= 3) vm.claimsOf(sid) else emptyList()
    val priorRejects = prior.count { !it.accepted }
    val canAccept = name.isNotBlank() && sid.isNotBlank() && checked && m.score >= 40

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Xác minh người nhận", "Yêu cầu YC-${id.substringAfter("-")} • Hồ sơ $id", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth().background(fb.warnSoft, MaterialTheme.shapes.medium).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Tag("ĐANG CHỜ XÁC MINH", fb.warn, Color.White.copy(alpha = 0.6f))
                    Spacer(Modifier.height(6.dp))
                    Text("Chưa bàn giao khi chưa đủ căn cứ.", style = MaterialTheme.typography.bodyMedium, color = fb.warn, fontWeight = FontWeight.Medium)
                }
                PhotoThumb(item, 48.dp)
            }
            if (pre != null) {
                Row(Modifier.fillMaxWidth().background(fb.successSoft, MaterialTheme.shapes.medium).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AutoAwesome, null, tint = fb.success); Spacer(Modifier.width(10.dp))
                    Text("Điền sẵn từ báo mất ${pre.reportId}. Vẫn cần kiểm tra thẻ sinh viên trước khi trao.", style = MaterialTheme.typography.bodySmall, color = fb.success)
                }
            }
            Field(name, { name = it }, "Họ tên người nhận *", placeholder = "Nguyễn Minh An")
            Field(sid, { sid = it.uppercase() }, "Mã sinh viên *", placeholder = "SV-DEMO-01")
            if (priorRejects >= 1) {
                Row(Modifier.fillMaxWidth().background(fb.dangerSoft, MaterialTheme.shapes.medium).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.WarningAmber, null, tint = fb.danger); Spacer(Modifier.width(10.dp))
                    Text("Cảnh báo: MSSV này từng bị từ chối $priorRejects yêu cầu (gần nhất: ${prior.first { !it.accepted }.itemId}). Xác minh kỹ hơn, có thể yêu cầu giấy tờ.", style = MaterialTheme.typography.bodySmall, color = fb.danger)
                }
            }
            Label("Thông tin đối chiếu")
            Text("Hỏi người nhận mô tả món đồ, không đọc gợi ý. Nhập đúng lời họ nói.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Field(said, { said = it }, "Người nhận mô tả đặc điểm", minLines = 3, placeholder = "Ví dụ: có 3 chìa, móc khóa xanh, một chìa có chấm sơn đỏ")
            Column {
                Label("Người nhận báo mất ở đâu?", Modifier.padding(bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PLACES.forEach { p -> FilterChip(selected = place == p, onClick = { place = if (place == p) "" else p }, label = { Text(p) }) }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Gauge(m.score)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(m.level, style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (said.isBlank()) "Nhập mô tả để tính điểm khớp." else
                                "Đặc điểm ${m.featureScore}/70 • Nơi mất ${if (m.placeOk) "30" else "0"}/30",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (m.matched.isNotEmpty()) {
                            Text("Từ khớp: ${m.matched.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = fb.success)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().clickable { checked = !checked }, verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked, { checked = it })
                Text("Đã đối chiếu đặc điểm riêng", style = MaterialTheme.typography.bodyMedium)
            }
            Text("Chỉ nhân viên có quyền xem bằng chứng. Đặc điểm gốc của hồ sơ được ẩn ở màn này.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("Chấp nhận · Tiếp tục bàn giao", {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                vm.pendingName = name.trim(); vm.pendingSid = sid.trim(); vm.pendingScore = m.score
                vm.pendingReportId = pre?.reportId
                onAccept(id)
            }, enabled = canAccept)
            if (!canAccept && (name.isNotBlank() || said.isNotBlank())) {
                Text(
                    when {
                        m.score < 40 -> "Điểm khớp dưới 40% – chưa đủ căn cứ để bàn giao."
                        !checked -> "Cần tích “Đã đối chiếu đặc điểm riêng”."
                        else -> "Nhập đủ họ tên và mã sinh viên."
                    }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            GhostButton("Từ chối yêu cầu", { rejecting = true }, danger = true)
        }
    }
    if (rejecting) {
        val reasons = listOf("Mô tả không khớp", "Không có giấy tờ chứng minh", "Nghi ngờ gian lận", "Người nhận rút yêu cầu")
        AlertDialog(
            onDismissRequest = { rejecting = false }, title = { Text("Từ chối yêu cầu") },
            text = {
                Column {
                    Text("Chọn lý do, hồ sơ sẽ quay lại trạng thái đang lưu giữ.", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    reasons.forEach { r ->
                        TextButton({
                            vm.reject(id, name.trim(), sid.trim(), r, m.score); rejecting = false; onRejected()
                        }, Modifier.fillMaxWidth()) { Text(r, Modifier.fillMaxWidth()) }
                    }
                }
            },
            confirmButton = {}, dismissButton = { TextButton({ rejecting = false }) { Text("Hủy") } }
        )
    }
}

// ---------- Xác nhận bàn giao ----------
@Composable
fun ConfirmScreen(vm: AppViewModel, id: String, onBack: () -> Unit, onDone: (String) -> Unit) {
    val item = vm.item(id)
    if (item == null) { ScreenHeader("Không tìm thấy hồ sơ", onBack = onBack); return }
    val haptic = LocalHapticFeedback.current
    val strokes = remember { mutableStateListOf<List<androidx.compose.ui.geometry.Offset>>() }
    var agree by rememberSaveable { mutableStateOf(false) }
    val now = remember { System.currentTimeMillis() }
    val ready = agree && strokes.isNotEmpty()

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Xác nhận bàn giao", "Kiểm tra thông tin trước khi hoàn tất", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Tag("Đã xác minh • khớp ${vm.pendingScore}%", fb.success, fb.successSoft)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PhotoThumb(item, 52.dp); Spacer(Modifier.width(12.dp))
                        Column {
                            Text(item.name, style = MaterialTheme.typography.titleMedium)
                            Text("${item.id} · ${item.storage}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    InfoRow("Người nhận", vm.pendingName)
                    InfoRow("Mã sinh viên", vm.pendingSid)
                    InfoRow("Thời gian bàn giao", fmtFull(now))
                }
            }
            Label("Chữ ký người nhận")
            SignaturePad(strokes, Modifier.fillMaxWidth().height(160.dp))
            Row {
                TextButton({ strokes.clear() }) { Text("Xóa chữ ký") }
            }
            Text("Sau khi xác nhận, hồ sơ chuyển sang “Đã trao trả” và được lưu vào lịch sử.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth().clickable { agree = !agree }, verticalAlignment = Alignment.Top) {
                Checkbox(agree, { agree = it })
                Text("Tôi đã giao đúng món đồ và người nhận đã kiểm tra, xác nhận nhận đủ.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp))
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton("Hoàn tất bàn giao", {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                vm.complete(id, vm.pendingName, vm.pendingSid, vm.pendingScore, strokes.toList())
                onDone(id)
            }, enabled = ready, icon = Icons.Outlined.CheckCircle)
            Text(if (ready) "Phiếu bàn giao sẽ được lưu tự động." else "Cần chữ ký và xác nhận để hoàn tất.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

// ---------- Phiếu bàn giao ----------
@Composable
fun ReceiptScreen(vm: AppViewModel, id: String, onBack: () -> Unit, onHome: () -> Unit) {
    val ctx = LocalContext.current
    val item = vm.item(id)
    if (item == null) { ScreenHeader("Không tìm thấy phiếu", onBack = onBack); return }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Phiếu bàn giao", "Đã lưu vào lịch sử", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.CheckCircle, null, Modifier.size(56.dp), tint = fb.success)
                Text("Trao trả thành công", style = MaterialTheme.typography.titleLarge)
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Label("FINDBACK / PHIẾU BÀN GIAO")
                    InfoRow("Mã hồ sơ", item.id)
                    InfoRow("Món đồ", item.name)
                    InfoRow("Người nhận", item.receiverName ?: "")
                    InfoRow("Mã sinh viên", item.receiverId ?: "")
                    InfoRow("Thời gian", item.returnedAt?.let(::fmtFull) ?: "")
                    InfoRow("Điểm khớp", "${item.matchScore ?: 0}%")
                    Label("Chữ ký người nhận")
                    Box(Modifier.fillMaxWidth().height(90.dp).background(Color.White, MaterialTheme.shapes.medium), contentAlignment = Alignment.Center) {
                        SignatureImage(item.signaturePath, Modifier.fillMaxSize().padding(6.dp))
                    }
                    Row(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(8.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        QrCode(qrPayload(item.id), Modifier.size(64.dp))
                        Spacer(Modifier.width(12.dp))
                        Barcode(item.id, Modifier.weight(1f).height(44.dp))
                    }
                }
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("Xem phiếu PDF", {
                runCatching { openOrSharePdf(ctx, exportReceiptPdf(ctx, item), share = false) }
                    .onFailure { Toast.makeText(ctx, "Không tạo được PDF: ${it.message}", Toast.LENGTH_SHORT).show() }
            }, icon = Icons.Outlined.PictureAsPdf)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Gửi PDF", {
                    runCatching { openOrSharePdf(ctx, exportReceiptPdf(ctx, item), share = true) }
                }, Modifier.weight(1f), icon = Icons.Outlined.Share)
                GhostButton("Danh sách", onHome, Modifier.weight(1f), icon = Icons.Outlined.Inventory2)
            }
        }
    }
}

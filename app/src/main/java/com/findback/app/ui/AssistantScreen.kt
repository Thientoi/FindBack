package com.findback.app.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.findback.app.AppViewModel
import com.findback.app.HOLD_LIMIT_DAYS
import com.findback.app.Status
import com.findback.app.daysSince
import com.findback.app.fmtDate
import com.findback.app.normalize
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

data class ChatMsg(val fromUser: Boolean, val text: String, val itemIds: List<String> = emptyList())

private val QUICK = listOf(
    "Có bao nhiêu đồ đang giữ?", "Món nào quá hạn?", "Tủ nào còn trống?",
    "Có ai nhặt được ví ở căng tin không?", "Gợi ý ghép đôi", "Tháng này trả được bao nhiêu?"
)

private val FILLER = setOf(
    "co", "ai", "nhat", "duoc", "khong", "tim", "giup", "minh", "toi", "o", "cai", "mot", "nao", "dang", "bi", "mat",
    "do", "cua", "va", "la", "nhu", "the", "em", "anh", "chi", "voi", "cho", "hay", "xem", "khoang", "luc", "tai", "ban"
)

/**
 * Trợ lý trả lời câu hỏi tiếng Việt tự nhiên ngay trên máy (không cần mạng):
 * nhận diện ý định bằng từ khoá đã bỏ dấu, rồi truy vấn dữ liệu hồ sơ thật.
 */
fun answer(vm: AppViewModel, q: String): ChatMsg {
    val n = normalize(q)
    val active = vm.active()

    Regex("fb\\s*-?\\s*(\\d{1,4})").find(n)?.let { m ->
        val id = "FB-%03d".format(m.groupValues[1].toInt())
        val it = vm.item(id) ?: return ChatMsg(false, "Không có hồ sơ $id trong hệ thống.")
        val extra = when (it.status) {
            Status.RETURNED -> "đã trao cho ${it.receiverName} (${it.receiverId}) ngày ${it.returnedAt?.let(::fmtDate)}."
            else -> "đang ở ${it.storage}, đã lưu ${daysSince(it.foundAt)} ngày."
        }
        return ChatMsg(false, "$id – ${it.name} (${it.status.label.lowercase()}): $extra", listOf(id))
    }
    Regex("sv-[a-z0-9-]+").find(n)?.let { m ->
        val sid = m.value.uppercase()
        val cl = vm.claimsOf(sid); val rp = vm.reports.filter { it.studentId.equals(sid, true) }
        if (cl.isEmpty() && rp.isEmpty()) return ChatMsg(false, "Chưa có lịch sử nào của $sid.")
        val ok = cl.count { it.accepted }; val no = cl.size - ok
        return ChatMsg(false, "$sid: ${rp.size} báo mất, $ok lần nhận đồ thành công, $no lần bị từ chối." +
            if (no >= 1) " ⚠️ Nên xác minh kỹ." else "", cl.map { it.itemId }.distinct().take(3))
    }
    if ("qua han" in n || "thanh ly" in n) {
        val od = vm.overdue()
        return if (od.isEmpty()) ChatMsg(false, "Không có món nào lưu quá $HOLD_LIMIT_DAYS ngày. 👍")
        else ChatMsg(false, "${od.size} món đã quá $HOLD_LIMIT_DAYS ngày, cần chuyển Phòng CTSV hoặc thanh lý:", od.map { it.id })
    }
    if (("trong" in n || "con cho" in n) && ("tu" in n || "ngan" in n)) {
        val free = vm.freeSlots()
        val byCab = free.groupBy { it.substringAfter("Tủ ").substringBefore(" ") }.map { "Tủ ${it.key}: ${it.value.size}" }
        return ChatMsg(false, "Còn ${free.size} ngăn trống (${byCab.joinToString(", ")}). Ngăn gợi ý tiếp theo: ${free.firstOrNull() ?: "hết chỗ"}.")
    }
    if ("ghep" in n || "khop" in n || "bao mat" in n) {
        val s = vm.suggestions()
        return if (s.isEmpty()) ChatMsg(false, "Hiện chưa có báo mất nào khớp với đồ đang giữ.")
        else ChatMsg(false, "Có ${s.size} gợi ý ghép đôi. Cao nhất: ${s[0].report.name} (${s[0].report.id}) ↔ ${s[0].item.id} ${s[0].item.name}, khớp ${s[0].score}%.",
            s.map { it.item.id }.distinct().take(3))
    }
    if ("thong ke" in n || "thang nay" in n || "ty le" in n || "tra duoc" in n) {
        val c = Calendar.getInstance()
        val st = vm.statsFor(c.get(Calendar.YEAR), c.get(Calendar.MONTH))
        return ChatMsg(false, "Tháng ${c.get(Calendar.MONTH) + 1}: tiếp nhận ${st.received} món, đã trao trả ${st.returned} lượt, " +
            "đang xác minh ${st.verifying}. Tỷ lệ hoàn trả ${st.rate}%.")
    }
    if ("bao nhieu" in n || "may mon" in n || "tong" in n) {
        val byCat = active.groupBy { it.category.label }.map { "${it.value.size} ${it.key.lowercase()}" }
        return ChatMsg(false, "Đang giữ ${active.size} món (${active.count { it.status == Status.VERIFYING }} đang xác minh): ${byCat.joinToString(", ")}.")
    }
    if ("xin chao" in n || n.trim() == "hi" || "hello" in n) {
        return ChatMsg(false, "Chào bạn! Hãy hỏi mình về món đồ, mã hồ sơ (FB-026), mã sinh viên (SV-1042), tủ trống hay thống kê nhé.")
    }

    // Mặc định: tìm món đồ theo mô tả tự do
    val words = n.split(Regex("[^a-z0-9]+")).filter { it.length > 1 && it !in FILLER }
    if (words.isEmpty()) return ChatMsg(false, "Bạn mô tả món đồ cụ thể hơn được không? Ví dụ: “ví nâu ở căng tin”.")
    // so khớp nguyên từ (tránh "vi" khớp nhầm "sinh viên"), giữ các hồ sơ đạt ít nhất nửa điểm của hồ sơ tốt nhất
    val scored = active.map { item ->
        val hay = normalize("${item.name} ${item.category.label} ${item.features} ${item.foundPlace}")
            .split(Regex("[^a-z0-9]+")).toSet()
        item to words.count { it in hay }
    }.filter { it.second > 0 }
    val best = scored.maxOfOrNull { it.second } ?: 0
    val ranked = scored.filter { it.second * 2 >= best }.sortedByDescending { it.second }.take(3)
    return if (ranked.isEmpty())
        ChatMsg(false, "Chưa thấy món nào khớp “$q”. Bạn có thể ghi nhận báo mất ở tab Báo mất – hệ thống sẽ tự báo khi có đồ phù hợp.")
    else ChatMsg(false, if (ranked.size == 1) "Có 1 hồ sơ khớp mô tả:" else "Mình tìm thấy ${ranked.size} hồ sơ có thể phù hợp (xếp theo độ khớp):", ranked.map { it.first.id })
}

@Composable
fun AssistantScreen(vm: AppViewModel, onBack: () -> Unit, onItem: (String) -> Unit) {
    val msgs = remember {
        mutableStateListOf(ChatMsg(false, "Xin chào 👋 Mình là trợ lý FindBack. Bạn có thể hỏi bằng tiếng Việt, có dấu hay không dấu đều được."))
    }
    var input by remember { mutableStateOf("") }
    var typing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()

    fun send(text: String) {
        if (text.isBlank() || typing) return
        msgs.add(ChatMsg(true, text.trim())); input = ""; typing = true
        scope.launch {
            delay(500)
            msgs.add(answer(vm, text)); typing = false
        }
    }
    val mic = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { send(it) }
        }
    }
    LaunchedEffect(msgs.size, typing) { list.animateScrollToItem((msgs.size + if (typing) 1 else 0).coerceAtLeast(1) - 1) }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Trợ lý FindBack", "Hỏi đáp thông minh • chạy offline", onBack)
        LazyColumn(
            Modifier.weight(1f), state = list,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(msgs.size) { i -> Bubble(msgs[i], vm, onItem) }
            if (typing) item { Bubble(ChatMsg(false, "Đang tìm…"), vm, onItem) }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(QUICK) { q -> AssistChip(onClick = { send(q) }, label = { Text(q) }) }
        }
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                input, { input = it }, Modifier.weight(1f), placeholder = { Text("Hỏi về món đồ, mã hồ sơ, tủ…") },
                shape = RoundedCornerShape(24.dp), singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send(input) }),
                trailingIcon = {
                    IconButton({
                        runCatching {
                            mic.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN"))
                        }
                    }) { Icon(Icons.Outlined.Mic, "Nói") }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface, unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton({ send(input) }, enabled = input.isNotBlank() && !typing) {
                Icon(Icons.AutoMirrored.Rounded.Send, "Gửi")
            }
        }
    }
}

@Composable
private fun Bubble(m: ChatMsg, vm: AppViewModel, onItem: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.fromUser) Arrangement.End else Arrangement.Start, verticalAlignment = Alignment.Top) {
        if (!m.fromUser) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(fb.successSoft), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(18.dp), tint = fb.success)
            }
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.widthIn(max = 290.dp)) {
            Text(
                m.text,
                Modifier.clip(RoundedCornerShape(18.dp, 18.dp, if (m.fromUser) 4.dp else 18.dp, if (m.fromUser) 18.dp else 4.dp))
                    .background(if (m.fromUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                color = if (m.fromUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium
            )
            m.itemIds.mapNotNull { vm.item(it) }.forEach { item ->
                Spacer(Modifier.size(6.dp))
                Row(
                    Modifier.clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surface)
                        .clickable { onItem(item.id) }.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PhotoThumb(item, 36.dp); Spacer(Modifier.width(8.dp))
                    Column {
                        Text("${item.id} · ${item.name}", style = MaterialTheme.typography.labelLarge)
                        Text("${item.foundPlace} • ${item.storage}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    if (item.status != Status.RETURNED) Tag("Đang giữ", fb.success, fb.successSoft) else Tag("Đã trả", Color.Gray, MaterialTheme.colorScheme.surfaceVariant)
                }
            }
        }
    }
}

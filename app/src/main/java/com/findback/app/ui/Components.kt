package com.findback.app.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.findback.app.Category
import com.findback.app.HOLD_LIMIT_DAYS
import com.findback.app.Item
import com.findback.app.Status
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

fun categoryIcon(c: Category): ImageVector = when (c) {
    Category.CARD -> Icons.Outlined.Badge
    Category.KEY -> Icons.Outlined.VpnKey
    Category.WALLET -> Icons.Outlined.AccountBalanceWallet
    Category.PHONE -> Icons.Outlined.PhoneAndroid
    Category.BOOK -> Icons.AutoMirrored.Outlined.MenuBook
    Category.OTHER -> Icons.Outlined.Inventory2
}

// ---------- Khung & nhãn ----------
@Composable
fun ScreenHeader(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null, actions: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = if (onBack != null) 4.dp else 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Quay lại") }
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        actions()
    }
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), modifier = modifier, style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun Tag(text: String, color: Color, bg: Color, modifier: Modifier = Modifier) {
    Text(
        text, modifier = modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelMedium, color = color
    )
}

@Composable
fun StatusTag(item: Item) {
    when (item.status) {
        Status.HOLDING -> Tag(Status.HOLDING.label, fb.success, fb.successSoft)
        Status.VERIFYING -> Tag(Status.VERIFYING.label, fb.warn, fb.warnSoft)
        Status.RETURNED -> Tag(Status.RETURNED.label, fb.info, MaterialTheme.colorScheme.surfaceVariant)
    }
}

@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier.clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surface)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)), MaterialTheme.shapes.large)
    ) { content() }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().height(52.dp),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, danger: Boolean = false, icon: ImageVector? = null) {
    val c = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    OutlinedButton(
        onClick = onClick, modifier = modifier.fillMaxWidth().height(52.dp), shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, c.copy(alpha = 0.5f)), colors = ButtonDefaults.outlinedButtonColors(contentColor = c)
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun Field(
    value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier,
    placeholder: String = "", minLines: Int = 1, number: Boolean = false, error: Boolean = false,
    trailing: @Composable (() -> Unit)? = null, visual: VisualTransformation = VisualTransformation.None
) {
    Column(modifier) {
        Label(label, Modifier.padding(bottom = 6.dp))
        OutlinedTextField(
            value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)) },
            minLines = minLines, isError = error, shape = MaterialTheme.shapes.medium, trailingIcon = trailing,
            visualTransformation = visual,
            keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface, unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

// ---------- Ảnh ----------
@Composable
fun PhotoThumb(item: Item, size: Dp = 56.dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val bmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, item.photoUri) {
        value = item.photoUri?.let { u ->
            withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(u)
                    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
                    var s = 1
                    while (o.outWidth / s > 800) s *= 2
                    val o2 = BitmapFactory.Options().apply { inSampleSize = s }
                    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o2) }?.asImageBitmap()
                }.getOrNull()
            }
        }
    }
    Box(
        modifier.size(size).clip(MaterialTheme.shapes.medium).background(fb.successSoft),
        contentAlignment = Alignment.Center
    ) {
        val b = bmp
        if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(categoryIcon(item.category), null, tint = fb.success, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun SignatureImage(path: String?, modifier: Modifier = Modifier) {
    val bmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, path) {
        value = path?.let { p ->
            withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(File(p).absolutePath)?.asImageBitmap() }.getOrNull()
            }
        }
    }
    val b = bmp
    if (b != null) Image(b, "Chữ ký", modifier, contentScale = ContentScale.Fit)
    else Text("Không có chữ ký", modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

// ---------- Mã vạch Code 39 (tem nhãn dán lên món đồ) ----------
private val CODE39 = mapOf(
    '0' to "nnnwwnwnn", '1' to "wnnwnnnnw", '2' to "nnwwnnnnw", '3' to "wnwwnnnnn", '4' to "nnnwwnnnw",
    '5' to "wnnwwnnnn", '6' to "nnwwwnnnn", '7' to "nnnwnnwnw", '8' to "wnnwnnwnn", '9' to "nnwwnnwnn",
    'A' to "wnnnnwnnw", 'B' to "nnwnnwnnw", 'C' to "wnwnnwnnn", 'D' to "nnnnwwnnw", 'E' to "wnnnwwnnn",
    'F' to "nnwnwwnnn", 'G' to "nnnnnwwnw", 'H' to "wnnnnwwnn", 'I' to "nnwnnwwnn", 'J' to "nnnnwwwnn",
    'K' to "wnnnnnnww", 'L' to "nnwnnnnww", 'M' to "wnwnnnnwn", 'N' to "nnnnwnnww", 'O' to "wnnnwnnwn",
    'P' to "nnwnwnnwn", 'Q' to "nnnnnnwww", 'R' to "wnnnnnwwn", 'S' to "nnwnnnwwn", 'T' to "nnnnwnwwn",
    'U' to "wwnnnnnnw", 'V' to "nwwnnnnnw", 'W' to "wwwnnnnnn", 'X' to "nwnnwnnnw", 'Y' to "wwnnwnnnn",
    'Z' to "nwwnwnnnn", '-' to "nwnnnnwnw", '*' to "nwnnwnwnn"
)

@Composable
fun Barcode(text: String, modifier: Modifier = Modifier, color: Color = Color(0xFF14211C)) {
    val data = "*" + text.uppercase().filter { it in CODE39 } + "*"
    Canvas(modifier) {
        val wide = 3f
        val units = data.sumOf { ch -> CODE39[ch]!!.sumOf { if (it == 'w') wide.toDouble() else 1.0 } + 1.0 } - 1.0
        val u = size.width / units.toFloat()
        var x = 0f
        data.forEachIndexed { idx, ch ->
            CODE39[ch]!!.forEachIndexed { i, e ->
                val w = (if (e == 'w') wide else 1f) * u
                if (i % 2 == 0) drawRect(color, Offset(x, 0f), Size(w, size.height))
                x += w
            }
            if (idx != data.lastIndex) x += u
        }
    }
}

// ---------- Chữ ký tay ----------
@Composable
fun SignaturePad(strokes: SnapshotStateList<List<Offset>>, modifier: Modifier = Modifier) {
    var current by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val ink = MaterialTheme.colorScheme.onSurface
    Box(
        modifier.clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), MaterialTheme.shapes.medium)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { current = listOf(it) },
                    onDrag = { change, _ -> change.consume(); current = current + change.position },
                    onDragEnd = { if (current.size > 1) strokes.add(current); current = emptyList() },
                    onDragCancel = { current = emptyList() }
                )
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            fun draw(s: List<Offset>) {
                if (s.size < 2) return
                val p = Path().apply { moveTo(s[0].x, s[0].y); s.drop(1).forEach { lineTo(it.x, it.y) } }
                drawPath(p, ink, style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            strokes.forEach(::draw); draw(current)
        }
        if (strokes.isEmpty() && current.isEmpty()) {
            Text(
                "Người nhận ký tên tại đây", Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

// ---------- Biểu đồ vẽ tay ----------
@Composable
fun Gauge(score: Int, modifier: Modifier = Modifier) {
    val anim by animateFloatAsState(score / 100f, tween(500), label = "gauge")
    val color = when {
        score >= 70 -> fb.success
        score >= 40 -> fb.warn
        else -> fb.danger
    }
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier.size(120.dp, 72.dp), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = 14.dp.toPx()
            val d = size.width - sw
            val tl = Offset(sw / 2, sw / 2)
            drawArc(track, 180f, 180f, false, tl, Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
            drawArc(color, 180f, 180f * anim, false, tl, Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
        }
        Text("$score%", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
fun Donut(percent: Int, label: String, modifier: Modifier = Modifier) {
    val anim by animateFloatAsState(percent / 100f, tween(700), label = "donut")
    val track = MaterialTheme.colorScheme.surfaceVariant
    val c = fb.success
    Box(modifier.size(96.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = 12.dp.toPx()
            val d = size.width - sw
            drawArc(track, -90f, 360f, false, Offset(sw / 2, sw / 2), Size(d, d), style = Stroke(sw))
            drawArc(c, -90f, 360f * anim, false, Offset(sw / 2, sw / 2), Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$percent%", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun BarChart(values: List<Int>, labels: List<String>, modifier: Modifier = Modifier) {
    val max = (values.maxOrNull() ?: 1).coerceAtLeast(1)
    Row(modifier, horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { i, v ->
            val h by animateFloatAsState(v.toFloat() / max, tween(600), label = "bar$i")
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$v", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.width(28.dp).height((90 * h).dp.coerceAtLeast(4.dp))
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(if (i == values.indices.maxByOrNull { values[it] }) fb.success else fb.success.copy(alpha = 0.45f))
                )
                Spacer(Modifier.height(6.dp))
                Text(labels[i], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Vòng thời hạn lưu giữ: đầy dần theo số ngày, đỏ khi quá hạn. */
@Composable
fun AgeRing(days: Int, modifier: Modifier = Modifier) {
    val p = (days.toFloat() / HOLD_LIMIT_DAYS).coerceIn(0f, 1f)
    val c = when {
        days >= HOLD_LIMIT_DAYS -> fb.danger
        days >= HOLD_LIMIT_DAYS * 2 / 3 -> fb.warn
        else -> fb.success
    }
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = 5.dp.toPx(); val d = size.width - sw
            drawArc(track, -90f, 360f, false, Offset(sw / 2, sw / 2), Size(d, d), style = Stroke(sw))
            drawArc(c, -90f, 360f * p, false, Offset(sw / 2, sw / 2), Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
        }
        Text("${days}n", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c)
    }
}

@Composable
fun Dot(color: Color, size: Dp = 10.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}

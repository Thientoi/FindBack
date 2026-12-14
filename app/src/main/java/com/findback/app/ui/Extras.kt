package com.findback.app.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.findback.app.Item
import com.findback.app.fmtFull
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.delay
import java.io.File

// ---------- Mã QR (ZXing) ----------
fun qrPayload(id: String) = "FINDBACK:$id"

fun qrMatrix(text: String): BitMatrix = QRCodeWriter().encode(
    text, BarcodeFormat.QR_CODE, 0, 0,
    mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M)
)

@Composable
fun QrCode(text: String, modifier: Modifier = Modifier, color: Color = Color(0xFF14211C)) {
    val m = remember(text) { qrMatrix(text) }
    Canvas(modifier.aspectRatio(1f)) {
        val cell = size.width / m.width
        for (y in 0 until m.height) for (x in 0 until m.width) {
            if (m[x, y]) drawRect(color, Offset(x * cell, y * cell), Size(cell + 0.6f, cell + 0.6f))
        }
    }
}

/** Mở camera quét tem; trả về mã hồ sơ FB-xxx nếu đọc được. */
@Composable
fun rememberQrScanner(onResult: (String?) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ScanContract()) { r ->
        val raw = r.contents ?: return@rememberLauncherForActivityResult
        onResult(Regex("FB-\\d{3,}").find(raw.uppercase())?.value)
    }
    return {
        launcher.launch(
            ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt("Đưa tem QR FindBack vào giữa khung")
                .setBeepEnabled(true).setOrientationLocked(false)
        )
    }
}

// ---------- Phiếu bàn giao PDF ----------
fun exportReceiptPdf(ctx: Context, item: Item): File {
    val doc = PdfDocument()
    val w = 420; val h = 595 // A5, đơn vị point
    val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
    val c = page.canvas
    val green = android.graphics.Color.rgb(27, 107, 82)
    val ink = android.graphics.Color.rgb(20, 33, 28)
    val muted = android.graphics.Color.rgb(90, 107, 100)
    fun paint(size: Float, color: Int = ink, bold: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size; this.color = color
        typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    c.drawRect(0f, 0f, w.toFloat(), 78f, Paint().apply { color = green })
    c.drawText("FindBack", 28f, 38f, paint(22f, android.graphics.Color.WHITE, true))
    c.drawText("PHIẾU BÀN GIAO ĐỒ THẤT LẠC", 28f, 60f, paint(11f, android.graphics.Color.WHITE))
    c.drawText(item.id, w - 28f - paint(16f, bold = true).measureText(item.id), 46f, paint(16f, android.graphics.Color.WHITE, true))

    var y = 112f
    listOf(
        "Món đồ" to item.name,
        "Loại" to item.category.label,
        "Nơi nhặt" to item.foundPlace,
        "Thời gian nhặt" to fmtFull(item.foundAt),
        "Vị trí lưu giữ" to item.storage,
        "Người nhận" to (item.receiverName ?: ""),
        "Mã sinh viên" to (item.receiverId ?: ""),
        "Thời gian trả" to (item.returnedAt?.let(::fmtFull) ?: ""),
        "Điểm khớp xác minh" to "${item.matchScore ?: 0}%"
    ).forEach { (k, v) ->
        c.drawText(k, 28f, y, paint(10f, muted))
        c.drawText(v, 150f, y, paint(11.5f, ink, true))
        c.drawLine(28f, y + 9f, w - 28f, y + 9f, Paint().apply { color = android.graphics.Color.rgb(221, 230, 225) })
        y += 28f
    }

    y += 8f
    c.drawText("Chữ ký người nhận", 28f, y, paint(10f, muted))
    val box = RectF(28f, y + 8f, 250f, y + 108f)
    c.drawRoundRect(box, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = android.graphics.Color.rgb(201, 213, 207); strokeWidth = 1f
    })
    item.signaturePath?.let { p -> BitmapFactory.decodeFile(p) }?.let { bmp ->
        val s = minOf((box.width() - 16) / bmp.width, (box.height() - 16) / bmp.height)
        val bw = bmp.width * s; val bh = bmp.height * s
        val l = box.centerX() - bw / 2; val t = box.centerY() - bh / 2
        c.drawBitmap(bmp, null, RectF(l, t, l + bw, t + bh), null)
    }

    // QR để tra lại hồ sơ khi cần đối soát
    val m = qrMatrix(qrPayload(item.id))
    val qs = 100f; val ql = w - 28f - qs; val qt = y + 8f
    val cell = qs / m.width
    val qp = Paint().apply { color = ink }
    for (yy in 0 until m.height) for (xx in 0 until m.width) {
        if (m[xx, yy]) c.drawRect(ql + xx * cell, qt + yy * cell, ql + (xx + 1) * cell + 0.3f, qt + (yy + 1) * cell + 0.3f, qp)
    }

    c.drawText("Người nhận xác nhận đã nhận đủ món đồ và kiểm tra đúng tài sản của mình.", 28f, h - 64f, paint(9f, muted))
    c.drawText("Phiếu được tạo tự động bởi FindBack • ${fmtFull(System.currentTimeMillis())}", 28f, h - 46f, paint(9f, muted))
    c.drawRect(0f, h - 18f, w.toFloat(), h.toFloat(), Paint().apply { color = green })
    doc.finishPage(page)

    val dir = File(ctx.cacheDir, "receipts").apply { mkdirs() }
    val f = File(dir, "PhieuBanGiao_${item.id}.pdf")
    f.outputStream().use { doc.writeTo(it) }
    doc.close()
    return f
}

fun openOrSharePdf(ctx: Context, f: File, share: Boolean) {
    val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
    val send = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    if (share) {
        ctx.startActivity(Intent.createChooser(send, "Gửi phiếu PDF"))
        return
    }
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    } catch (e: ActivityNotFoundException) {
        ctx.startActivity(Intent.createChooser(send, "Mở phiếu PDF bằng"))
    }
}

// ---------- Bản đồ nhiệt khuôn viên ----------
/** Toạ độ tương đối của từng điểm trên sơ đồ trường (0..1). */
private val CAMPUS = mapOf(
    "Sảnh A" to Offset(0.24f, 0.30f),
    "Thư viện" to Offset(0.74f, 0.24f),
    "Phòng học" to Offset(0.46f, 0.58f),
    "Căng tin" to Offset(0.80f, 0.70f),
    "Sân thể thao" to Offset(0.17f, 0.78f),
    "Nhà xe" to Offset(0.52f, 0.12f)
)

@Composable
fun CampusHeatmap(counts: Map<String, Int>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val max = (counts.values.maxOrNull() ?: 1).coerceAtLeast(1)
    val hottest = counts.maxByOrNull { it.value }?.key
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        0.85f, 1.15f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse), label = "p"
    )
    val ground = MaterialTheme.colorScheme.surfaceVariant
    val road = MaterialTheme.colorScheme.surface
    val building = MaterialTheme.colorScheme.outline
    val labelColor = MaterialTheme.colorScheme.onSurface
    val cool = fb.success; val mid = fb.warn; val hot = fb.danger
    val field = fb.success.copy(alpha = 0.18f)

    Canvas(modifier.aspectRatio(1.55f)) {
        val W = size.width; val H = size.height
        drawRoundRect(ground, cornerRadius = CornerRadius(16.dp.toPx()))
        // đường nội bộ
        val rw = 10.dp.toPx()
        drawLine(road, Offset(0f, H * 0.45f), Offset(W, H * 0.45f), rw)
        drawLine(road, Offset(W * 0.62f, 0f), Offset(W * 0.62f, H), rw)
        drawLine(road.copy(alpha = 0.7f), Offset(W * 0.30f, H * 0.45f), Offset(W * 0.30f, H), rw * 0.6f)
        // sân thể thao
        drawRoundRect(field, Offset(W * 0.04f, H * 0.60f), Size(W * 0.24f, H * 0.34f), CornerRadius(10f))
        drawRoundRect(cool.copy(alpha = 0.4f), Offset(W * 0.04f, H * 0.60f), Size(W * 0.24f, H * 0.34f), CornerRadius(10f),
            style = Stroke(1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
        // các toà nhà
        CAMPUS.filterKeys { it != "Sân thể thao" }.forEach { (_, p) ->
            val bw = W * 0.17f; val bh = H * 0.17f
            drawRoundRect(building.copy(alpha = 0.35f), Offset(p.x * W - bw / 2, p.y * H - bh / 2), Size(bw, bh), CornerRadius(8f))
        }
        // vùng nhiệt
        CAMPUS.forEach { (name, p) ->
            val n = counts[name] ?: 0
            val t = n.toFloat() / max
            val color = if (t < 0.5f) lerp(cool, mid, t * 2) else lerp(mid, hot, (t - 0.5f) * 2)
            val c = Offset(p.x * W, p.y * H)
            val r = (14.dp.toPx() + 26.dp.toPx() * t) * if (name == hottest) pulse else 1f
            if (n > 0) {
                drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.55f), Color.Transparent), c, r * 1.6f), r * 1.6f, c)
                drawCircle(color, 5.dp.toPx(), c)
            }
            val txt = measurer.measure("$name · $n", TextStyle(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = labelColor))
            drawText(txt, topLeft = Offset((c.x - txt.size.width / 2).coerceIn(4f, W - txt.size.width - 4f), c.y + 8.dp.toPx()))
        }
    }
}

// ---------- Màn chào ----------
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val scale = remember { Animatable(0.4f) }
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        fade.animateTo(1f, tween(450))
        delay(650)
        onDone()
    }
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Green, GreenDark))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(96.dp).scale(scale.value).background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Outlined.Inventory2, null, tint = Color.White, modifier = Modifier.size(52.dp)) }
            Spacer(Modifier.height(20.dp))
            Text("FindBack", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.alpha(fade.value))
            Text("Mỗi món đồ, một lần trở về.", color = Color.White.copy(alpha = 0.85f), modifier = Modifier.alpha(fade.value))
        }
    }
}

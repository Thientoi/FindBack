package com.findback.app

import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class Category(val label: String, val hints: List<String>) {
    CARD("Thẻ sinh viên", listOf("the", "cccd", "cmnd")),
    KEY("Chìa khóa", listOf("chia", "khoa", "key")),
    WALLET("Ví", listOf("vi", "bop")),
    PHONE("Điện thoại", listOf("dien thoai", "iphone", "samsung", "phone", "tai nghe")),
    BOOK("Sách vở", listOf("sach", "vo", "giao trinh", "so tay")),
    OTHER("Khác", emptyList())
}

enum class Status(val label: String) {
    HOLDING("Đang lưu giữ"),
    VERIFYING("Đang xác minh"),
    RETURNED("Đã trao trả")
}

data class LogEntry(val time: Long, val text: String, val actor: String = "")

data class Item(
    val id: String,
    val name: String,
    val category: Category,
    val foundPlace: String,
    val foundAt: Long,
    val storage: String,
    val features: String,
    val photoUri: String? = null,
    val status: Status = Status.HOLDING,
    val log: List<LogEntry> = emptyList(),
    val receiverName: String? = null,
    val receiverId: String? = null,
    val returnedAt: Long? = null,
    val signaturePath: String? = null,
    val matchScore: Int? = null,
    val createdAt: Long = foundAt
)

data class Claim(
    val itemId: String,
    val name: String,
    val studentId: String,
    val time: Long,
    val accepted: Boolean,
    val reason: String,
    val score: Int,
    val staff: String = ""
)

// ---------- Tài khoản & phân quyền ----------
enum class Role(val label: String) {
    ADMIN("Quản trị viên"),
    STAFF("Nhân viên tiếp nhận"),
    STUDENT("Sinh viên")
}

data class User(
    val username: String,
    val fullName: String,
    val role: Role,
    val studentId: String? = null,
    val passwordHash: String,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

data class AuditEntry(val id: Long, val time: Long, val username: String, val action: String, val detail: String)

/** Băm mật khẩu SHA-256 kèm tên đăng nhập làm muối – không bao giờ lưu mật khẩu gốc. */
fun hashPassword(username: String, password: String): String =
    java.security.MessageDigest.getInstance("SHA-256")
        .digest("findback:${username.lowercase().trim()}:$password".toByteArray())
        .joinToString("") { "%02x".format(it) }

fun seedUsers(): List<User> = listOf(
    User("admin", "Quản trị hệ thống", Role.ADMIN, passwordHash = hashPassword("admin", "admin123")),
    User("tiepnhan", "Lê Thị Thu", Role.STAFF, passwordHash = hashPassword("tiepnhan", "123456")),
    User("sinhvien", "Nguyễn Minh An", Role.STUDENT, "SV-DEMO-01", hashPassword("sinhvien", "123456"))
)

val PLACES = listOf("Sảnh A", "Thư viện", "Căng tin", "Phòng học", "Sân thể thao", "Nhà xe")
val CABINETS = listOf("A", "B", "C")
const val SLOTS_PER_CABINET = 8
const val HOLD_LIMIT_DAYS = 30

fun slotLabel(cabinet: String, slot: Int) = "Tủ $cabinet · Ngăn %02d".format(slot)

// ---------- Định dạng ----------
private val vn = Locale.forLanguageTag("vi-VN")
fun fmtDateTime(t: Long): String = SimpleDateFormat("dd/MM, HH:mm", vn).format(Date(t))
fun fmtFull(t: Long): String = SimpleDateFormat("dd/MM/yyyy, HH:mm", vn).format(Date(t))
fun fmtDate(t: Long): String = SimpleDateFormat("dd/MM/yyyy", vn).format(Date(t))
fun fmtDay(t: Long): String = SimpleDateFormat("dd/MM", vn).format(Date(t))
fun fmtHeaderDate(t: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = t }
    val dow = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> "Thứ Hai"; Calendar.TUESDAY -> "Thứ Ba"; Calendar.WEDNESDAY -> "Thứ Tư"
        Calendar.THURSDAY -> "Thứ Năm"; Calendar.FRIDAY -> "Thứ Sáu"; Calendar.SATURDAY -> "Thứ Bảy"
        else -> "Chủ Nhật"
    }
    return "$dow, ${cal.get(Calendar.DAY_OF_MONTH)} tháng ${cal.get(Calendar.MONTH) + 1}"
}

fun daysSince(t: Long, now: Long = System.currentTimeMillis()): Int =
    ((now - t) / DAY_MS).toInt().coerceAtLeast(0)

const val DAY_MS = 24L * 60 * 60 * 1000

// ---------- Chuẩn hoá tiếng Việt & chấm điểm khớp ----------
fun normalize(s: String): String =
    Normalizer.normalize(s.lowercase(vn), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace('đ', 'd')

private val STOP = setOf(
    "co", "la", "va", "the", "mot", "cac", "cua", "o", "tai", "bi", "da", "rat", "nhung", "trong",
    "ben", "voi", "cho", "khi", "nay", "no", "toi", "minh", "em", "mat", "bao"
)

private fun tokens(s: String): Set<String> =
    normalize(s).split(Regex("[^a-z0-9]+"))
        .filter { it.isNotBlank() }
        .map { if (it.all(Char::isDigit)) it.trimStart('0').ifEmpty { "0" } else it }
        .filter { it !in STOP && (it.length > 1 || it.all(Char::isDigit)) }
        .toSet()

data class MatchResult(
    val score: Int,
    val matched: List<String>,
    val placeOk: Boolean,
    val featureScore: Int
) {
    val level: String
        get() = when {
            score >= 70 -> "Khớp cao"
            score >= 40 -> "Khớp một phần"
            else -> "Chưa đủ căn cứ"
        }
}

/** Điểm khớp = 70% đặc điểm mô tả + 30% nơi mất. Chỉ so với chính hồ sơ nên không lộ bằng chứng. */
fun matchScore(item: Item, claimFeatures: String, claimPlace: String): MatchResult {
    val truth = tokens(item.features) + tokens(item.name)
    val said = tokens(claimFeatures)
    val common = truth.intersect(said)
    val coverage = if (truth.isEmpty() || said.isEmpty()) 0.0
    else common.size.toDouble() / minOf(truth.size, said.size).coerceAtLeast(1)
    val featurePart = (coverage.coerceAtMost(1.0) * 70).toInt()
    val placeOk = claimPlace.isNotBlank() && normalize(claimPlace) == normalize(item.foundPlace)
    val score = (featurePart + if (placeOk) 30 else 0).coerceIn(0, 100)
    // hiển thị lại đúng chữ có dấu trong hồ sơ thay vì token đã bỏ dấu
    val original = (item.name + " " + item.features).lowercase(vn).split(Regex("[^\\p{L}0-9]+"))
        .filter { it.isNotBlank() }
        .associateBy { w -> normalize(w).let { if (it.all(Char::isDigit)) it.trimStart('0').ifEmpty { "0" } else it } }
    return MatchResult(score, common.sorted().map { original[it] ?: it }, placeOk, featurePart)
}

fun guessCategory(name: String): Category {
    val n = normalize(name)
    if (n.isBlank()) return Category.OTHER
    return Category.entries.firstOrNull { c -> c.hints.any { n.contains(it) } } ?: Category.OTHER
}

fun similarity(a: String, b: String): Double {
    val x = tokens(a); val y = tokens(b)
    if (x.isEmpty() || y.isEmpty()) return 0.0
    return x.intersect(y).size.toDouble() / x.union(y).size
}

// ---------- Dữ liệu mẫu ----------
fun seedItems(now: Long = System.currentTimeMillis()): List<Item> {
    fun at(daysAgo: Int, hour: Int, min: Int): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = now - daysAgo * DAY_MS
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, min)
        }
        return c.timeInMillis
    }

    fun item(
        n: Int, name: String, cat: Category, place: String, d: Int, h: Int, m: Int, store: String,
        feat: String, status: Status = Status.HOLDING, who: String? = null, sid: String? = null,
        retDaysAgo: Int? = null
    ): Item {
        val found = at(d, h, m)
        val log = mutableListOf(LogEntry(found + 20 * 60_000, "Tiếp nhận tại $place, lưu ở $store"))
        var ret: Long? = null
        if (status == Status.VERIFYING) log += LogEntry(now - 3_600_000, "Mở yêu cầu nhận đồ, chờ xác minh")
        if (status == Status.RETURNED && retDaysAgo != null) {
            ret = at(retDaysAgo, 14, 5)
            log += LogEntry(ret - 600_000, "Xác minh thành công: $who")
            log += LogEntry(ret, "Bàn giao cho $who ($sid)")
        }
        return Item(
            id = "FB-%03d".format(n), name = name, category = cat, foundPlace = place, foundAt = found,
            storage = store, features = feat, status = status, log = log, receiverName = who,
            receiverId = sid, returnedAt = ret, matchScore = if (status == Status.RETURNED) 86 else null
        )
    }
    return listOf(
        item(32, "Thẻ sinh viên", Category.CARD, "Thư viện", 0, 15, 10, slotLabel("B", 1), "Thẻ có ảnh, tên Trần Thu H., khoa Kinh tế."),
        item(31, "Ví da nâu", Category.WALLET, "Căng tin", 1, 12, 40, slotLabel("B", 2), "Ví da màu nâu, khóa kéo, có thẻ ngân hàng xanh bên trong."),
        item(29, "Điện thoại", Category.PHONE, "Phòng học", 3, 9, 15, slotLabel("C", 1), "Ốp lưng trong suốt, hình mèo cam, màn hình nứt góc.", Status.VERIFYING),
        item(26, "Chùm chìa khóa", Category.KEY, "Sảnh A", 5, 8, 30, slotLabel("A", 2), "03 chìa kim loại, móc khóa màu xanh. Có dây đeo ngắn. Một chìa có chấm sơn đỏ."),
        item(24, "Chìa khóa xe", Category.KEY, "Sảnh A", 11, 11, 20, slotLabel("A", 5), "Chìa xe máy, móc khóa hình gấu nâu."),
        item(23, "Ô gấp", Category.OTHER, "Nhà xe", 18, 17, 0, slotLabel("C", 3), "Ô gấp màu đen, tay cầm có dây buộc đỏ."),
        item(22, "Áo khoác", Category.OTHER, "Sân thể thao", 36, 16, 45, slotLabel("C", 6), "Áo khoác gió màu đen, size M, logo CLB bóng rổ."),
        item(21, "Sách lập trình", Category.BOOK, "Thư viện", 20, 10, 5, slotLabel("B", 4), "Giáo trình Java, bìa xanh, ghi tên ở trang đầu.",
            Status.RETURNED, "Lê Quốc Bảo", "SV-1042", 9),
        item(19, "Thẻ sinh viên", Category.CARD, "Phòng học", 27, 7, 50, slotLabel("B", 3), "Thẻ sinh viên khoa CNTT, góc thẻ bị cong.",
            Status.RETURNED, "Phạm Thu Hà", "SV-0877", 17),
        item(18, "Tai nghe", Category.PHONE, "Căng tin", 33, 13, 25, slotLabel("A", 7), "Tai nghe không dây trắng, hộp sạc có sticker ngôi sao.",
            Status.RETURNED, "Đỗ Gia Huy", "SV-1311", 24),
        item(16, "Bình nước", Category.OTHER, "Sân thể thao", 41, 18, 10, slotLabel("A", 8), "Bình giữ nhiệt màu xanh mint, có vết móp ở đáy.",
            Status.RETURNED, "Vũ Mai Anh", "SV-0590", 31),
        item(14, "Ví nhỏ", Category.WALLET, "Sảnh A", 48, 8, 55, slotLabel("B", 6), "Ví vải hoa nhí, khóa kéo hỏng.",
            Status.RETURNED, "Ngô Thùy Linh", "SV-0734", 40)
    )
}

// ---------- Báo mất & ghép đôi tự động ----------
data class LostReport(
    val id: String,
    val name: String,
    val studentId: String,
    val phone: String,
    val itemName: String,
    val category: Category,
    val description: String,
    val place: String,
    val lostAt: Long,
    val createdAt: Long,
    val resolvedItemId: String? = null,
    val byStudent: Boolean = false
)

data class Suggestion(val report: LostReport, val item: Item, val score: Int, val reasons: List<String>)

/**
 * Điểm ghép báo mất ↔ hồ sơ: 60% mô tả + 20% loại đồ + 20% nơi mất,
 * trừ mạnh nếu món đồ được nhặt trước lúc người kia báo mất hơn 1 ngày.
 */
fun reportMatch(r: LostReport, item: Item): Suggestion {
    val m = matchScore(item, r.itemName + " " + r.description, r.place)
    val reasons = mutableListOf<String>()
    var score = m.featureScore * 60 / 70
    if (m.matched.isNotEmpty()) reasons += "Trùng đặc điểm: " + m.matched.take(4).joinToString(", ")
    if (r.category == item.category) { score += 20; reasons += "Cùng loại ${item.category.label.lowercase()}" }
    if (m.placeOk) { score += 20; reasons += "Cùng nơi: ${item.foundPlace}" }
    if (item.foundAt < r.lostAt - DAY_MS) { score /= 3; reasons += "Nhặt trước thời điểm báo mất" }
    else if (item.foundAt - r.lostAt in 0..DAY_MS) reasons += "Nhặt trong vòng 24 giờ sau khi mất"
    return Suggestion(r, item, score.coerceIn(0, 100), reasons)
}

const val MATCH_THRESHOLD = 45

fun seedReports(now: Long = System.currentTimeMillis()): List<LostReport> = listOf(
    LostReport(
        "BM-005", "Nguyễn Minh An", "SV-DEMO-01", "0901 234 567", "Chùm chìa khóa", Category.KEY,
        "Có 03 chìa, một chìa có chấm sơn đỏ. Móc khóa xanh có chữ A ở mặt sau.", "Sảnh A",
        now - 5 * DAY_MS - 3_600_000, now - 5 * DAY_MS + 7_200_000
    ),
    LostReport(
        "BM-004", "Trần Thu Hằng", "SV-2210", "0938 111 222", "Thẻ sinh viên", Category.CARD,
        "Thẻ sinh viên khoa Kinh tế, có ảnh, tên Trần Thu Hằng.", "Thư viện",
        now - DAY_MS + 3_600_000, now - 20 * 60_000
    ),
    LostReport(
        "BM-003", "Lê Văn Tùng", "SV-1588", "0977 456 789", "Tai nghe không dây", Category.PHONE,
        "Hộp sạc màu đen, có khắc chữ T.", "Phòng học",
        now - 2 * DAY_MS, now - 2 * DAY_MS + 3_600_000
    )
)

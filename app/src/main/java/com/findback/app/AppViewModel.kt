package com.findback.app

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.findback.app.data.AuditEntity
import com.findback.app.data.FindBackDao
import com.findback.app.data.FindBackDb
import com.findback.app.data.toDomain
import com.findback.app.data.toEntity
import com.findback.app.data.logEntities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.util.Calendar

/**
 * Trạng thái toàn app. Room (SQLite) là nơi lưu trữ chính; các danh sách Compose dưới đây là
 * bản sao trong bộ nhớ để giao diện cập nhật tức thì, mọi thay đổi đều được ghi xuống CSDL.
 */
class AppViewModel @JvmOverloads constructor(
    app: Application,
    db: FindBackDb = FindBackDb.get(app)
) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("findback", Context.MODE_PRIVATE)
    private val dao = db.dao()

    // ghi CSDL tuần tự trên một luồng nền để thứ tự thao tác luôn đúng
    @OptIn(ExperimentalCoroutinesApi::class)
    private val writer = Dispatchers.IO.limitedParallelism(1)

    val items = mutableStateListOf<Item>()
    val claims = mutableStateListOf<Claim>()
    val reports = mutableStateListOf<LostReport>()
    val users = mutableStateListOf<User>()

    /** true khi đã đọc xong CSDL lúc khởi động. */
    var ready by mutableStateOf(false)
        private set
    var currentUser by mutableStateOf<User?>(null)
        private set
    val loggedIn: Boolean get() = currentUser != null
    val role: Role? get() = currentUser?.role
    var darkMode by mutableStateOf(prefs.getBoolean("dark", false))
        private set

    /** Ghi chú hiện một lần sau khi chuyển dữ liệu từ bản 2.0 sang CSDL. */
    var migratedFromV2 by mutableStateOf(0)
        private set

    // Yêu cầu nhận đồ đang xử lý (chuyển từ màn Xác minh sang Xác nhận bàn giao)
    var pendingName by mutableStateOf("")
    var pendingSid by mutableStateOf("")
    var pendingScore by mutableStateOf(0)
    var pendingReportId: String? = null

    /** Dữ liệu điền sẵn khi xác minh đi từ một gợi ý ghép đôi. */
    data class Prefill(val itemId: String, val name: String, val sid: String, val said: String, val place: String, val reportId: String)
    private var prefill: Prefill? = null

    init {
        viewModelScope.launch { load() }
    }

    private val me: String get() = currentUser?.username ?: "system"

    // ---------- Đăng nhập & tài khoản ----------
    /** Trả về null nếu thành công, ngược lại là thông báo lỗi. */
    fun login(username: String, password: String): String? {
        val u = users.firstOrNull { it.username.equals(username.trim(), true) }
        if (u == null || u.passwordHash != hashPassword(u.username, password)) {
            log("system", "Đăng nhập thất bại", username.trim())
            return "Sai tài khoản hoặc mật khẩu."
        }
        if (!u.active) return "Tài khoản đã bị khóa. Liên hệ quản trị viên."
        currentUser = u
        prefs.edit().putString("session", u.username).apply()
        audit("Đăng nhập", u.role.label)
        return null
    }

    fun logout() {
        audit("Đăng xuất", "")
        currentUser = null
        prefs.edit().remove("session").apply()
    }

    fun registerStudent(fullName: String, studentId: String, username: String, password: String): String? {
        val sid = studentId.trim().uppercase()
        validateNewUser(fullName, username, password)?.let { return it }
        if (sid.length < 4) return "Mã sinh viên chưa hợp lệ."
        if (users.any { it.studentId.equals(sid, true) }) return "Mã sinh viên $sid đã có tài khoản."
        val u = User(username.trim().lowercase(), fullName.trim(), Role.STUDENT, sid, hashPassword(username, password))
        saveUser(u)
        log(u.username, "Đăng ký tài khoản sinh viên", "${u.fullName} • $sid")
        return login(username, password)
    }

    fun addStaff(fullName: String, username: String, password: String, role: Role): String? {
        if (this.role != Role.ADMIN) return "Chỉ quản trị viên được tạo tài khoản."
        validateNewUser(fullName, username, password)?.let { return it }
        val u = User(username.trim().lowercase(), fullName.trim(), role, null, hashPassword(username, password))
        saveUser(u)
        audit("Tạo tài khoản", "${u.username} • ${role.label}")
        return null
    }

    private fun validateNewUser(fullName: String, username: String, password: String): String? = when {
        fullName.isBlank() -> "Nhập họ tên."
        !Regex("[a-zA-Z0-9_.]{4,20}").matches(username.trim()) -> "Tên đăng nhập 4–20 ký tự, không dấu, không khoảng trắng."
        users.any { it.username.equals(username.trim(), true) } -> "Tên đăng nhập đã tồn tại."
        password.length < 6 -> "Mật khẩu tối thiểu 6 ký tự."
        else -> null
    }

    fun setActive(username: String, active: Boolean) {
        if (role != Role.ADMIN || username == currentUser?.username) return
        val u = users.firstOrNull { it.username == username } ?: return
        saveUser(u.copy(active = active))
        audit(if (active) "Mở khóa tài khoản" else "Khóa tài khoản", username)
    }

    /** Đặt lại mật khẩu tạm và trả về để quản trị viên đưa cho người dùng. */
    fun resetPassword(username: String): String? {
        if (role != Role.ADMIN) return null
        val u = users.firstOrNull { it.username == username } ?: return null
        val temp = "fb" + (1000..9999).random()
        saveUser(u.copy(passwordHash = hashPassword(u.username, temp)))
        audit("Đặt lại mật khẩu", username)
        return temp
    }

    fun changePassword(old: String, new: String): String? {
        val u = currentUser ?: return "Chưa đăng nhập."
        if (u.passwordHash != hashPassword(u.username, old)) return "Mật khẩu hiện tại không đúng."
        if (new.length < 6) return "Mật khẩu mới tối thiểu 6 ký tự."
        saveUser(u.copy(passwordHash = hashPassword(u.username, new)))
        audit("Đổi mật khẩu", "")
        return null
    }

    private fun saveUser(u: User) {
        val i = users.indexOfFirst { it.username == u.username }
        if (i >= 0) users[i] = u else users.add(u)
        if (currentUser?.username == u.username) currentUser = u
        persist { upsertUser(u.toEntity()) }
    }

    fun toggleDark() {
        darkMode = !darkMode
        prefs.edit().putBoolean("dark", darkMode).apply()
    }

    // ---------- Nhật ký thao tác ----------
    fun audit(action: String, detail: String) = log(me, action, detail)

    private fun log(user: String, action: String, detail: String) {
        val e = AuditEntity(time = now(), username = user, action = action, detail = detail)
        persist { insertAudit(e) }
    }

    fun auditLog(limit: Int = 100): Flow<List<AuditEntry>> = dao.auditFlow(limit).map { l -> l.map { it.toDomain() } }
    fun statusCounts() = dao.itemsByStatus()
    fun actionsByUser() = dao.actionsByUser()

    // ---------- Truy vấn ----------
    fun item(id: String?): Item? = items.firstOrNull { it.id == id }

    fun active() = items.filter { it.status != Status.RETURNED }

    fun occupiedSlots(): Map<String, Item> =
        active().associateBy { it.storage }

    fun freeSlots(): List<String> {
        val used = occupiedSlots().keys
        return CABINETS.flatMap { c -> (1..SLOTS_PER_CABINET).map { slotLabel(c, it) } }
            .filter { it !in used }
    }

    fun suggestSlot(category: Category): String {
        val free = freeSlots()
        // ưu tiên tủ đã chứa cùng loại đồ để dễ tìm
        val cab = active().filter { it.category == category }
            .map { it.storage.substringAfter("Tủ ").substringBefore(" ") }
            .groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
        return free.firstOrNull { cab != null && it.startsWith("Tủ $cab") } ?: free.firstOrNull() ?: "Hết ngăn"
    }

    fun nextId(): String {
        val max = items.maxOfOrNull { it.id.substringAfter("FB-").toIntOrNull() ?: 0 } ?: 0
        return "FB-%03d".format(max + 1)
    }

    fun duplicateOf(name: String, place: String): Item? =
        active().firstOrNull { similarity(it.name, name) >= 0.5 && it.foundPlace == place }

    fun claimsOf(studentId: String) =
        claims.filter { it.studentId.equals(studentId.trim(), true) }

    fun overdue() = active().filter { daysSince(it.foundAt) >= HOLD_LIMIT_DAYS }

    // ---------- Phía sinh viên ----------
    fun myReports(): List<LostReport> {
        val sid = currentUser?.studentId ?: return emptyList()
        return reports.filter { it.studentId.equals(sid, true) }
    }

    fun myReceived(): List<Item> {
        val sid = currentUser?.studentId ?: return emptyList()
        return items.filter { it.status == Status.RETURNED && it.receiverId.equals(sid, true) }
    }

    // ---------- Báo mất & ghép đôi ----------
    fun openReports() = reports.filter { it.resolvedItemId == null }

    fun matchesFor(r: LostReport): List<Suggestion> =
        active().map { reportMatch(r, it) }.filter { it.score >= MATCH_THRESHOLD }.sortedByDescending { it.score }

    fun suggestions(): List<Suggestion> =
        openReports().flatMap { matchesFor(it) }.sortedByDescending { it.score }

    fun report(id: String?) = reports.firstOrNull { it.id == id }

    fun nextReportId(): String {
        val max = reports.maxOfOrNull { it.id.substringAfter("BM-").toIntOrNull() ?: 0 } ?: 0
        return "BM-%03d".format(max + 1)
    }

    fun addReport(r: LostReport): List<Suggestion> {
        reports.add(0, r)
        persist { upsertReport(r.toEntity()) }
        audit(if (r.byStudent) "Sinh viên báo mất" else "Ghi nhận báo mất", "${r.id} • ${r.itemName}")
        val found = matchesFor(r)
        found.firstOrNull()?.let { Notifier.matchFound(getApplication(), it) }
        return found
    }

    fun startFromSuggestion(s: Suggestion) {
        prefill = Prefill(s.item.id, s.report.name, s.report.studentId,
            s.report.itemName + ". " + s.report.description, s.report.place, s.report.id)
        openClaim(s.item.id)
    }

    fun takePrefill(itemId: String): Prefill? = prefill?.takeIf { it.itemId == itemId }

    // ---------- Thao tác trên hồ sơ ----------
    fun addItem(item: Item) {
        val stamped = item.copy(log = item.log.map { if (it.actor.isBlank()) it.copy(actor = me) else it })
        items.add(0, stamped)
        persist { saveItem(stamped.toEntity(), stamped.logEntities()) }
        audit("Tiếp nhận đồ", "${item.id} • ${item.name} • ${item.storage}")
        // món mới có thể chính là đồ ai đó đã báo mất → báo ngay cho nhân viên
        openReports().map { reportMatch(it, stamped) }.filter { it.score >= MATCH_THRESHOLD }
            .maxByOrNull { it.score }?.let { Notifier.matchFound(getApplication(), it) }
    }

    fun updateItem(item: Item) {
        val stamped = item.copy(log = item.log.map { if (it.actor.isBlank()) it.copy(actor = me) else it })
        val i = items.indexOfFirst { it.id == stamped.id }
        if (i >= 0) items[i] = stamped else items.add(0, stamped)
        persist { saveItem(stamped.toEntity(), stamped.logEntities()) }
    }

    fun editItem(item: Item, name: String, features: String) {
        updateItem(item.copy(name = name.ifBlank { item.name }, features = features,
            log = item.log + LogEntry(now(), "Chỉnh sửa thông tin hồ sơ")))
        audit("Sửa hồ sơ", item.id)
    }

    fun openClaim(id: String) {
        val it = item(id) ?: return
        if (it.status == Status.VERIFYING) return
        updateItem(it.copy(status = Status.VERIFYING, log = it.log + LogEntry(now(), "Mở yêu cầu nhận đồ, chờ xác minh")))
        audit("Mở yêu cầu nhận", id)
    }

    fun reject(id: String, name: String, sid: String, reason: String, score: Int) {
        val it = item(id) ?: return
        val c = Claim(id, name, sid, now(), false, reason, score, me)
        claims.add(0, c)
        persist { insertClaim(c.toEntity()) }
        updateItem(
            it.copy(
                status = Status.HOLDING,
                log = it.log + LogEntry(now(), "Từ chối yêu cầu của ${name.ifBlank { "người nhận" }}: $reason (khớp $score%)")
            )
        )
        audit("Từ chối yêu cầu", "$id • $sid • $reason")
    }

    fun complete(id: String, name: String, sid: String, score: Int, strokes: List<List<Offset>>) {
        val it = item(id) ?: return
        val sig = saveSignature(id, strokes)
        val t = now()
        val c = Claim(id, name, sid, t, true, "Đã bàn giao", score, me)
        claims.add(0, c)
        val rid = pendingReportId
        val ri = reports.indexOfFirst { it.id == rid }
        if (ri >= 0) {
            val r = reports[ri].copy(resolvedItemId = id)
            reports[ri] = r
            persist { upsertReport(r.toEntity()) }
        }
        pendingReportId = null
        prefill = null
        // hồ sơ phải được ghi trước yêu cầu nhận vì bảng claims có khóa ngoại tới items
        updateItem(
            it.copy(
                status = Status.RETURNED, receiverName = name, receiverId = sid, returnedAt = t,
                signaturePath = sig, matchScore = score,
                log = it.log + listOf(
                    LogEntry(t - 1000, "Xác minh thành công: $name (khớp $score%)"),
                    LogEntry(t, "Bàn giao cho $name ($sid), có chữ ký xác nhận" + if (ri >= 0) " • khép báo mất $rid" else "")
                )
            )
        )
        persist { insertClaim(c.toEntity()) }
        audit("Bàn giao", "$id • $name ($sid) • khớp $score%")
    }

    fun resetDemo() {
        items.clear(); claims.clear(); reports.clear()
        items.addAll(seedItems()); reports.addAll(seedReports())
        val its = items.toList(); val rps = reports.toList()
        persist { replaceAll(its, rps, emptyList()) }
        audit("Khôi phục dữ liệu demo", "${its.size} hồ sơ, ${rps.size} báo mất")
    }

    private fun now() = System.currentTimeMillis()

    private fun persist(block: suspend FindBackDao.() -> Unit) {
        viewModelScope.launch(writer) { dao.block() }
    }

    // ---------- Chữ ký ----------
    private fun saveSignature(id: String, strokes: List<List<Offset>>): String? {
        if (strokes.none { it.size > 1 }) return null
        val all = strokes.flatten()
        val minX = all.minOf { it.x }; val maxX = all.maxOf { it.x }
        val minY = all.minOf { it.y }; val maxY = all.maxOf { it.y }
        val w = (maxX - minX).coerceAtLeast(1f); val h = (maxY - minY).coerceAtLeast(1f)
        val pad = 16f
        val scale = minOf(560f / w, 200f / h, 2.5f)
        val bmp = Bitmap.createBitmap(
            (w * scale + pad * 2).toInt(), (h * scale + pad * 2).toInt(), Bitmap.Config.ARGB_8888
        )
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 60, 48); style = Paint.Style.STROKE
            strokeWidth = 5f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        strokes.forEach { s ->
            if (s.size < 2) return@forEach
            val path = Path()
            s.forEachIndexed { i, o ->
                val x = (o.x - minX) * scale + pad; val y = (o.y - minY) * scale + pad
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            c.drawPath(path, p)
        }
        val f = File(getApplication<Application>().filesDir, "sig_$id.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return f.absolutePath
    }

    // ---------- Thống kê ----------
    data class MonthStats(
        val received: Int, val holding: Int, val verifying: Int, val returned: Int,
        val weekly: List<Int>, val rate: Int
    )

    fun statsFor(year: Int, month: Int): MonthStats {
        fun inMonth(t: Long): Boolean {
            val c = Calendar.getInstance().apply { timeInMillis = t }
            return c.get(Calendar.YEAR) == year && c.get(Calendar.MONTH) == month
        }

        val recv = items.filter { inMonth(it.foundAt) }
        val weekly = IntArray(4)
        recv.forEach {
            val d = Calendar.getInstance().apply { timeInMillis = it.foundAt }.get(Calendar.DAY_OF_MONTH)
            weekly[((d - 1) / 7).coerceAtMost(3)]++
        }
        val returned = items.count { it.returnedAt != null && inMonth(it.returnedAt) }
        val end = Calendar.getInstance().apply {
            set(year, month, 1, 0, 0, 0); add(Calendar.MONTH, 1)
        }.timeInMillis
        val upToEnd = items.filter { it.foundAt < end }
        val rate = if (upToEnd.isEmpty()) 0
        else upToEnd.count { it.returnedAt != null && it.returnedAt < end } * 100 / upToEnd.size
        return MonthStats(
            recv.size,
            recv.count { it.status == Status.HOLDING },
            recv.count { it.status == Status.VERIFYING },
            returned, weekly.toList(), rate
        )
    }

    fun csv(): String {
        val sb = StringBuilder("Mã hồ sơ,Tên đồ,Loại,Nơi nhặt,Thời gian nhặt,Vị trí,Trạng thái,Người nhận,MSSV,Thời gian trả\n")
        items.forEach {
            fun q(s: String?) = "\"" + (s ?: "").replace("\"", "\"\"") + "\""
            sb.append(
                listOf(
                    it.id, q(it.name), q(it.category.label), q(it.foundPlace), fmtFull(it.foundAt), q(it.storage),
                    it.status.label, q(it.receiverName), q(it.receiverId), it.returnedAt?.let(::fmtFull) ?: ""
                ).joinToString(",")
            ).append('\n')
        }
        return sb.toString()
    }

    // ---------- Khởi động: đọc CSDL, tạo dữ liệu mẫu, chuyển dữ liệu bản 2.0 ----------
    private class Snapshot(val items: List<Item>, val claims: List<Claim>, val reports: List<LostReport>, val users: List<User>, val migrated: Int)

    private suspend fun load() {
        val snap = withContext(writer) {
            if (dao.users().isEmpty()) seedUsers().forEach { dao.upsertUser(it.toEntity()) }
            var migrated = 0
            if (dao.countItems() == 0) {
                val legacy = readLegacyJson()
                if (legacy != null) {
                    dao.replaceAll(legacy.first, legacy.second, legacy.third)
                    migrated = legacy.first.size
                    prefs.edit().remove("items").remove("claims").remove("reports").apply()
                    dao.insertAudit(AuditEntity(time = now(), username = "system", action = "Chuyển dữ liệu sang CSDL",
                        detail = "$migrated hồ sơ từ bản 2.0"))
                } else {
                    dao.replaceAll(seedItems(), seedReports(), emptyList())
                }
            }
            Snapshot(
                dao.itemsWithLogs().map { it.toDomain() }, dao.claims().map { it.toDomain() },
                dao.reports().map { it.toDomain() }, dao.users().map { it.toDomain() }, migrated
            )
        }
        items.addAll(snap.items); claims.addAll(snap.claims); reports.addAll(snap.reports); users.addAll(snap.users)
        migratedFromV2 = snap.migrated
        // bản 2.0 chỉ có một tài khoản nhân viên, giữ nguyên phiên đăng nhập cũ
        if (prefs.getBoolean("logged_in", false) && prefs.getString("session", null) == null) {
            prefs.edit().putString("session", DEMO_USER).remove("logged_in").apply()
        }
        currentUser = users.firstOrNull { it.username == prefs.getString("session", null) && it.active }
        ready = true
    }

    /** Đọc dữ liệu JSON mà bản 2.0 lưu trong SharedPreferences (nếu có). */
    private fun readLegacyJson(): Triple<List<Item>, List<LostReport>, List<Claim>>? = runCatching {
        val raw = prefs.getString("items", null) ?: return null
        val arr = JSONArray(raw)
        val its = (0 until arr.length()).map { k ->
            val o = arr.getJSONObject(k)
            fun s(key: String) = if (o.isNull(key)) null else o.getString(key)
            val l = o.getJSONArray("log")
            Item(
                id = o.getString("id"), name = o.getString("name"),
                category = Category.valueOf(o.getString("cat")), foundPlace = o.getString("place"),
                foundAt = o.getLong("foundAt"), storage = o.getString("storage"),
                features = o.getString("features"), photoUri = s("photo"),
                status = Status.valueOf(o.getString("status")),
                log = (0 until l.length()).map { LogEntry(l.getJSONObject(it).getLong("t"), l.getJSONObject(it).getString("x")) },
                receiverName = s("rName"), receiverId = s("rId"),
                returnedAt = if (o.isNull("retAt")) null else o.getLong("retAt"),
                signaturePath = s("sig"),
                matchScore = if (o.isNull("score")) null else o.getInt("score"),
                createdAt = o.getLong("created")
            )
        }
        val ids = its.map { it.id }.toSet()
        val cl = JSONArray(prefs.getString("claims", "[]"))
        val cls = (0 until cl.length()).map { k ->
            val o = cl.getJSONObject(k)
            Claim(o.getString("i"), o.getString("n"), o.getString("s"), o.getLong("t"), o.getBoolean("a"), o.getString("r"), o.getInt("sc"))
        }.filter { it.itemId in ids }
        val rawReports = prefs.getString("reports", null)
        val rps = if (rawReports == null) seedReports() else JSONArray(rawReports).let { rp ->
            (0 until rp.length()).map { k ->
                val o = rp.getJSONObject(k)
                LostReport(o.getString("id"), o.getString("n"), o.getString("s"), o.getString("p"),
                    o.getString("in"), Category.valueOf(o.getString("c")), o.getString("d"), o.getString("pl"),
                    o.getLong("l"), o.getLong("t"), if (o.isNull("r")) null else o.getString("r"))
            }
        }
        Triple(its, rps, cls)
    }.getOrNull()
}

const val DEMO_USER = "tiepnhan"

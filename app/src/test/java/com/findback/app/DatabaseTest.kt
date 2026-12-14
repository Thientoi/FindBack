package com.findback.app

import android.app.Application
import android.os.Looper
import androidx.room.Room
import com.findback.app.data.FindBackDb
import com.findback.app.data.logEntities
import com.findback.app.data.toEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Kiểm thử tầng CSDL Room và phân quyền trên SQLite thật (chạy trong bộ nhớ). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DatabaseTest {
    private lateinit var app: Application
    private lateinit var db: FindBackDb
    private val dao get() = db.dao()

    @Before
    fun setUp() {
        app = RuntimeEnvironment.getApplication() as Application
        app.getSharedPreferences("findback", 0).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(app, FindBackDb::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    private fun newVm() = AppViewModel(app, db).also { vm -> settle { vm.ready } }

    private fun settle(timeoutMs: Long = 5000, cond: () -> Boolean = { false }) {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            shadowOf(Looper.getMainLooper()).idle()
            if (cond()) return
            Thread.sleep(20)
        }
    }

    @Test
    fun firstLaunchSeedsDatabaseWithHashedPasswords() = runBlocking {
        newVm()
        val users = dao.users()
        assertEquals(setOf("admin", "tiepnhan", "sinhvien"), users.map { it.username }.toSet())
        users.forEach { assertNotEquals("123456", it.passwordHash); assertEquals(64, it.passwordHash.length) }
        assertEquals(seedItems().size, dao.countItems())
        assertEquals(seedReports().size, dao.reports().size)
    }

    @Test
    fun deletingItemsCascadesToLogs() = runBlocking {
        val item = seedItems().first()
        dao.saveItem(item.toEntity(), item.logEntities())
        assertEquals(item.log.size, dao.itemsWithLogs().single().logs.size)
        dao.clearItems()
        val left = db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM item_logs").use { it.moveToFirst(); it.getInt(0) }
        assertEquals(0, left)
    }

    @Test
    fun loginChecksPasswordAndLockedAccounts() {
        val vm = newVm()
        assertNotNull(vm.login("admin", "sai-mat-khau"))
        assertNull(vm.login("admin", "admin123"))
        assertEquals(Role.ADMIN, vm.role)
        vm.setActive("tiepnhan", false)
        vm.logout()
        assertEquals("Tài khoản đã bị khóa. Liên hệ quản trị viên.", vm.login("tiepnhan", "123456"))
    }

    @Test
    fun onlyAdminCanCreateStaff() {
        val vm = newVm()
        vm.login("tiepnhan", "123456")
        assertNotNull(vm.addStaff("A", "nhanvien2", "123456", Role.STAFF))
        vm.logout(); vm.login("admin", "admin123")
        assertNull(vm.addStaff("Trần Văn Bình", "binhtv", "matkhau1", Role.STAFF))
        vm.logout()
        assertNull(vm.login("binhtv", "matkhau1"))
        assertEquals(Role.STAFF, vm.role)
    }

    @Test
    fun studentRegistrationRejectsDuplicates() {
        val vm = newVm()
        assertNotNull(vm.registerStudent("Ai đó", "SV-DEMO-01", "aido01", "123456")) // MSSV đã có
        assertNotNull(vm.registerStudent("Ai đó", "SV-9999", "sinhvien", "123456")) // trùng tên đăng nhập
        assertNull(vm.registerStudent("Phạm Gia Bảo", "SV-9999", "giabao", "123456"))
        assertEquals(Role.STUDENT, vm.role)
        assertEquals("SV-9999", vm.currentUser?.studentId)
    }

    @Test
    fun handoverIsPersistedAndAudited() = runBlocking {
        val vm = newVm()
        vm.login("tiepnhan", "123456")
        vm.pendingReportId = "BM-005"
        vm.complete("FB-026", "Nguyễn Minh An", "SV-DEMO-01", 90, emptyList())
        settle(1500)
        val saved = dao.itemsWithLogs().first { it.item.id == "FB-026" }
        assertEquals(Status.RETURNED.name, saved.item.status)
        assertTrue(saved.logs.any { it.actor == "tiepnhan" && it.text.startsWith("Bàn giao") })
        assertEquals("FB-026", dao.reports().first { it.id == "BM-005" }.resolvedItemId)
        assertEquals(1, dao.claims().count { it.accepted && it.itemId == "FB-026" })
        val audit = dao.auditFlow(20).first()
        assertTrue(audit.any { it.action == "Bàn giao" && it.username == "tiepnhan" })

        // mở lại app: dữ liệu đọc từ CSDL, không tạo lại dữ liệu mẫu
        val again = newVm()
        assertEquals(Status.RETURNED, again.item("FB-026")?.status)
        assertFalse(again.openReports().any { it.id == "BM-005" })
    }

    @Test
    fun studentSeesOwnReportsOnly() {
        val vm = newVm()
        vm.login("sinhvien", "123456")
        assertEquals(listOf("BM-005"), vm.myReports().map { it.id })
    }

    @Test
    fun migratesVersion2JsonIntoDatabase() = runBlocking {
        val item = seedItems().first { it.id == "FB-026" }
        val json = """[{"id":"${item.id}","name":"${item.name}","cat":"KEY","place":"Sảnh A","foundAt":${item.foundAt},
            "storage":"${item.storage}","features":"03 chìa","photo":null,"status":"HOLDING",
            "log":[{"t":${item.foundAt},"x":"Tiếp nhận"}],"rName":null,"rId":null,"retAt":null,"sig":null,"score":null,
            "created":${item.createdAt}}]"""
        app.getSharedPreferences("findback", 0).edit().putString("items", json).putBoolean("logged_in", true).commit()
        val vm = newVm()
        assertEquals(1, vm.migratedFromV2)
        assertEquals(listOf("FB-026"), dao.itemsWithLogs().map { it.item.id })
        assertNull(app.getSharedPreferences("findback", 0).getString("items", null))
        assertEquals("tiepnhan", vm.currentUser?.username) // giữ phiên đăng nhập của bản 2.0
    }
}

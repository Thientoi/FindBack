package com.findback.app

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import com.findback.app.data.FindBackDb
import com.findback.app.ui.AccountScreen
import com.findback.app.ui.AdminScreen
import com.findback.app.ui.AssistantScreen
import com.findback.app.ui.DetailScreen
import com.findback.app.ui.FindBackTheme
import com.findback.app.ui.HomeScreen
import com.findback.app.ui.LockersScreen
import com.findback.app.ui.LoginScreen
import com.findback.app.ui.ReceiptScreen
import com.findback.app.ui.RegisterScreen
import com.findback.app.ui.ReportsScreen
import com.findback.app.ui.SplashScreen
import com.findback.app.ui.StatsScreen
import com.findback.app.ui.StudentHomeScreen
import com.findback.app.ui.StudentSearchScreen
import com.findback.app.ui.VerifyScreen
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Dựng từng màn hình trên JVM và lưu ảnh vào app/screenshots để xem lại giao diện. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
class ScreenshotTest {
    @get:Rule
    val compose = createComposeRule()
    private lateinit var db: FindBackDb
    private lateinit var vm: AppViewModel

    @Before
    fun setUp() {
        val app = RuntimeEnvironment.getApplication() as Application
        app.getSharedPreferences("findback", 0).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(app, FindBackDb::class.java).build()
        vm = AppViewModel(app, db)
        settleUntil { vm.ready }
    }

    @After
    fun tearDown() = db.close()

    /** Chạy hàng đợi luồng chính cho tới khi điều kiện đúng (CSDL đọc/ghi ở luồng nền). */
    private fun settleUntil(timeoutMs: Long = 5000, cond: () -> Boolean = { false }) {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            shadowOf(Looper.getMainLooper()).idle()
            if (cond()) return
            Thread.sleep(20)
        }
    }

    private fun login(user: String, pass: String = "123456") {
        check(vm.login(user, pass) == null)
    }

    private fun capture(name: String) {
        compose.mainClock.advanceTimeBy(1500)
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/$name.png")
    }

    private fun shot(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
        compose.setContent {
            FindBackTheme(dark = dark) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
            }
        }
        capture(name)
    }

    private val staffHome: @Composable () -> Unit = { HomeScreen(vm, {}, {}, {}, {}, {}, {}) }

    @Test fun s00_splash() {
        compose.mainClock.autoAdvance = false
        compose.setContent { FindBackTheme(dark = false) { SplashScreen {} } }
        compose.mainClock.advanceTimeBy(1200)
        compose.onRoot().captureRoboImage("screenshots/00_splash.png")
    }

    @Test fun s01_login() = shot("01_login") { LoginScreen(vm, {}, {}) }

    @Test fun s01b_register() = shot("01b_register") { RegisterScreen(vm, {}, {}) }

    @Test fun s02_home() { login("tiepnhan"); shot("02_home", content = staffHome) }

    @Test fun s02b_home_dark() { login("tiepnhan"); shot("02b_home_dark", dark = true, content = staffHome) }

    @Test fun s03_reports() { login("tiepnhan"); shot("03_reports") { ReportsScreen(vm, {}, {}, {}) } }

    @Test fun s04_verify_prefilled() {
        login("tiepnhan")
        vm.startFromSuggestion(vm.suggestions().first { it.item.id == "FB-026" })
        shot("04_verify_prefilled") { VerifyScreen(vm, "FB-026", {}, {}, {}) }
    }

    @Config(qualifiers = "w393dp-h1500dp-xxhdpi")
    @Test fun s05_detail_qr() {
        login("tiepnhan"); vm.openClaim("FB-026")
        shot("05_detail_qr") { DetailScreen(vm, "FB-026", {}, {}, {}) }
    }

    @Test fun s06_receipt() {
        login("tiepnhan")
        vm.pendingReportId = "BM-005"
        val sig = (0..40).map { i -> Offset(20f + i * 9f, 60f + 30f * kotlin.math.sin(i / 3.0).toFloat()) }
        vm.complete("FB-026", "Nguyễn Minh An", "SV-DEMO-01", 92, listOf(sig))
        shot("06_receipt") { ReceiptScreen(vm, "FB-026", {}, {}) }
    }

    @Config(qualifiers = "w393dp-h1700dp-xxhdpi")
    @Test fun s07_stats_heatmap() { login("tiepnhan"); shot("07_stats_heatmap") { StatsScreen(vm) {} } }

    @Test fun s08_lockers() { login("tiepnhan"); shot("08_lockers") { LockersScreen(vm, {}, {}) } }

    @Test fun s09_assistant() {
        login("tiepnhan")
        shot("09_assistant_start") { AssistantScreen(vm, {}, {}) }
        compose.onNodeWithText("Món nào quá hạn?").performClick()
        compose.mainClock.advanceTimeBy(1200); compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("có ai nhặt được ví nâu ở căng tin không")
        compose.onNodeWithContentDescription("Gửi").performClick()
        compose.mainClock.advanceTimeBy(1200); compose.waitForIdle()
        compose.onRoot().captureRoboImage("screenshots/09_assistant.png")
    }

    // ----- vai trò sinh viên -----
    @Test fun s10_student_home() { login("sinhvien"); shot("10_student_home") { StudentHomeScreen(vm) {} } }

    @Test fun s11_student_search() { login("sinhvien"); shot("11_student_search") { StudentSearchScreen(vm) {} } }

    @Test fun s12_student_account() { login("sinhvien"); shot("12_student_account") { AccountScreen(vm, null) } }

    // ----- vai trò quản trị -----
    @Test fun s13_admin_accounts() {
        login("admin", "admin123")
        vm.addStaff("Trần Văn Bình", "binhtv", "matkhau1", Role.STAFF)
        vm.setActive("binhtv", false)
        shot("13_admin_accounts") { AdminScreen(vm) }
    }

    @Test fun s14_admin_audit() {
        login("tiepnhan"); vm.openClaim("FB-026"); vm.logout()
        login("admin", "admin123")
        vm.addStaff("Trần Văn Bình", "binhtv", "matkhau1", Role.STAFF)
        compose.setContent { FindBackTheme(dark = false) { Surface(Modifier.fillMaxSize()) { AdminScreen(vm) } } }
        compose.onNodeWithText("Nhật ký").performClick()
        settleUntil(800)
        capture("14_admin_audit")
    }

    @Config(qualifiers = "w393dp-h1200dp-xxhdpi")
    @Test fun s15_admin_db() {
        login("admin", "admin123")
        compose.setContent { FindBackTheme(dark = false) { Surface(Modifier.fillMaxSize()) { AdminScreen(vm) } } }
        compose.onNodeWithText("CSDL").performClick()
        settleUntil(800)
        capture("15_admin_db")
    }
}

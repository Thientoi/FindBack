package com.findback.app

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Chạy MainActivity thật: màn chào → đăng nhập theo từng vai trò → đúng thanh điều hướng. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h852dp-xxhdpi")
class AppFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun waitFor(text: String, substring: Boolean = false) =
        rule.waitUntil(10_000) { rule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty() }

    private fun loginAs(chip: String) {
        waitFor("Đăng nhập")
        rule.onNode(hasText(chip) and hasClickAction()).performClick()
        rule.onNode(hasText("Đăng nhập") and hasClickAction()).performClick()
    }

    @Test
    fun eachRoleLandsOnItsOwnScreens() {
        // sinh viên: thấy "Đồ của tôi", không có tab nghiệp vụ của nhân viên
        loginAs("Sinh viên")
        waitFor("Chào, An", substring = true)
        rule.onNodeWithText("Tìm đồ").assertExists()
        check(rule.onAllNodesWithText("Thống kê").fetchSemanticsNodes().isEmpty())
        rule.onRoot().captureRoboImage("screenshots/20_app_student.png")

        rule.onNode(hasText("Tài khoản") and hasClickAction()).performClick()
        waitFor("Đăng xuất")
        rule.onNode(hasText("Đăng xuất") and hasClickAction()).performClick()

        // quản trị viên: có thêm tab Quản trị
        loginAs("Quản trị")
        waitFor("Hồ sơ thất lạc")
        rule.onNode(hasText("Quản trị") and hasClickAction()).performClick()
        waitFor("Quản trị hệ thống")
        rule.onRoot().captureRoboImage("screenshots/21_app_admin.png")

        // nhân viên: có tab Tủ, không có tab Quản trị
        rule.onNode(hasText("Hồ sơ") and hasClickAction()).performClick()
        waitFor("Hồ sơ thất lạc")
        rule.onNode(hasContentDescription("Thêm")).performClick()
        rule.onNode(hasText("Đăng xuất") and hasClickAction()).performClick()
        loginAs("Nhân viên")
        waitFor("Hồ sơ thất lạc")
        rule.onNodeWithText("Tủ").assertExists()
        check(rule.onAllNodesWithText("Quản trị").fetchSemanticsNodes().none())
        rule.onRoot().captureRoboImage("screenshots/22_app_staff.png")
    }
}

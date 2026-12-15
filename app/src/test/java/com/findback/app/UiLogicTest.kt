package com.findback.app

import android.app.Application
import android.os.Looper
import androidx.room.Room
import com.findback.app.data.FindBackDb
import com.findback.app.ui.answer
import com.findback.app.ui.matchesPublic
import com.findback.app.ui.matchesQuery
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Calendar

/** Kiểm thử nghiệp vụ giao diện phần tìm kiếm, bộ lọc, trợ lý offline, theme và tủ lưu giữ. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UiLogicTest {
    private lateinit var app: Application
    private lateinit var db: FindBackDb
    private lateinit var vm: AppViewModel

    @Before
    fun setUp() {
        app = RuntimeEnvironment.getApplication() as Application
        app.getSharedPreferences("findback", 0).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(app, FindBackDb::class.java).build()
        vm = AppViewModel(app, db)
        val end = System.currentTimeMillis() + 5000
        while (!vm.ready && System.currentTimeMillis() < end) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
        check(vm.ready)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun staffSearchMatchesWithoutDiacriticsIncludingHiddenFields() {
        val keys = vm.item("FB-026")!!
        assertTrue(matchesQuery(keys, "chum chia sanh a"))
        assertTrue(matchesQuery(keys, "cham son do"))
        assertTrue(matchesQuery(keys, "fb-026"))
        assertTrue(matchesQuery(keys, "tu a ngan 02"))
        assertFalse(matchesQuery(keys, "dien thoai"))
    }

    @Test
    fun studentSearchHidesFeaturesAndStorageLocation() {
        val keys = vm.item("FB-026")!!
        assertTrue(matchesPublic(keys, "chum chia sanh a"))
        assertFalse(matchesPublic(keys, "cham son do"))
        assertFalse(matchesPublic(keys, "ngan 02"))
    }

    @Test
    fun offlineAssistantAnswersRecordOverdueLockerAndFreeTextQueries() {
        val byCode = answer(vm, "kiem tra fb 026")
        assertEquals(listOf("FB-026"), byCode.itemIds)
        assertTrue(byCode.text.contains("Tủ A"))

        val missing = answer(vm, "FB-999")
        assertTrue(missing.itemIds.isEmpty())

        val overdue = answer(vm, "mon nao qua han?")
        assertTrue("FB-022" in overdue.itemIds)

        val lockers = answer(vm, "tu nao con trong?")
        val expectedFree = CABINETS.size * SLOTS_PER_CABINET - vm.occupiedSlots().size
        assertTrue(lockers.text.contains("Còn $expectedFree ngăn trống"))

        val match = answer(vm, "goi y ghep doi")
        assertTrue("FB-026" in match.itemIds)

        val freeText = answer(vm, "co ai nhat duoc vi nau o cang tin khong")
        assertTrue("FB-031" in freeText.itemIds)
    }

    @Test
    fun darkModePreferenceAndMonthlyStatsWork() {
        assertFalse(vm.darkMode)
        vm.toggleDark()
        assertTrue(vm.darkMode)
        assertTrue(app.getSharedPreferences("findback", 0).getBoolean("dark", false))

        val cal = Calendar.getInstance()
        val stats = vm.statsFor(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH))
        assertTrue(stats.received > 0)
        assertEquals(stats.received, stats.weekly.sum())
        assertTrue(stats.holding + stats.verifying <= stats.received)
        assertTrue(stats.rate in 0..100)
    }
}

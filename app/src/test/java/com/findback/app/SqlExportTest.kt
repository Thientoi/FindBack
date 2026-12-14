package com.findback.app

import android.app.Application
import android.database.Cursor
import android.os.Looper
import androidx.room.Room
import com.findback.app.data.FindBackDb
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/**
 * Xuất cấu trúc CSDL và dữ liệu mẫu ra thư mục sql/ ở gốc dự án.
 * Câu CREATE lấy thẳng từ sqlite_master nên luôn khớp với các @Entity của Room.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SqlExportTest {
    private lateinit var app: Application
    private lateinit var db: FindBackDb

    @Before
    fun setUp() {
        app = RuntimeEnvironment.getApplication() as Application
        app.getSharedPreferences("findback", 0).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(app, FindBackDb::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun exportSchemaAndSeedData() {
        val vm = AppViewModel(app, db)
        val end = System.currentTimeMillis() + 5000
        while (!vm.ready && System.currentTimeMillis() < end) {
            shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(20)
        }

        val sql = db.openHelper.readableDatabase
        val objects = mutableListOf<Triple<String, String, String>>() // type, name, sql
        sql.query(
            "SELECT type, name, sql FROM sqlite_master WHERE sql IS NOT NULL " +
                "AND name NOT LIKE 'sqlite_%' AND name NOT IN ('android_metadata', 'room_master_table') " +
                "ORDER BY CASE type WHEN 'table' THEN 0 ELSE 1 END, rowid"
        ).use { c -> while (c.moveToNext()) objects += Triple(c.getString(0), c.getString(1), c.getString(2)) }

        val order = listOf("users", "items", "item_logs", "claims", "lost_reports", "audit_log")
        assertEquals(order.toSet(), objects.filter { it.first == "table" }.map { it.second }.toSet())

        val schema = StringBuilder()
        schema.appendLine("-- FindBack 3.0 - cấu trúc CSDL SQLite (file findback.db trên điện thoại)")
        schema.appendLine("-- Sinh tự động bởi SqlExportTest từ các @Entity Room trong data/FindBackDb.kt")
        schema.appendLine("PRAGMA foreign_keys = ON;")
        schema.appendLine()
        order.forEach { t ->
            objects.filter { it.second == t || (it.first == "index" && it.third.contains("ON `$t`")) }
                .forEach { schema.appendLine(it.third + ";") }
            schema.appendLine()
        }

        val data = StringBuilder()
        data.appendLine("-- FindBack 3.0 - dữ liệu mẫu lúc mở app lần đầu (3 tài khoản, hồ sơ đồ, báo mất)")
        data.appendLine("-- Mật khẩu đã băm SHA-256: admin/admin123, tiepnhan/123456, sinhvien/123456")
        data.appendLine("-- Thời gian lưu dạng epoch milliseconds")
        data.appendLine("PRAGMA foreign_keys = ON;")
        data.appendLine("BEGIN TRANSACTION;")
        order.forEach { t ->
            data.appendLine()
            data.appendLine("-- $t")
            sql.query("SELECT * FROM `$t`").use { c ->
                val cols = c.columnNames.joinToString(", ") { "`$it`" }
                while (c.moveToNext()) {
                    val values = (0 until c.columnCount).joinToString(", ") { literal(c, it) }
                    data.appendLine("INSERT INTO `$t` ($cols) VALUES ($values);")
                }
            }
        }
        data.appendLine("COMMIT;")

        val dir = File("../sql").apply { mkdirs() }
        File(dir, "findback_schema.sql").writeText(schema.toString())
        File(dir, "findback_data.sql").writeText(data.toString())
    }

    private fun literal(c: Cursor, i: Int): String = when (c.getType(i)) {
        Cursor.FIELD_TYPE_NULL -> "NULL"
        Cursor.FIELD_TYPE_INTEGER -> c.getLong(i).toString()
        Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i).toString()
        else -> "'" + c.getString(i).replace("'", "''") + "'"
    }
}

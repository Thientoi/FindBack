package com.findback.app.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import com.findback.app.AuditEntry
import com.findback.app.Category
import com.findback.app.Claim
import com.findback.app.Item
import com.findback.app.LogEntry
import com.findback.app.LostReport
import com.findback.app.Role
import com.findback.app.Status
import com.findback.app.User
import kotlinx.coroutines.flow.Flow

// =====================================================================
//  CSDL SQLite (Room) của FindBack – 6 bảng
//  users ─┐                 items ──< item_logs
//         └─< audit_log       └───< claims
//  lost_reports (resolved_item_id → items.id)
// =====================================================================

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val username: String,
    @ColumnInfo(name = "full_name") val fullName: String,
    val role: String,
    @ColumnInfo(name = "student_id") val studentId: String?,
    @ColumnInfo(name = "password_hash") val passwordHash: String,
    val active: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Entity(tableName = "items", indices = [Index("status"), Index("storage")])
data class ItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    @ColumnInfo(name = "found_place") val foundPlace: String,
    @ColumnInfo(name = "found_at") val foundAt: Long,
    val storage: String,
    val features: String,
    @ColumnInfo(name = "photo_uri") val photoUri: String?,
    val status: String,
    @ColumnInfo(name = "receiver_name") val receiverName: String?,
    @ColumnInfo(name = "receiver_id") val receiverId: String?,
    @ColumnInfo(name = "returned_at") val returnedAt: Long?,
    @ColumnInfo(name = "signature_path") val signaturePath: String?,
    @ColumnInfo(name = "match_score") val matchScore: Int?,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Entity(
    tableName = "item_logs",
    foreignKeys = [ForeignKey(ItemEntity::class, ["id"], ["item_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("item_id")]
)
data class LogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "item_id") val itemId: String,
    val time: Long,
    val text: String,
    val actor: String
)

@Entity(
    tableName = "claims",
    foreignKeys = [ForeignKey(ItemEntity::class, ["id"], ["item_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("item_id"), Index("student_id")]
)
data class ClaimEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "item_id") val itemId: String,
    val name: String,
    @ColumnInfo(name = "student_id") val studentId: String,
    val time: Long,
    val accepted: Boolean,
    val reason: String,
    val score: Int,
    val staff: String
)

@Entity(tableName = "lost_reports", indices = [Index("student_id"), Index("resolved_item_id")])
data class ReportEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "student_id") val studentId: String,
    val phone: String,
    @ColumnInfo(name = "item_name") val itemName: String,
    val category: String,
    val description: String,
    val place: String,
    @ColumnInfo(name = "lost_at") val lostAt: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "resolved_item_id") val resolvedItemId: String?,
    @ColumnInfo(name = "by_student") val byStudent: Boolean
)

@Entity(tableName = "audit_log", indices = [Index("time"), Index("username")])
data class AuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val time: Long,
    val username: String,
    val action: String,
    val detail: String
)

/** Hồ sơ kèm toàn bộ nhật ký xử lý (quan hệ 1-n). */
data class ItemWithLogs(
    @Embedded val item: ItemEntity,
    @Relation(parentColumn = "id", entityColumn = "item_id") val logs: List<LogEntity>
)

/** Kết quả truy vấn GROUP BY cho màn quản trị. */
data class CountRow(val label: String, val total: Int)

@Dao
abstract class FindBackDao {
    // ----- hồ sơ -----
    @Transaction
    @Query("SELECT * FROM items ORDER BY found_at DESC")
    abstract suspend fun itemsWithLogs(): List<ItemWithLogs>

    @Upsert abstract suspend fun upsertItem(e: ItemEntity)
    @Insert abstract suspend fun insertLogs(l: List<LogEntity>)
    @Query("DELETE FROM item_logs WHERE item_id = :id") abstract suspend fun clearLogs(id: String)

    /** Ghi hồ sơ và nhật ký trong cùng một giao dịch để không bao giờ lệch nhau. */
    @Transaction
    open suspend fun saveItem(e: ItemEntity, logs: List<LogEntity>) {
        upsertItem(e); clearLogs(e.id); insertLogs(logs)
    }

    // ----- yêu cầu nhận đồ -----
    @Query("SELECT * FROM claims ORDER BY time DESC") abstract suspend fun claims(): List<ClaimEntity>
    @Insert abstract suspend fun insertClaim(c: ClaimEntity)

    // ----- báo mất -----
    @Query("SELECT * FROM lost_reports ORDER BY created_at DESC") abstract suspend fun reports(): List<ReportEntity>
    @Upsert abstract suspend fun upsertReport(r: ReportEntity)

    // ----- tài khoản -----
    @Query("SELECT * FROM users ORDER BY role, username") abstract suspend fun users(): List<UserEntity>
    @Upsert abstract suspend fun upsertUser(u: UserEntity)

    // ----- nhật ký thao tác -----
    @Insert abstract suspend fun insertAudit(a: AuditEntity)
    @Query("SELECT * FROM audit_log ORDER BY time DESC, id DESC LIMIT :limit")
    abstract fun auditFlow(limit: Int): Flow<List<AuditEntity>>

    // ----- thống kê bằng SQL -----
    @Query("SELECT status AS label, COUNT(*) AS total FROM items GROUP BY status")
    abstract fun itemsByStatus(): Flow<List<CountRow>>

    @Query("SELECT username AS label, COUNT(*) AS total FROM audit_log GROUP BY username ORDER BY total DESC")
    abstract fun actionsByUser(): Flow<List<CountRow>>

    @Query("SELECT COUNT(*) FROM items") abstract suspend fun countItems(): Int

    // ----- khôi phục dữ liệu demo -----
    @Query("DELETE FROM items") abstract suspend fun clearItems()
    @Query("DELETE FROM lost_reports") abstract suspend fun clearReports()
    @Query("DELETE FROM claims") abstract suspend fun clearClaims()

    @Transaction
    open suspend fun replaceAll(items: List<Item>, reports: List<LostReport>, claims: List<Claim>) {
        clearClaims(); clearItems(); clearReports() // item_logs tự xoá theo ON DELETE CASCADE
        items.forEach { saveItem(it.toEntity(), it.logEntities()) }
        reports.forEach { upsertReport(it.toEntity()) }
        claims.forEach { insertClaim(it.toEntity()) }
    }
}

@Database(
    entities = [UserEntity::class, ItemEntity::class, LogEntity::class, ClaimEntity::class, ReportEntity::class, AuditEntity::class],
    version = 1, exportSchema = false
)
abstract class FindBackDb : RoomDatabase() {
    abstract fun dao(): FindBackDao

    companion object {
        @Volatile private var instance: FindBackDb? = null

        fun get(ctx: Context): FindBackDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(ctx.applicationContext, FindBackDb::class.java, "findback.db")
                .build().also { instance = it }
        }
    }
}

// ---------- Chuyển đổi bảng ↔ mô hình ----------
fun ItemWithLogs.toDomain() = Item(
    id = item.id, name = item.name, category = Category.valueOf(item.category), foundPlace = item.foundPlace,
    foundAt = item.foundAt, storage = item.storage, features = item.features, photoUri = item.photoUri,
    status = Status.valueOf(item.status),
    log = logs.sortedWith(compareBy({ it.time }, { it.id })).map { LogEntry(it.time, it.text, it.actor) },
    receiverName = item.receiverName, receiverId = item.receiverId, returnedAt = item.returnedAt,
    signaturePath = item.signaturePath, matchScore = item.matchScore, createdAt = item.createdAt
)

fun Item.toEntity() = ItemEntity(
    id, name, category.name, foundPlace, foundAt, storage, features, photoUri, status.name,
    receiverName, receiverId, returnedAt, signaturePath, matchScore, createdAt
)

fun Item.logEntities() = log.map { LogEntity(itemId = id, time = it.time, text = it.text, actor = it.actor) }

fun ClaimEntity.toDomain() = Claim(itemId, name, studentId, time, accepted, reason, score, staff)
fun Claim.toEntity() = ClaimEntity(itemId = itemId, name = name, studentId = studentId, time = time,
    accepted = accepted, reason = reason, score = score, staff = staff)

fun ReportEntity.toDomain() = LostReport(id, name, studentId, phone, itemName, Category.valueOf(category),
    description, place, lostAt, createdAt, resolvedItemId, byStudent)
fun LostReport.toEntity() = ReportEntity(id, name, studentId, phone, itemName, category.name, description,
    place, lostAt, createdAt, resolvedItemId, byStudent)

fun UserEntity.toDomain() = User(username, fullName, Role.valueOf(role), studentId, passwordHash, active, createdAt)
fun User.toEntity() = UserEntity(username, fullName, role.name, studentId, passwordHash, active, createdAt)

fun AuditEntity.toDomain() = AuditEntry(id, time, username, action, detail)

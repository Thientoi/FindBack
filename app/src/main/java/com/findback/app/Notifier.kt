package com.findback.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Thông báo cục bộ khi hệ thống ghép được báo mất với một hồ sơ đang lưu giữ. */
object Notifier {
    private const val CHANNEL = "matches"
    const val EXTRA_ROUTE = "route"

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Ghép đôi đồ thất lạc", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Báo khi một món đồ đang lưu giữ khớp với báo mất của sinh viên"
                }
            )
        }
    }

    fun matchFound(ctx: Context, s: Suggestion) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(ctx)
        val open = PendingIntent.getActivity(
            ctx, s.report.id.hashCode(),
            Intent(ctx, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(EXTRA_ROUTE, "reports"),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_findback)
            .setContentTitle("Có thể đã tìm thấy đồ của ${s.report.name}")
            .setContentText("${s.report.id} ↔ ${s.item.id} ${s.item.name} • khớp ${s.score}%")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "${s.report.id} (${s.report.itemName}) khớp ${s.score}% với hồ sơ ${s.item.id} – ${s.item.name}, " +
                        "đang ở ${s.item.storage}.\n${s.reasons.joinToString(" • ")}"
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(s.report.id.hashCode(), n) }
    }
}

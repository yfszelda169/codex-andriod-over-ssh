package com.codex.remote

import android.Manifest
import android.annotation.SuppressLint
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
import com.codex.remote.i18n.AppLanguage
import com.codex.remote.i18n.translateForLanguage

class RemoteNotifier(private val context: Context) {
    init {
        createChannels(AppLanguage.SYSTEM)
    }

    @SuppressLint("MissingPermission")
    fun notifyTurnComplete(
        threadId: String,
        threadTitle: String,
        summary: String,
        language: AppLanguage = AppLanguage.SYSTEM,
    ) {
        if (!canNotify()) return
        createChannels(language)
        val title = translateForLanguage(context, language, "Codex 任务已完成")
        val content = threadTitle.ifBlank { translateForLanguage(context, language, "远端任务") }
        val notification = NotificationCompat.Builder(context, TASK_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_splash_mark)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    buildString {
                        append(content)
                        summary.trim().takeIf(String::isNotBlank)?.let {
                            append("\n\n")
                            append(it.take(220))
                        }
                    },
                ),
            )
            .setContentIntent(openThreadIntent(threadId, turnNotificationId(threadId)))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(turnNotificationId(threadId), notification)
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyApprovalRequired(
        threadId: String,
        threadTitle: String,
        detail: String,
        language: AppLanguage = AppLanguage.SYSTEM,
    ) {
        if (!canNotify()) return
        createChannels(language)
        val notification = NotificationCompat.Builder(context, APPROVAL_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_splash_mark)
            .setContentTitle(translateForLanguage(context, language, "Codex 需要你的确认"))
            .setContentText(
                threadTitle.ifBlank {
                    detail.ifBlank { translateForLanguage(context, language, "远端任务正在等待审批") }
                },
            )
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    listOf(threadTitle, detail)
                        .filter(String::isNotBlank)
                        .joinToString("\n\n")
                        .take(320),
                ),
            )
            .setContentIntent(openThreadIntent(threadId, approvalNotificationId(threadId)))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(approvalNotificationId(threadId), notification)
        }
    }

    fun clearThread(threadId: String) {
        NotificationManagerCompat.from(context).cancel(turnNotificationId(threadId))
        NotificationManagerCompat.from(context).cancel(approvalNotificationId(threadId))
    }

    private fun canNotify(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun openThreadIntent(threadId: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_THREAD
            putExtra(EXTRA_THREAD_ID, threadId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createChannels(language: AppLanguage) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                TASK_CHANNEL_ID,
                translateForLanguage(context, language, "任务完成"),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = translateForLanguage(context, language, "远端任务完成后的提醒")
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                APPROVAL_CHANNEL_ID,
                translateForLanguage(context, language, "需要审批"),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = translateForLanguage(context, language, "远端 Codex 等待确认或输入时提醒")
            },
        )
    }

    private fun turnNotificationId(threadId: String): Int = 5000 + (threadId.hashCode() and 0x0FFF)

    private fun approvalNotificationId(threadId: String): Int = 10000 + (threadId.hashCode() and 0x0FFF)

    companion object {
        const val ACTION_OPEN_THREAD = "com.codex.remote.action.OPEN_THREAD"
        const val EXTRA_THREAD_ID = "com.codex.remote.extra.THREAD_ID"
        private const val TASK_CHANNEL_ID = "codex_remote_tasks"
        private const val APPROVAL_CHANNEL_ID = "codex_remote_approvals"
    }
}

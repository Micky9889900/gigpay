package com.frostcoregames.gigpay.domain

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.frostcoregames.gigpay.MainActivity
import com.frostcoregames.gigpay.R
import com.frostcoregames.gigpay.data.GigRepository
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

object GigNotificationDecisionEngine {
    fun hasShiftOnDate(state: GigAppState, date: LocalDate, zone: ZoneId): Boolean =
        state.shifts.any { Instant.ofEpochMilli(it.startEpochMillis).atZone(zone).toLocalDate() == date }

    fun shouldSendDailyLogReminder(state: GigAppState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean {
        if (!state.profile.dailyReminderEnabled) return false
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        return !hasShiftOnDate(state, today, zone)
    }

    fun shouldSendStreakAtRisk(state: GigAppState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean {
        if (!state.profile.streakReminderEnabled) return false
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        if (hasShiftOnDate(state, today, zone)) return false
        return hasShiftOnDate(state, today.minusDays(1), zone)
    }

    fun shouldCelebrateGoalReached(
        previousTodayNet: Double,
        newTodayNet: Double,
        profile: DriverProfile
    ): Boolean {
        if (!profile.goalReachedAlertEnabled) return false
        val goal = profile.dailyProfitGoal.coerceAtLeast(1.0)
        return previousTodayNet < goal && newTodayNet >= goal
    }

    fun nextDailyTriggerMs(hour: Int, minute: Int, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val now = Instant.ofEpochMilli(nowMs).atZone(zone)
        var target = now.toLocalDate().atTime(LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))).atZone(zone)
        if (target.toInstant().toEpochMilli() <= nowMs) {
            target = target.plusDays(1)
        }
        return target.toInstant().toEpochMilli()
    }

    fun nextSundaySummaryTriggerMs(nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val now = Instant.ofEpochMilli(nowMs).atZone(zone)
        val sun = now.toLocalDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        var target = sun.atTime(LocalTime.of(19, 0)).atZone(zone)
        if (target.toInstant().toEpochMilli() <= nowMs) {
            target = target.plusWeeks(1)
        }
        return target.toInstant().toEpochMilli()
    }
}

object GigNotificationScheduler {
    const val CHANNEL_ID = "gigpay_driver_alerts"
    const val EXTRA_TYPE = "notif_type"
    const val TYPE_DAILY = "daily_log"
    const val TYPE_STREAK = "streak_risk"
    const val TYPE_WEEKLY = "weekly_summary"

    fun ensureChannel(context: Context) {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val ch = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        mgr.createNotificationChannel(ch)
    }

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    fun scheduleAll(context: Context, profile: DriverProfile) {
        ensureChannel(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        scheduleOne(context, am, 2001, TYPE_DAILY, profile.dailyReminderEnabled,
            GigNotificationDecisionEngine.nextDailyTriggerMs(profile.dailyReminderHour, profile.dailyReminderMinute, now))
        scheduleOne(context, am, 2002, TYPE_STREAK, profile.streakReminderEnabled,
            GigNotificationDecisionEngine.nextDailyTriggerMs(20, 30, now))
        scheduleOne(context, am, 2003, TYPE_WEEKLY, profile.weeklySummaryEnabled,
            GigNotificationDecisionEngine.nextSundaySummaryTriggerMs(now))
    }

    private fun scheduleOne(context: Context, am: AlarmManager, reqCode: Int, type: String, enabled: Boolean, triggerMs: Long) {
        val intent = Intent(context, GigNotificationReceiver::class.java).putExtra(EXTRA_TYPE, type)
        val pi = PendingIntent.getBroadcast(
            context, reqCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
        if (enabled) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        }
    }

    fun postNow(context: Context, id: Int, title: String, body: String) {
        if (!canPost(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(context, id, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_break)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        mgr.notify(id, n)
    }
}

class GigNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(GigNotificationScheduler.EXTRA_TYPE) ?: return
        val repo = GigRepository(context.applicationContext)
        val state = repo.load()
        val now = System.currentTimeMillis()
        when (type) {
            GigNotificationScheduler.TYPE_DAILY -> {
                if (GigNotificationDecisionEngine.shouldSendDailyLogReminder(state, now)) {
                    GigNotificationScheduler.postNow(
                        context, 3001,
                        context.getString(R.string.notif_daily_title),
                        context.getString(R.string.notif_daily_body)
                    )
                }
            }
            GigNotificationScheduler.TYPE_STREAK -> {
                if (GigNotificationDecisionEngine.shouldSendStreakAtRisk(state, now)) {
                    GigNotificationScheduler.postNow(
                        context, 3002,
                        context.getString(R.string.notif_streak_title),
                        context.getString(R.string.notif_streak_body)
                    )
                }
            }
            GigNotificationScheduler.TYPE_WEEKLY -> {
                val summary = ProfitEngine.computePeriodSummary(state.shifts, state.expenses, state.profile, TimeRange.WEEK_7D, now)
                if (summary.shiftCount > 0) {
                    val netStr = Countries.formatMoney(summary.netProfit, state.profile.currencyCode)
                    val hrStr = Countries.formatMoney(summary.netPerHour, state.profile.currencyCode)
                    GigNotificationScheduler.postNow(
                        context, 3003,
                        context.getString(R.string.notif_weekly_title),
                        context.getString(R.string.notif_weekly_body, netStr, hrStr)
                    )
                }
            }
        }
        GigNotificationScheduler.scheduleAll(context, state.profile)
    }
}

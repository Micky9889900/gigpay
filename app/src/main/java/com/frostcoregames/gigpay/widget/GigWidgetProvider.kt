package com.frostcoregames.gigpay.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.frostcoregames.gigpay.MainActivity
import com.frostcoregames.gigpay.R
import com.frostcoregames.gigpay.data.GigRepository
import com.frostcoregames.gigpay.domain.Countries
import com.frostcoregames.gigpay.domain.ProfitEngine

class GigWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context)
    }

    companion object {
        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, GigWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val state = GigRepository(context).load()
            val goal = ProfitEngine.computeGoalProgress(state.shifts, state.expenses, state.profile)
            val netStr = Countries.formatMoney(goal.todayNet, state.profile.currencyCode)
            val pct = (goal.dailyProgress * 100).toInt().coerceIn(0, 999)

            val launchIntent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(context, 0, launchIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_gig)
                views.setTextViewText(R.id.widget_net_value, netStr)
                views.setTextViewText(R.id.widget_goal_pct, "Goal: $pct%")
                views.setOnClickPendingIntent(R.id.widget_root, pi)
                mgr.updateAppWidget(id, views)
            }
        }
    }
}

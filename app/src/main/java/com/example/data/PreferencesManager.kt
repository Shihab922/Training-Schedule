package com.example.data

import android.content.Context
import android.content.SharedPreferences

enum class AppTab(val code: String) {
    TRAIN("train"),
    TARGETS("meals"),
    PROGRESS("prog"),
    BODY("body");

    companion object {
        fun fromCode(code: String?): AppTab =
            entries.firstOrNull { it.code == code } ?: TRAIN
    }
}

data class SavedTimer(
    val endMillis: Long,
    val totalSeconds: Int,
    val label: String
)

data class AppPrefsSnapshot(
    val week: Int = 1,
    val day: Int = 3,
    val tab: AppTab = AppTab.TRAIN,
    val isDark: Boolean = true,
    val accentKey: String = "green",
    val muted: Boolean = false,
    val chartEx: String = "",
    val profile: NutritionProfile = NutritionProfile()
)

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("winterplan_prefs", Context.MODE_PRIVATE)

    fun load(): AppPrefsSnapshot {
        val week = prefs.getInt(KEY_WEEK, 1).coerceIn(1, 16)
        val day = prefs.getInt(KEY_DAY, 3).coerceIn(1, 7)
        val tab = AppTab.fromCode(prefs.getString(KEY_TAB, AppTab.TRAIN.code))
        val isDark = prefs.getString(KEY_THEME, "dark") != "light"
        val accentKey = prefs.getString(KEY_ACCENT, "green") ?: "green"
        val muted = prefs.getBoolean(KEY_MUTED, false)
        val chartEx = prefs.getString(KEY_CHART_EX, "") ?: ""

        val profile = NutritionProfile(
            age = prefs.getString(KEY_P_AGE, "26") ?: "26",
            sex = prefs.getString(KEY_P_SEX, "m") ?: "m",
            height = prefs.getString(KEY_P_HEIGHT, "172.8") ?: "172.8",
            weight = prefs.getString(KEY_P_WEIGHT, "70") ?: "70",
            activity = prefs.getString(KEY_P_ACT, "1.55") ?: "1.55",
            goal = prefs.getString(KEY_P_GOAL, "cut") ?: "cut",
            bmr = prefs.getString(KEY_P_BMR, "") ?: "",
            bf = prefs.getString(KEY_P_BF, "") ?: "",
            lbm = prefs.getString(KEY_P_LBM, "") ?: "",
            adj = prefs.getString(KEY_P_ADJ, "0") ?: "0"
        )
        return AppPrefsSnapshot(
            week = week,
            day = day,
            tab = tab,
            isDark = isDark,
            accentKey = accentKey,
            muted = muted,
            chartEx = chartEx,
            profile = profile
        )
    }

    fun saveWeek(week: Int) = prefs.edit().putInt(KEY_WEEK, week.coerceIn(1, 16)).apply()
    fun saveDay(day: Int) = prefs.edit().putInt(KEY_DAY, day.coerceIn(1, 7)).apply()
    fun saveTab(tab: AppTab) = prefs.edit().putString(KEY_TAB, tab.code).apply()
    fun saveTheme(isDark: Boolean) = prefs.edit().putString(KEY_THEME, if (isDark) "dark" else "light").apply()
    fun saveAccent(key: String) = prefs.edit().putString(KEY_ACCENT, key).apply()
    fun saveMuted(muted: Boolean) = prefs.edit().putBoolean(KEY_MUTED, muted).apply()
    fun saveChartEx(ex: String) = prefs.edit().putString(KEY_CHART_EX, ex).apply()

    fun saveProfile(profile: NutritionProfile) {
        prefs.edit()
            .putString(KEY_P_AGE, profile.age)
            .putString(KEY_P_SEX, profile.sex)
            .putString(KEY_P_HEIGHT, profile.height)
            .putString(KEY_P_WEIGHT, profile.weight)
            .putString(KEY_P_ACT, profile.activity)
            .putString(KEY_P_GOAL, profile.goal)
            .putString(KEY_P_BMR, profile.bmr)
            .putString(KEY_P_BF, profile.bf)
            .putString(KEY_P_LBM, profile.lbm)
            .putString(KEY_P_ADJ, profile.adj)
            .apply()
    }

    fun saveTimer(timer: SavedTimer?) {
        if (timer == null) {
            prefs.edit()
                .remove(KEY_TIMER_END)
                .remove(KEY_TIMER_TOTAL)
                .remove(KEY_TIMER_LABEL)
                .apply()
        } else {
            prefs.edit()
                .putLong(KEY_TIMER_END, timer.endMillis)
                .putInt(KEY_TIMER_TOTAL, timer.totalSeconds)
                .putString(KEY_TIMER_LABEL, timer.label)
                .apply()
        }
    }

    fun loadTimer(): SavedTimer? {
        val end = prefs.getLong(KEY_TIMER_END, 0L)
        if (end <= System.currentTimeMillis()) return null
        val total = prefs.getInt(KEY_TIMER_TOTAL, 0)
        val label = prefs.getString(KEY_TIMER_LABEL, "Rest") ?: "Rest"
        return SavedTimer(endMillis = end, totalSeconds = total, label = label)
    }

    fun saveLastExportMillis(millis: Long) =
        prefs.edit().putLong(KEY_LAST_EXPORT_MILLIS, millis).apply()

    fun loadLastExportMillis(): Long =
        prefs.getLong(KEY_LAST_EXPORT_MILLIS, 0L)

    companion object {
        private const val KEY_WEEK = "week"
        private const val KEY_DAY = "day"
        private const val KEY_TAB = "tab"
        private const val KEY_THEME = "theme"
        private const val KEY_ACCENT = "accent"
        private const val KEY_MUTED = "muted"
        private const val KEY_CHART_EX = "chart_ex"

        private const val KEY_P_AGE = "p_age"
        private const val KEY_P_SEX = "p_sex"
        private const val KEY_P_HEIGHT = "p_height"
        private const val KEY_P_WEIGHT = "p_weight"
        private const val KEY_P_ACT = "p_act"
        private const val KEY_P_GOAL = "p_goal"
        private const val KEY_P_BMR = "p_bmr"
        private const val KEY_P_BF = "p_bf"
        private const val KEY_P_LBM = "p_lbm"
        private const val KEY_P_ADJ = "p_adj"

        private const val KEY_TIMER_END = "timer_end"
        private const val KEY_TIMER_TOTAL = "timer_total"
        private const val KEY_TIMER_LABEL = "timer_label"

        private const val KEY_LAST_EXPORT_MILLIS = "last_export_millis"
    }
}

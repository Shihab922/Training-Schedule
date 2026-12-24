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
    val label: String,
    val paused: Boolean = false,
    val remainingMillis: Long = 0L
)

data class AppPrefsSnapshot(
    val week: Int = 1,
    val day: Int = 3,
    val tab: AppTab = AppTab.TRAIN,
    val isDark: Boolean = true,
    val accentKey: String = "green",
    val backgroundKey: String = "default",
    val muted: Boolean = false,
    val chartEx: String = "",
    val profile: NutritionProfile = NutritionProfile(),
    val warmupsEnabled: Boolean = true,
    val autoRestEnabled: Boolean = true
)

data class WorkoutStopwatchState(
    val accumulatedMillis: Long = 0L,
    val lastActivityMillis: Long = 0L,
    val finished: Boolean = false
) {
    val isRunning: Boolean
        get() = lastActivityMillis > 0L && !finished

    fun displayedMillis(nowMillis: Long): Long {
        if (lastActivityMillis <= 0L) return 0L
        if (finished) return accumulatedMillis.coerceAtLeast(0L)
        val delta = (nowMillis - lastActivityMillis).coerceIn(0L, MAX_IDLE_MILLIS)
        return (accumulatedMillis + delta).coerceAtLeast(0L)
    }

    fun isIdleExpired(nowMillis: Long): Boolean =
        isRunning && (nowMillis - lastActivityMillis) >= MAX_IDLE_MILLIS

    fun onWorkingSetToggled(
        nowMillis: Long,
        doneSets: Int,
        totalSets: Int
    ): WorkoutStopwatchState {
        if (doneSets <= 0) {
            return WorkoutStopwatchState()
        }
        val shouldFinish = totalSets > 0 && doneSets >= totalSets
        val nextAccumulated = when {
            lastActivityMillis <= 0L -> 0L
            finished -> accumulatedMillis.coerceAtLeast(0L)
            else -> {
                val delta = (nowMillis - lastActivityMillis).coerceIn(0L, MAX_IDLE_MILLIS)
                (accumulatedMillis + delta).coerceAtLeast(0L)
            }
        }
        return WorkoutStopwatchState(
            accumulatedMillis = nextAccumulated,
            lastActivityMillis = nowMillis,
            finished = shouldFinish
        )
    }

    companion object {
        const val MAX_IDLE_MILLIS: Long = 10L * 60L * 1000L
    }
}

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("winterplan_prefs", Context.MODE_PRIVATE)

    fun load(): AppPrefsSnapshot {
        val week = prefs.getInt(KEY_WEEK, 1).coerceIn(1, 16)
        val day = prefs.getInt(KEY_DAY, 3).coerceIn(1, 7)
        val tab = AppTab.fromCode(prefs.getString(KEY_TAB, AppTab.TRAIN.code))
        val isDark = prefs.getString(KEY_THEME, "dark") != "light"
        val accentKey = prefs.getString(KEY_ACCENT, "green") ?: "green"
        val backgroundKey = prefs.getString(KEY_BG, "default") ?: "default"
        val muted = prefs.getBoolean(KEY_MUTED, false)
        val chartEx = prefs.getString(KEY_CHART_EX, "") ?: ""
        val warmupsEnabled = prefs.getBoolean(KEY_WARMUPS_ENABLED, true)
        val autoRestEnabled = prefs.getBoolean(KEY_AUTO_REST_ENABLED, true)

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
            backgroundKey = backgroundKey,
            muted = muted,
            chartEx = chartEx,
            profile = profile,
            warmupsEnabled = warmupsEnabled,
            autoRestEnabled = autoRestEnabled
        )
    }

    fun saveWeek(week: Int) = prefs.edit().putInt(KEY_WEEK, week.coerceIn(1, 16)).apply()
    fun saveDay(day: Int) = prefs.edit().putInt(KEY_DAY, day.coerceIn(1, 7)).apply()
    fun saveTab(tab: AppTab) = prefs.edit().putString(KEY_TAB, tab.code).apply()
    fun saveTheme(isDark: Boolean) = prefs.edit().putString(KEY_THEME, if (isDark) "dark" else "light").apply()
    fun saveAccent(key: String) = prefs.edit().putString(KEY_ACCENT, key).apply()
    fun saveBackground(key: String) = prefs.edit().putString(KEY_BG, key).apply()
    fun saveMuted(muted: Boolean) = prefs.edit().putBoolean(KEY_MUTED, muted).apply()
    fun saveChartEx(ex: String) = prefs.edit().putString(KEY_CHART_EX, ex).apply()
    fun saveWarmupsEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_WARMUPS_ENABLED, enabled).apply()
    fun saveAutoRestEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_AUTO_REST_ENABLED, enabled).apply()

    fun saveExerciseUnits(units: Map<String, String>) {
        val obj = org.json.JSONObject()
        units.forEach { (k, v) -> if (v == "lbs") obj.put(k, v) }
        prefs.edit().putString(KEY_EXERCISE_UNITS, obj.toString()).apply()
    }

    fun loadExerciseUnits(): Map<String, String> {
        val raw = prefs.getString(KEY_EXERCISE_UNITS, null) ?: return emptyMap()
        return runCatching {
            val obj = org.json.JSONObject(raw)
            buildMap {
                val it = obj.keys()
                while (it.hasNext()) {
                    val key = it.next()
                    val v = obj.optString(key, "kg")
                    if (v == "lbs" || v == "kg") put(key, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveSessionSwaps(swaps: Map<String, String>) {
        val obj = org.json.JSONObject()
        swaps.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_SESSION_SWAPS, obj.toString()).apply()
    }

    fun loadSessionSwaps(): Map<String, String> {
        val raw = prefs.getString(KEY_SESSION_SWAPS, null) ?: return emptyMap()
        return runCatching {
            val obj = org.json.JSONObject(raw)
            buildMap {
                val it = obj.keys()
                while (it.hasNext()) {
                    val key = it.next()
                    val v = obj.optString(key, "")
                    if (v.isNotBlank()) put(key, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveSessionTimestamps(week: Int, day: Int, startedAtMillis: Long, finishedAtMillis: Long) {
        val sKey = "session_start_w${week}_d${day}"
        val fKey = "session_finish_w${week}_d${day}"
        if (startedAtMillis <= 0L && finishedAtMillis <= 0L) {
            prefs.edit().remove(sKey).remove(fKey).apply()
        } else {
            prefs.edit()
                .putLong(sKey, startedAtMillis.coerceAtLeast(0L))
                .putLong(fKey, finishedAtMillis.coerceAtLeast(0L))
                .apply()
        }
    }

    fun loadSessionTimestamps(week: Int, day: Int): Pair<Long, Long> {
        val sKey = "session_start_w${week}_d${day}"
        val fKey = "session_finish_w${week}_d${day}"
        return prefs.getLong(sKey, 0L) to prefs.getLong(fKey, 0L)
    }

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
                .remove(KEY_TIMER_PAUSED)
                .remove(KEY_TIMER_REMAINING)
                .apply()
        } else {
            prefs.edit()
                .putLong(KEY_TIMER_END, timer.endMillis)
                .putInt(KEY_TIMER_TOTAL, timer.totalSeconds)
                .putString(KEY_TIMER_LABEL, timer.label)
                .putBoolean(KEY_TIMER_PAUSED, timer.paused)
                .putLong(KEY_TIMER_REMAINING, timer.remainingMillis)
                .apply()
        }
    }

    fun loadTimer(): SavedTimer? {
        val total = prefs.getInt(KEY_TIMER_TOTAL, 0)
        val label = prefs.getString(KEY_TIMER_LABEL, "Rest") ?: "Rest"
        val paused = prefs.getBoolean(KEY_TIMER_PAUSED, false)
        if (paused) {
            val remaining = prefs.getLong(KEY_TIMER_REMAINING, 0L)
            if (remaining <= 0L) return null
            return SavedTimer(
                endMillis = 0L,
                totalSeconds = total,
                label = label,
                paused = true,
                remainingMillis = remaining
            )
        }
        val end = prefs.getLong(KEY_TIMER_END, 0L)
        if (end <= System.currentTimeMillis()) return null
        return SavedTimer(
            endMillis = end,
            totalSeconds = total,
            label = label,
            paused = false,
            remainingMillis = 0L
        )
    }

    fun saveWorkoutStopwatch(week: Int, day: Int, state: WorkoutStopwatchState) {
        val accKey = stopwatchAccKey(week, day)
        val lastKey = stopwatchLastKey(week, day)
        val finKey = stopwatchFinKey(week, day)
        val legacyKey = legacyWorkoutStartKey(week, day)
        if (state.lastActivityMillis <= 0L && state.accumulatedMillis <= 0L && !state.finished) {
            prefs.edit()
                .remove(accKey)
                .remove(lastKey)
                .remove(finKey)
                .remove(legacyKey)
                .apply()
        } else {
            prefs.edit()
                .putLong(accKey, state.accumulatedMillis.coerceAtLeast(0L))
                .putLong(lastKey, state.lastActivityMillis.coerceAtLeast(0L))
                .putBoolean(finKey, state.finished)
                .remove(legacyKey)
                .apply()
        }
    }

    fun loadWorkoutStopwatch(week: Int, day: Int): WorkoutStopwatchState {
        val last = prefs.getLong(stopwatchLastKey(week, day), 0L)
        val acc = prefs.getLong(stopwatchAccKey(week, day), 0L).coerceAtLeast(0L)
        val fin = prefs.getBoolean(stopwatchFinKey(week, day), false)
        if (last <= 0L && acc <= 0L && !fin) {
            return WorkoutStopwatchState()
        }
        return WorkoutStopwatchState(
            accumulatedMillis = acc,
            lastActivityMillis = last,
            finished = fin
        )
    }

    fun clearWorkoutStopwatch(week: Int, day: Int) {
        saveWorkoutStopwatch(week, day, WorkoutStopwatchState())
    }

    private fun stopwatchAccKey(week: Int, day: Int): String =
        "workout_sw_acc_w${week}_d${day}"

    private fun stopwatchLastKey(week: Int, day: Int): String =
        "workout_sw_last_w${week}_d${day}"

    private fun stopwatchFinKey(week: Int, day: Int): String =
        "workout_sw_fin_w${week}_d${day}"

    private fun legacyWorkoutStartKey(week: Int, day: Int): String =
        "workout_start_w${week}_d${day}"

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
        private const val KEY_BG = "bgKey"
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
        private const val KEY_TIMER_PAUSED = "timer_paused"
        private const val KEY_TIMER_REMAINING = "timer_remaining"

        private const val KEY_LAST_EXPORT_MILLIS = "last_export_millis"
        private const val KEY_WARMUPS_ENABLED = "warmups_enabled"
        private const val KEY_AUTO_REST_ENABLED = "auto_rest_enabled"
        private const val KEY_EXERCISE_UNITS = "exercise_units_json"
        private const val KEY_SESSION_SWAPS = "session_swaps_json"
    }
}

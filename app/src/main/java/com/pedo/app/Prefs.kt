package com.pedo.app

import android.content.Context

object Prefs {
    private const val NAME = "pedo_prefs"

    private fun prefs(context: Context) = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun isDarkMode(context: Context): Boolean = prefs(context).getBoolean("dark_mode", false)
    fun setDarkMode(context: Context, value: Boolean) = prefs(context).edit().putBoolean("dark_mode", value).apply()

    fun getWeightKg(context: Context): Float = prefs(context).getFloat("weight_kg", 65f)
    fun setWeightKg(context: Context, value: Float) = prefs(context).edit().putFloat("weight_kg", value).apply()

    fun getStrideMeters(context: Context): Float = prefs(context).getFloat("stride_m", 0.78f)

    fun getGoalSteps(context: Context): Int = prefs(context).getInt("goal_steps", 6000)
    fun setGoalSteps(context: Context, value: Int) = prefs(context).edit().putInt("goal_steps", value).apply()

    fun getBaseline(context: Context): Float = prefs(context).getFloat("baseline", -1f)
    fun setBaseline(context: Context, value: Float) = prefs(context).edit().putFloat("baseline", value).apply()

    fun getBaselineDate(context: Context): String? = prefs(context).getString("baseline_date", null)
    fun setBaselineDate(context: Context, value: String) = prefs(context).edit().putString("baseline_date", value).apply()

    fun getStepsOffset(context: Context): Int = prefs(context).getInt("steps_offset", 0)
    fun setStepsOffset(context: Context, value: Int) = prefs(context).edit().putInt("steps_offset", value).apply()
}

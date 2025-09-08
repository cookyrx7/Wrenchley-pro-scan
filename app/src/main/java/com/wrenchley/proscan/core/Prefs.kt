package com.wrenchley.proscan.core

import android.content.Context

object Prefs {
    private const val NAME = "wrenchley_prefs"; private const val KEY_LAST_BT = "last_bt_addr"
    fun setLastBt(context: Context, addr: String) { context.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putString(KEY_LAST_BT, addr).apply() }
    fun getLastBt(context: Context): String? = context.getSharedPreferences(NAME, Context.MODE_PRIVATE).getString(KEY_LAST_BT, null)
}

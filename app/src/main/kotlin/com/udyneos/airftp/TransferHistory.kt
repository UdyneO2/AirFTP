package com.udyneos.airftp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object TransferHistory {
    private const val PREF = "airftp"
    private const val KEY = "transfer_history"
    private const val MAX = 30

    data class Entry(val time: Long, val devices: String, val items: Int, val ok: Int, val fail: Int)

    fun load(ctx: Context): List<Entry> {
        val s = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val arr = try { JSONArray(s) } catch (_: Throwable) { JSONArray() }
        val out = mutableListOf<Entry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out.add(Entry(o.optLong("t"), o.optString("d"), o.optInt("n"), o.optInt("ok"), o.optInt("fail")))
        }
        return out
    }

    fun add(ctx: Context, devices: String, items: Int, ok: Int, fail: Int) {
        val list = load(ctx).toMutableList()
        list.add(0, Entry(System.currentTimeMillis(), devices, items, ok, fail))
        if (list.size > MAX) list.subList(MAX, list.size).clear()
        val arr = JSONArray()
        for (e in list) {
            arr.put(JSONObject().apply {
                put("t", e.time); put("d", e.devices); put("n", e.items); put("ok", e.ok); put("fail", e.fail)
            })
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun clear(ctx: Context) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
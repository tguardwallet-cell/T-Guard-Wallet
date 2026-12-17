package com.tguard.wallet.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Contact(val name: String, val address: String)

/** Address book (names + public addresses only; no secrets). */
class Contacts(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("tg_contacts_v1", Context.MODE_PRIVATE)

    fun all(): List<Contact> = try {
        val a = JSONArray(prefs.getString("list", "[]"))
        (0 until a.length()).map { a.getJSONObject(it) }.map { Contact(it.getString("name"), it.getString("address")) }
    } catch (_: Exception) { emptyList() }

    private fun write(list: List<Contact>) {
        val a = JSONArray(); list.forEach { a.put(JSONObject().put("name", it.name).put("address", it.address)) }
        prefs.edit().putString("list", a.toString()).apply()
    }

    fun upsert(c: Contact, replacing: String? = null) {
        val l = all().filter { it.address != c.address && it.address != replacing }.toMutableList()
        l.add(0, c); write(l.take(200))
    }
    fun remove(address: String) = write(all().filter { it.address != address })
    fun nameOf(address: String) = all().firstOrNull { it.address == address }?.name
}

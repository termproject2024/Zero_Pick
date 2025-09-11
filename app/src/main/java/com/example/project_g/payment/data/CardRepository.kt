package com.example.project_g.payment.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object CardRepository {
    private const val PREF = "card_store"
    private const val KEY = "cards_json"

    // ----- Public API -----
    fun getCards(context: Context): List<CardInfo> =
        load(context)

    fun addCard(context: Context, brand: String, number: String, holder: String, expiry: String): String {
        val list = load(context).toMutableList()
        val id = UUID.randomUUID().toString()
        val last4 = number.takeLast(4)
        // 최초 카드면 자동 선택, 아니면 미선택
        val makeSelected = list.isEmpty()
        if (makeSelected) list.replaceAll { it.copy(isSelected = false) }
        list += CardInfo(id, brand, last4, holder, expiry, isSelected = makeSelected)
        save(context, list)
        return id
    }

    fun select(context: Context, id: String) {
        val list = load(context).map { it.copy(isSelected = it.id == id) }
        save(context, list)
    }

    fun delete(context: Context, id: String) {
        val list = load(context).filterNot { it.id == id }
        save(context, list)
    }

    fun getSelected(context: Context): CardInfo? =
        load(context).firstOrNull { it.isSelected }

    // ----- Storage -----
    private fun load(context: Context): List<CardInfo> {
        val sp = context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val out = ArrayList<CardInfo>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out += CardInfo(
                id = o.getString("id"),
                brand = o.getString("brand"),
                last4 = o.getString("last4"),
                holderName = o.getString("holderName"),
                expiry = o.getString("expiry"),
                isSelected = o.optBoolean("isSelected", false)
            )
        }
        return out
    }

    private fun save(context: Context, list: List<CardInfo>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("brand", c.brand)
                    put("last4", c.last4)
                    put("holderName", c.holderName)
                    put("expiry", c.expiry)
                    put("isSelected", c.isSelected)
                }
            )
        }
        context.applicationContext
            .getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, arr.toString())
            .apply()
    }

    // ----- Utilities -----
    fun detectBrand(numberRaw: String): String {
        val n = numberRaw.filter { it.isDigit() }
        return when {
            n.startsWith("4") -> "VISA"
            n.take(2).toIntOrNull() in 51..55 -> "MASTERCARD"
            n.length >= 4 && (n.take(4).toIntOrNull() in 2221..2720) -> "MASTERCARD"
            n.startsWith("34") || n.startsWith("37") -> "AMEX"
            else -> "UNKNOWN"
        }
    }

    fun mask(numberRaw: String): String {
        val n = numberRaw.filter { it.isDigit() }
        if (n.length <= 4) return n
        val last4 = n.takeLast(4)
        return "•••• •••• •••• $last4"
    }
}

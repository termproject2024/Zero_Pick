package com.example.project_g.payment.data

import android.content.Context
import org.json.JSONObject

data class SavedCard(
    val brand: String,   // 예: "Visa", "Mastercard", "우리카드"
    val last4: String,   // 예: "1234"
    val label: String? = null  // 사용자 메모/별칭
)

object PaymentStore {
    private const val PREF = "payment_store"
    private const val KEY_SELECTED = "selected_card" // JSON

    fun setSelectedCard(context: Context, card: SavedCard?) {
        val sp = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        if (card == null) {
            sp.edit().remove(KEY_SELECTED).apply()
        } else {
            val obj = JSONObject()
                .put("brand", card.brand)
                .put("last4", card.last4)
                .put("label", card.label ?: "")
            sp.edit().putString(KEY_SELECTED, obj.toString()).apply()
        }
    }

    fun getSelectedCard(context: Context): SavedCard? {
        val sp = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY_SELECTED, null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            SavedCard(
                brand = o.optString("brand"),
                last4 = o.optString("last4"),
                label = o.optString("label").takeIf { it.isNotBlank() }
            )
        }.getOrNull()
    }
}

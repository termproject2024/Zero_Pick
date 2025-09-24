// com.example.project_g.main.ui.LocalHistoryStore.kt
package com.example.project_g.main.ui

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

object LocalHistoryStore {
    private const val PREFS_NAME = "history_prefs"
    private const val KEY_LIST   = "history_list"
    private const val MAX_ITEMS  = 100  // 보관 최대 개수(선택)

    private lateinit var appCtx: Context
    private val lock = ReentrantLock()

    fun init(context: Context) {
        appCtx = context.applicationContext
    }

    private fun prefs() = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** 저장된 모든 히스토리(최신순). 구버전 JSON도 안전하게 파싱됨 */
    fun getAll(): List<HistoryItem> = lock.withLock {
        try {
            android.util.Log.d("LocalHistoryStore", "getAll 시작")
            val raw = prefs().getString(KEY_LIST, "[]") ?: "[]"
            val arr = JSONArray(raw)
            val list = ArrayList<HistoryItem>(arr.length())
            
            for (i in 0 until arr.length()) {
                try {
                    val o = arr.optJSONObject(i) ?: continue
                    val item = parseItem(o)
                    list.add(item)
                } catch (e: Exception) {
                    android.util.Log.e("LocalHistoryStore", "아이템 파싱 오류 (인덱스 $i)", e)
                    // 개별 아이템 파싱 실패는 무시하고 계속 진행
                }
            }
            
            // 최신 결제 시각 기준 내림차순 (paidAtMillis가 0인 경우 현재 시간으로 대체)
            val sortedList = list.sortedByDescending { item ->
                if (item.paidAtMillis > 0) item.paidAtMillis else System.currentTimeMillis()
            }
            
            android.util.Log.d("LocalHistoryStore", "getAll 완료 - 아이템 개수: ${sortedList.size}")
            sortedList
        } catch (e: Exception) {
            android.util.Log.e("LocalHistoryStore", "getAll 오류", e)
            e.printStackTrace()
            emptyList<HistoryItem>()
        }
    }

    /** 항목 추가(맨 앞에) */
    fun add(item: HistoryItem) = lock.withLock {
        val arr = JSONArray(prefs().getString(KEY_LIST, "[]") ?: "[]")

        // 중복(orderId) 제거 후 맨 앞에 삽입
        val newArr = JSONArray()
        newArr.put(item.toJson())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optString("orderId") != item.orderId) newArr.put(o)
        }

        // 보관 개수 제한
        val trimmed = JSONArray()
        for (i in 0 until newArr.length().coerceAtMost(MAX_ITEMS)) {
            trimmed.put(newArr.get(i))
        }

        prefs().edit().putString(KEY_LIST, trimmed.toString()).apply()
    }

    fun clear() = lock.withLock {
        prefs().edit().putString(KEY_LIST, "[]").apply()
    }

    // -------- 내부 유틸 --------

    private fun parseItem(o: JSONObject): HistoryItem {
        try {
            // 상세 품목 (옵셔널)
            val itemsJson = o.optJSONArray("items")
            val items = mutableListOf<HistoryLine>()
            if (itemsJson != null) {
                for (j in 0 until itemsJson.length()) {
                    try {
                        val it = itemsJson.optJSONObject(j) ?: continue
                        items.add(
                            HistoryLine(
                                name = it.optString("name", ""),
                                unitPrice = it.optLong("unitPrice", 0L),
                                quantity = it.optInt("quantity", 1),
                                photoUri = it.optString("photoUri", null)
                            )
                        )
                    } catch (e: Exception) {
                        android.util.Log.e("LocalHistoryStore", "HistoryLine 파싱 오류 (인덱스 $j)", e)
                        // 개별 라인 파싱 실패는 무시하고 계속 진행
                    }
                }
            }

            // 구버전 호환: 없을 수도 있는 필드는 기본값으로 복구
            val title  = o.optString("title", "")
            val date   = o.optString("date", "")
            val total  = o.optLong("total", 0L)
            val status = o.optString("status", "수거완료")
            val thumb  = o.optString("thumb", "")

            val amount = o.optLong("amount", total) // 없으면 total 재활용
            val paidAtMillis = o.optLong("paidAtMillis", 0L)
            val pickupScheduleMillis = o.optLong("pickupScheduleMillis", -1L).let { if (it > 0) it else null }

            val productName   = o.optString("productName", "").ifBlank { items.firstOrNull()?.name ?: "" }
            val quantitySaved = o.optInt("quantity", 0).takeIf { it > 0 }
                ?: items.sumOf { it.quantity }
            val productAmount = o.optLong("productAmount", -1L).takeIf { it >= 0 }
                ?: items.sumOf { it.unitPrice * it.quantity }

            val orderId     = o.optString("orderId", "")
            val pickupId    = o.optString("pickupId", "")
            val pickupPlace = o.optString("pickupPlace", "")

            val applicantName = o.optString("applicantName", "")
            val address       = o.optString("address", "")
            val phone         = o.optString("phone", "")

            val paymentMethodFallback = o.optString("paymentMethodFallback", null)

            return HistoryItem(
                title = title,
                date = date,
                total = total,
                status = status,
                thumb = thumb,
                items = items,

                amount = amount,
                paidAtMillis = paidAtMillis,
                pickupScheduleMillis = pickupScheduleMillis,
                productName = productName,
                quantity = quantitySaved,
                productAmount = productAmount,
                orderId = orderId,
                pickupId = pickupId,
                pickupPlace = pickupPlace,
                applicantName = applicantName,
                address = address,
                phone = phone,
                paymentMethodFallback = paymentMethodFallback
            )
        } catch (e: Exception) {
            android.util.Log.e("LocalHistoryStore", "parseItem 오류", e)
            e.printStackTrace()
            // 파싱 실패 시 기본값으로 HistoryItem 생성
            return HistoryItem(
                title = "알 수 없는 결제",
                date = java.text.SimpleDateFormat("yyyy.MM.dd", java.util.Locale.KOREA).format(java.util.Date()),
                total = 0L,
                status = "오류",
                items = emptyList(),
                paidAtMillis = System.currentTimeMillis()
            )
        }
    }
}

/** 리스트 한 줄 + 상세 바텀시트에 넘길 정보까지 모두 포함 */
data class HistoryItem(
    // 요약
    val title: String,         // 예: "책상 램프 외 1개"
    val date: String,          // 예: "2025.09.09"
    val total: Long,           // 총액
    val status: String = "수거완료",
    val thumb: String = "",    // 대표 사진(옵션)
    val items: List<HistoryLine> = emptyList(),

    // 상세(바텀시트)용
    val amount: Long = total,  // 결제 금액
    val paidAtMillis: Long = 0L,
    val pickupScheduleMillis: Long? = null,

    val productName: String = "",   // 대표 상품명(없으면 items[0].name 사용)
    val quantity: Int = 0,          // 총 수량(없으면 items 합산)
    val productAmount: Long = 0L,   // 상품 소계(없으면 items 합산)

    val orderId: String = "",       // 주문번호(고유키)
    val pickupId: String = "",
    val pickupPlace: String = "",

    val applicantName: String = "",
    val address: String = "",
    val phone: String = "",

    val paymentMethodFallback: String? = null
) {
    fun toJson(): JSONObject = JSONObject().apply {
        // 요약
        put("title", title)
        put("date", date)
        put("total", total)
        put("status", status)
        put("thumb", thumb)

        val arr = JSONArray()
        items.forEach {
            arr.put(
                JSONObject().apply {
                    put("name", it.name)
                    put("unitPrice", it.unitPrice)
                    put("quantity", it.quantity)
                    put("photoUri", it.photoUri ?: JSONObject.NULL)
                }
            )
        }
        put("items", arr)

        // 상세
        put("amount", amount)
        put("paidAtMillis", paidAtMillis)
        if (pickupScheduleMillis != null) put("pickupScheduleMillis", pickupScheduleMillis)

        put("productName", productName)
        put("quantity", quantity)
        put("productAmount", productAmount)

        put("orderId", orderId)
        put("pickupId", pickupId)
        put("pickupPlace", pickupPlace)

        put("applicantName", applicantName)
        put("address", address)
        put("phone", phone)

        if (paymentMethodFallback != null) put("paymentMethodFallback", paymentMethodFallback)
    }
}

data class HistoryLine(
    val name: String,
    val unitPrice: Long,
    val quantity: Int,
    val photoUri: String?
)

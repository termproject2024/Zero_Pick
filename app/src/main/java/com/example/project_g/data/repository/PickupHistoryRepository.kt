package com.example.project_g.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

object PickupHistoryRepository {

    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    /**
     * 수거/결제 내역 저장 (콜백 방식).
     * users/{uid}/pickup_history 에 문서 추가.
     *
     * @param userId   Firebase Auth UID
     * @param items    장바구니 아이템 목록 (CartItem.photoUri 사용)
     * @param subtotal 상품 합계
     * @param fee      수거/서비스 수수료
     * @param total    총 결제 금액
     * @param onResult (성공 여부, 문서 ID 또는 에러 메시지)
     */
    fun saveOrder(
        userId: String,
        items: List<CartItem>,
        subtotal: Long,
        fee: Long,
        total: Long,
        onResult: (Boolean, String?) -> Unit
    ) {
        // 각 아이템을 Firestore에 넣을 수 있는 맵으로 변환
        val itemsMap: List<Map<String, Any>> = items.map { it ->
            mapOf(
                "itemId" to it.itemId,
                "name" to it.name,
                "unitPrice" to it.unitPrice,
                "quantity" to it.quantity,
                // CartItem.photoUri 사용 (없으면 빈 문자열)
                "photoUri" to (it.photoUri ?: "")
            )
        }

        // Firestore 문서 데이터
        val data: Map<String, Any> = hashMapOf(
            "items" to itemsMap,
            "subtotal" to subtotal,
            "fee" to fee,
            "total" to total,
            "createdAt" to FieldValue.serverTimestamp(),      // 서버 기준 시각
            "createdAtClientMillis" to System.currentTimeMillis() // 로컬 시각(보조)
        )

        db.collection("users")
            .document(userId)
            .collection("pickup_history")
            .add(data)
            .addOnSuccessListener { ref ->
                onResult(true, ref.id)
            }
            .addOnFailureListener { e ->
                onResult(false, e.message)
            }
    }
}

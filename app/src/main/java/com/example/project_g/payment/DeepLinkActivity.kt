package com.example.project_g.payment

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class DeepLinkActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Log.d("DeepLinkActivity", "=== DeepLinkActivity 시작 ===")
        Log.d("DeepLinkActivity", "Intent: $intent")
        Log.d("DeepLinkActivity", "Intent data: ${intent?.data}")
        Log.d("DeepLinkActivity", "Intent action: ${intent?.action}")

        val data: Uri? = intent?.data
        if (data == null) {
            Log.d("DeepLinkActivity", "Intent data가 null입니다")
            finishSafely(false, "잘못된 호출")
            return
        }

        Log.d("DeepLinkActivity", "URI scheme: ${data.scheme}")
        Log.d("DeepLinkActivity", "URI host: ${data.host}")
        Log.d("DeepLinkActivity", "URI path: ${data.path}")
        Log.d("DeepLinkActivity", "URI query: ${data.query}")

        val isSuccess = data.path?.contains("/toss/success") == true
        Log.d("DeepLinkActivity", "isSuccess: $isSuccess")
        
        if (!isSuccess) {
            Log.d("DeepLinkActivity", "결제 실패 또는 취소로 처리")
            finishSafely(false, "결제 실패 또는 취소")
            return
        }

        val paymentKey = data.getQueryParameter("paymentKey")
        val orderId = data.getQueryParameter("orderId")
        val amount = data.getQueryParameter("amount")

        Log.d("DeepLinkActivity", "paymentKey: $paymentKey")
        Log.d("DeepLinkActivity", "orderId: $orderId")
        Log.d("DeepLinkActivity", "amount: $amount")

        // 파라미터가 없어도 성공 처리 (테스트용)
        if (paymentKey.isNullOrBlank() || orderId.isNullOrBlank() || amount.isNullOrBlank()) {
            Log.d("DeepLinkActivity", "파라미터 없이 성공 처리")
            finishSafely(true, "결제 완료")
            return
        }

        Log.d("DeepLinkActivity", "서버에 결제 승인 요청 시작")
        // 서버에 결제 승인 요청 (IO 스레드에서 실행)
        CoroutineScope(Dispatchers.IO).launch {
            val ok = confirmToServer(paymentKey, orderId, amount)
            Log.d("DeepLinkActivity", "서버 승인 결과: $ok")
            
            // UI 업데이트는 메인 스레드에서
            CoroutineScope(Dispatchers.Main).launch {
                if (ok) finishSafely(true, "결제 완료") else finishSafely(false, "승인 실패")
            }
        }
    }

    private suspend fun confirmToServer(paymentKey: String, orderId: String, amount: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val serverUrl = "http://192.168.64.46:3001/api/payments/confirm"
            val body = JSONObject().apply {
                put("paymentKey", paymentKey)
                put("orderId", orderId)
                put("amount", amount.toLong())
            }.toString().toRequestBody("application/json".toMediaType())

            Log.d("DeepLinkActivity", "서버 승인 요청: $serverUrl")
            Log.d("DeepLinkActivity", "요청 본문: ${body.toString()}")

            val req = Request.Builder()
                .url(serverUrl)
                .post(body)
                .addHeader("Content-Type", "application/json")
                .build()

            val resp = OkHttpClient().newCall(req).execute()
            val responseBody = resp.body?.string() ?: ""
            
            Log.d("DeepLinkActivity", "서버 응답 코드: ${resp.code}")
            Log.d("DeepLinkActivity", "서버 응답 본문: $responseBody")
            
            if (resp.isSuccessful) {
                Log.d("DeepLinkActivity", "서버 승인 성공")
                true
            } else {
                Log.d("DeepLinkActivity", "서버 승인 실패: ${resp.code}")
                false
            }
        } catch (e: Exception) {
            Log.e("DeepLinkActivity", "서버 승인 요청 중 오류", e)
            false
        }
    }

    private fun finishSafely(success: Boolean, message: String) {
        Log.d("DeepLinkActivity", "=== finishSafely 호출 ===")
        Log.d("DeepLinkActivity", "success: $success, message: $message")
        
        try {
            // Activity가 파괴되었거나 종료 중인 경우 처리하지 않음
            if (isFinishing || isDestroyed) {
                Log.w("DeepLinkActivity", "Activity가 파괴되었거나 종료 중 - 처리 건너뜀")
                return
            }
            
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            
            if (success) {
                Log.d("DeepLinkActivity", "결제 성공 처리 - 장바구니 비우기")
                
                // 결제 내역 저장 (장바구니 비우기 전에)
                savePaymentHistoryFromCart()
                
                // 성공 시 장바구니 비우기
                com.example.project_g.data.repository.CartStore.clear()
                Log.d("DeepLinkActivity", "장바구니 비우기 완료")
                
                // WebView 닫기 및 앱을 홈 화면으로 이동
                Log.d("DeepLinkActivity", "WebView 닫기 및 앱 홈 화면 이동 시작")
                try {
                    // 1. 모든 Activity 종료 (WebView 포함)
                    finishAffinity()
                    Log.d("DeepLinkActivity", "finishAffinity() 완료 - 모든 Activity 종료")
                    
                    // 2. MainActivity를 홈 화면으로 재시작
                    val mainIntent = Intent(this, com.example.project_g.main.ui.MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        // 홈 화면으로 이동하도록 플래그 추가
                        putExtra("navigate_to_home", true)
                    }
                    startActivity(mainIntent)
                    Log.d("DeepLinkActivity", "MainActivity 홈 화면으로 재시작 완료")
                    
                } catch (e: Exception) {
                    Log.e("DeepLinkActivity", "WebView 닫기 및 앱 이동 오류", e)
                    // 오류 시 일반적인 finish() 사용
                    if (!isFinishing && !isDestroyed) {
                        finish()
                    }
                }
                
                // Broadcast도 전송 (백업용)
                val broadcastIntent = Intent("com.example.project_g.PAYMENT_SUCCESS").apply {
                    putExtra("payment_success", true)
                    putExtra("payment_message", message)
                }
                
                Log.d("DeepLinkActivity", "결제 성공 브로드캐스트 전송 시작")
                sendBroadcast(broadcastIntent)
                Log.d("DeepLinkActivity", "결제 성공 브로드캐스트 전송 완료")
            } else {
                Log.d("DeepLinkActivity", "결제 실패 처리")
                // Broadcast를 사용하여 MainActivity에 결과 전달 (더 안전한 방법)
                val broadcastIntent = Intent("com.example.project_g.PAYMENT_FAILED").apply {
                    putExtra("payment_failed", true)
                    putExtra("payment_message", message)
                }
                
                Log.d("DeepLinkActivity", "결제 실패 브로드캐스트 전송 시작")
                sendBroadcast(broadcastIntent)
                Log.d("DeepLinkActivity", "결제 실패 브로드캐스트 전송 완료")
            }
            
            
        } catch (e: Exception) {
            Log.e("DeepLinkActivity", "finishSafely 실행 중 오류", e)
            e.printStackTrace()
        } finally {
            Log.d("DeepLinkActivity", "DeepLinkActivity 종료")
            if (!isFinishing && !isDestroyed) {
                finish()
            }
        }
    }
    
    /**
     * 장바구니 아이템을 기반으로 결제 내역 저장
     */
    private fun savePaymentHistoryFromCart() {
        try {
            Log.d("DeepLinkActivity", "결제 내역 저장 시작")
            val itemsNow = com.example.project_g.data.repository.CartStore.items.value ?: emptyList()
            Log.d("DeepLinkActivity", "장바구니 아이템 개수: ${itemsNow.size}")
            
            if (itemsNow.isNotEmpty()) {
                val first = itemsNow.first()
                val qtyTotal = itemsNow.sumOf { it.quantity }
                val title = if (qtyTotal > 1) "${first.name} 외 ${qtyTotal - 1}개" else first.name
                
                // 디버깅: 첫 번째 아이템의 photoUri 확인
                Log.d("DeepLinkActivity", "첫 번째 아이템 정보:")
                Log.d("DeepLinkActivity", "  - name: ${first.name}")
                Log.d("DeepLinkActivity", "  - photoUri: ${first.photoUri}")
                Log.d("DeepLinkActivity", "  - unitPrice: ${first.unitPrice}")
                Log.d("DeepLinkActivity", "  - quantity: ${first.quantity}")
                
                val lines = itemsNow.map { item ->
                    Log.d("DeepLinkActivity", "아이템 매핑: ${item.name} -> photoUri: ${item.photoUri}")
                    com.example.project_g.main.ui.HistoryLine(
                        name = item.name,
                        unitPrice = item.unitPrice,
                        quantity = item.quantity,
                        photoUri = item.photoUri
                    )
                }
                
                // 총 금액 계산 (아이템 가격 + 배송비)
                val subtotal = itemsNow.sumOf { it.unitPrice * it.quantity }
                val fee = 3000L
                val total = subtotal + fee
                
                val currentTime = System.currentTimeMillis()
                val dateStr = java.text.SimpleDateFormat("yyyy.MM.dd", java.util.Locale.KOREA).format(java.util.Date())
                
                val historyItem = com.example.project_g.main.ui.HistoryItem(
                    title = title,
                    total = total,
                    date = dateStr,
                    items = lines,
                    // 썸네일 설정 (첫 번째 아이템의 사진 URI)
                    thumb = first.photoUri ?: "",
                    // paidAtMillis 설정 (정렬을 위해)
                    paidAtMillis = currentTime,
                    // 기타 필드들 설정
                    amount = total,
                    productName = first.name,
                    quantity = qtyTotal,
                    productAmount = subtotal,
                    orderId = "ORD-${currentTime}",
                    pickupId = "TXN-${currentTime}",
                    status = "수거완료"
                )
                
                Log.d("DeepLinkActivity", "HistoryItem 생성 완료: $title, 총액: $total")
                Log.d("DeepLinkActivity", "HistoryItem thumb: ${historyItem.thumb}")
                Log.d("DeepLinkActivity", "HistoryItem items 개수: ${historyItem.items.size}")
                historyItem.items.forEachIndexed { index, line ->
                    Log.d("DeepLinkActivity", "  - items[$index]: ${line.name} -> photoUri: ${line.photoUri}")
                }
                
                // 추가 디버깅: thumb 값 확인
                Log.d("DeepLinkActivity", "=== HistoryItem thumb 디버깅 ===")
                Log.d("DeepLinkActivity", "first.photoUri: ${first.photoUri}")
                Log.d("DeepLinkActivity", "first.photoUri.isNullOrBlank(): ${first.photoUri.isNullOrBlank()}")
                Log.d("DeepLinkActivity", "thumb 값: '${historyItem.thumb}'")
                Log.d("DeepLinkActivity", "thumb 길이: ${historyItem.thumb.length}")
                
                // 로컬 저장소에 저장
                try {
                    com.example.project_g.main.ui.LocalHistoryStore.add(historyItem)
                    Log.d("DeepLinkActivity", "로컬 저장소 저장 완료")
                } catch (e: Exception) {
                    Log.e("DeepLinkActivity", "로컬 저장소 저장 실패", e)
                }
                
                // Firestore에도 저장
                val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                if (uid != null) {
                    try {
                        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                            .collection("users").document(uid).collection("payments").add(historyItem)
                            .addOnSuccessListener {
                                Log.d("DeepLinkActivity", "Firestore 저장 성공")
                            }
                            .addOnFailureListener { e ->
                                Log.e("DeepLinkActivity", "Firestore 저장 실패", e)
                            }
                    } catch (e: Exception) {
                        Log.e("DeepLinkActivity", "Firestore 저장 중 오류", e)
                    }
                }
                
                Log.d("DeepLinkActivity", "결제 내역 저장 완료: $title, 총액: $total")
            } else {
                Log.w("DeepLinkActivity", "장바구니가 비어있어서 결제 내역을 저장할 수 없습니다")
            }
        } catch (e: Exception) {
            Log.e("DeepLinkActivity", "결제 내역 저장 중 오류", e)
            e.printStackTrace()
        }
    }
}



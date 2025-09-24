package com.example.project_g.payment

import android.content.Context
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID

/**
 * Toss Payments API 연동을 위한 매니저 클래스
 * 테스트 모드로 실제 결제 없이 테스트 결제를 진행합니다.
 */
class TossPaymentManager(private val context: Context) {
    
    companion object {
        private const val TAG = "TossPaymentManager"
        
        // 테스트용 API 키
        private const val TEST_CLIENT_KEY = "test_gck_docs_Ovk5rk1EwkEbP0W43n07xlzm"
        private const val TEST_SECRET_KEY = "test_gsk_docs_OaPz8L5KdmQXkzRz3y47BMw6"
        
        // Toss Payments API 엔드포인트
        private const val BASE_URL = "https://api.tosspayments.com"
        private const val PAYMENTS_URL = "$BASE_URL/v1/payments"
        private const val CONFIRM_URL = "$BASE_URL/v1/payments/confirm"
    }
    
    private val httpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("Authorization", "Basic ${getAuthHeader()}")
                .addHeader("Content-Type", "application/json")
                .build()
            chain.proceed(request)
        }
        .build()
    
    /**
     * Basic Auth 헤더 생성
     */
    private fun getAuthHeader(): String {
        val credentials = "$TEST_SECRET_KEY:"
        return android.util.Base64.encodeToString(
            credentials.toByteArray(),
            android.util.Base64.NO_WRAP
        )
    }
    
    /**
     * 결제 요청 생성
     * @param amount 결제 금액 (원)
     * @param orderName 주문명
     * @param customerName 고객명
     * @param customerEmail 고객 이메일
     * @return 결제 승인 URL
     */
    suspend fun createPayment(
        amount: Long,
        orderName: String,
        customerName: String,
        customerEmail: String
    ): TossPaymentResult = withContext(Dispatchers.IO) {
        try {
            val orderId = generateOrderId()
            
            val paymentData = JSONObject().apply {
                put("amount", amount)
                put("orderId", orderId)
                put("orderName", orderName)
                put("customerName", customerName)
                put("customerEmail", customerEmail)
                put("successUrl", "https://success.tosspayments.com")
                put("failUrl", "https://fail.tosspayments.com")
            }
            
            val requestBody = paymentData.toString()
                .toRequestBody("application/json".toMediaType())
            
            val request = Request.Builder()
                .url(PAYMENTS_URL)
                .post(requestBody)
                .build()
            
            val response = httpClient.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""
            
            Log.d(TAG, "결제 요청 응답: $responseBody")
            
            if (response.isSuccessful) {
                val jsonResponse = JSONObject(responseBody)
                val checkoutUrl = jsonResponse.getString("checkoutUrl")
                
                TossPaymentResult.Success(
                    orderId = orderId,
                    checkoutUrl = checkoutUrl,
                    amount = amount
                )
            } else {
                TossPaymentResult.Error("결제 요청 실패: ${response.code}")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "결제 요청 중 오류 발생", e)
            TossPaymentResult.Error("결제 요청 중 오류 발생: ${e.message}")
        }
    }
    
    /**
     * 서버를 통한 토스페이먼츠 결제 처리
     * @param amount 결제 금액 (원)
     * @param orderName 주문명
     * @param customerName 고객명
     * @param customerEmail 고객 이메일
     * @return 결제 승인 URL
     */
    suspend fun processRealPayment(
        amount: Long,
        orderName: String,
        customerName: String,
        customerEmail: String
    ): TossPaymentResult = withContext(Dispatchers.IO) {
        try {
            // 서버 API 엔드포인트 (실기기 → PC)
            var serverUrl = "http://192.168.64.46:3001/api/payments"
            
            Log.d(TAG, "서버 URL: $serverUrl")
            Log.d(TAG, "결제 요청 데이터: amount=$amount, orderName=$orderName, customerName=$customerName")
            
            // 위젯용 체크아웃 페이지 URL 생성 (GET /api/payments/checkout?...)
            val checkoutUrlBuilder = StringBuilder(serverUrl.replace("/api/payments", "/api/payments/checkout"))
                .append("?amount=").append(amount)
                .append("&orderName=").append(java.net.URLEncoder.encode(orderName, "UTF-8"))
                .append("&customerName=").append(java.net.URLEncoder.encode(customerName, "UTF-8"))

            val request = Request.Builder()
                .url(checkoutUrlBuilder.toString())
                .get()
                .build()
            
            Log.d(TAG, "서버에 결제 요청 전송 중...")
            val response = httpClient.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""
            
            Log.d(TAG, "서버 응답 코드: ${response.code}")
            Log.d(TAG, "서버 응답 본문: $responseBody")
            
            if (response.isSuccessful) {
                // 백엔드가 HTML 체크아웃 페이지를 반환하므로, 그 URL 자체를 로드
                val checkoutUrl = request.url.toString()
                val orderId = generateOrderId()
                
                Log.d(TAG, "결제 요청 성공: checkoutUrl=$checkoutUrl, orderId=$orderId")
                
                TossPaymentResult.Success(
                    orderId = orderId,
                    checkoutUrl = checkoutUrl,
                    amount = amount
                )
            } else {
                val composed = "HTTP ${response.code}: ${responseBody}"
                Log.e(TAG, "서버 오류: $composed")
                TossPaymentResult.Error("결제 요청 실패: $composed")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "서버 결제 요청 중 오류 발생", e)
            TossPaymentResult.Error("결제 요청 중 오류 발생: ${e.message}")
        }
    }
    
    /**
     * 결제 승인 (테스트용 - 실제로는 결제 완료 후 호출)
     * @param paymentKey 결제 키
     * @param orderId 주문 ID
     * @param amount 결제 금액
     */
    suspend fun confirmPayment(
        paymentKey: String,
        orderId: String,
        amount: Long
    ): TossPaymentResult = withContext(Dispatchers.IO) {
        try {
            val confirmData = JSONObject().apply {
                put("paymentKey", paymentKey)
                put("orderId", orderId)
                put("amount", amount)
            }
            
            val requestBody = confirmData.toString()
                .toRequestBody("application/json".toMediaType())
            
            val request = Request.Builder()
                .url(CONFIRM_URL)
                .post(requestBody)
                .build()
            
            val response = httpClient.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""
            
            Log.d(TAG, "결제 승인 응답: $responseBody")
            
            if (response.isSuccessful) {
                val jsonResponse = JSONObject(responseBody)
                val status = jsonResponse.getString("status")
                
                if (status == "DONE") {
                    TossPaymentResult.Success(
                        orderId = orderId,
                        checkoutUrl = "",
                        amount = amount
                    )
                } else {
                    TossPaymentResult.Error("결제 승인 실패: $status")
                }
            } else {
                TossPaymentResult.Error("결제 승인 실패: ${response.code}")
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "결제 승인 중 오류 발생", e)
            TossPaymentResult.Error("결제 승인 중 오류 발생: ${e.message}")
        }
    }
    
    /**
     * 테스트 결제 시뮬레이션 (실제 API 호출 없이 성공 처리)
     */
    suspend fun simulateTestPayment(
        amount: Long,
        orderName: String
    ): TossPaymentResult = withContext(Dispatchers.IO) {
        try {
            // 테스트 환경에서는 실제 API 호출 없이 성공 처리
            Log.d(TAG, "토스페이먼츠 테스트 결제 시뮬레이션: $orderName, 금액: ${amount}원")
            
            // 실제 환경에서는 여기서 WebView를 통해 Toss 결제 위젯을 띄우고 사용자 인증을 받아야 함
            // 테스트 환경에서는 바로 성공 처리
            
            val orderId = generateOrderId()
            
            // 테스트 결제 성공 시뮬레이션 (2초 대기)
            kotlinx.coroutines.delay(2000)
            
            TossPaymentResult.Success(
                orderId = orderId,
                checkoutUrl = "test://success",
                amount = amount
            )
            
        } catch (e: Exception) {
            Log.e(TAG, "테스트 결제 시뮬레이션 중 오류 발생", e)
            TossPaymentResult.Error("테스트 결제 중 오류 발생: ${e.message}")
        }
    }
    
    /**
     * 주문 ID 생성
     */
    private fun generateOrderId(): String {
        return "order_${System.currentTimeMillis()}_${UUID.randomUUID().toString().substring(0, 8)}"
    }
}

/**
 * Toss Payments 결과를 나타내는 sealed class
 */
sealed class TossPaymentResult {
    data class Success(
        val orderId: String,
        val checkoutUrl: String,
        val amount: Long
    ) : TossPaymentResult()
    
    data class Error(
        val message: String
    ) : TossPaymentResult()
}

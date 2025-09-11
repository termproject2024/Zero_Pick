package com.example.project_g.network

import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.*

interface NodeApiService {
    
    // ===== 사용자 관련 API =====
    @POST("users/login")
    suspend fun login(@Body loginRequest: NodeLoginRequest): Response<NodeLoginResponse>
    
    @POST("users/register")
    suspend fun register(@Body registerRequest: NodeRegisterRequest): Response<NodeRegisterResponse>
    
    @GET("users")
    suspend fun getUsers(): Response<List<NodeUser>>
    
    // ===== 폐기물 이미지 + AI 분석 API =====
    @Multipart
    @POST("waste-image")
    suspend fun uploadWasteImage(
        @Part("reservation_id") reservationId: String,
        @Part("enable_ai_analysis") enableAiAnalysis: String = "true",
        @Part image: MultipartBody.Part
    ): Response<WasteImageUploadResponse>
    
    @Multipart
    @POST("waste-image/test")
    suspend fun uploadWasteImageTest(
        @Part image: MultipartBody.Part
    ): Response<WasteImageTestResponse>
    
    @GET("waste-image/ai/status")
    suspend fun getAiServerStatus(): Response<AiServerStatusResponse>
    
    // 간단한 연결 테스트용
    @GET("test")
    suspend fun testConnection(): Response<TestConnectionResponse>
    
    @POST("waste-image/{imageId}/analyze")
    suspend fun reanalyzeImage(@Path("imageId") imageId: String): Response<WasteImageAnalysisResponse>
    
    @GET("waste-image/{reservationId}")
    suspend fun getWasteImages(@Path("reservationId") reservationId: String): Response<List<WasteImageData>>
    
    // ===== 폐기물 예약 관련 API =====
    @GET("waste")
    suspend fun getWasteReservations(): Response<List<WasteReservation>>
    
    @POST("waste")
    suspend fun createWasteReservation(@Body reservation: WasteReservationRequest): Response<WasteReservationResponse>
    
    @GET("waste/pending-count")
    suspend fun getPendingCount(): Response<PendingCountResponse>
    
    @GET("waste/completed")
    suspend fun getCompletedCount(): Response<CompletedCountResponse>
    
    @GET("waste/total-waste-count")
    suspend fun getTotalWasteCount(): Response<TotalWasteCountResponse>
    
    @GET("waste/collected-waste")
    suspend fun getCollectedWaste(): Response<List<CollectedWasteData>>
    
    @GET("waste/ai-categorized")
    suspend fun getAiCategorizedWaste(): Response<List<AiCategorizedWaste>>
}

// ===== Request/Response 데이터 클래스들 =====

// 로그인 요청/응답
data class NodeLoginRequest(
    val user_id_string: String,
    val password: String
)

data class NodeLoginResponse(
    val message: String,
    val user: NodeUser
)

data class NodeUser(
    val user_id: Int,
    val user_id_string: String,
    val username: String,
    val role: String
)

// 회원가입 요청/응답
data class NodeRegisterRequest(
    val user_id_string: String,
    val password: String,
    val username: String,
    val email: String,
    val phone_number: String,
    val apartment_number: String
)

data class NodeRegisterResponse(
    val message: String,
    val user_id: Int
)

// 폐기물 이미지 업로드 응답
data class WasteImageUploadResponse(
    val message: String,
    val image_id: Int,
    val image_path: String,
    val ai_analysis: AiAnalysisResult?
)

data class WasteImageTestResponse(
    val message: String,
    val image_path: String,
    val ai_analysis: AiAnalysisResult
)

data class WasteImageAnalysisResponse(
    val message: String,
    val image_id: String,
    val ai_analysis: AiAnalysisResult
)

data class WasteImageData(
    val image_id: Int,
    val reservation_id: Int,
    val image_path: String,
    val ai_analysis_data: String?
)

// AI 분석 결과
data class AiAnalysisResult(
    val success: Boolean,
    val error: String?,
    val analysis: AiAnalysis?,
    val fallback: Boolean?
)

data class AiAnalysis(
    val category: String,
    val confidence: Double,
    val recyclable: Boolean,
    val description: String,
    val suggestions: List<String>,
    val model_type: String,
    val processing_time: Double
)

// AI 서버 상태
data class AiServerStatusResponse(
    val ai_server_connected: Boolean,
    val ai_server_url: String,
    val timestamp: String,
    val error: String?
)

// 폐기물 예약 관련
data class WasteReservation(
    val reservation_id: Int,
    val name: String,
    val phone: String,
    val address: String,
    val disposal_datetime: String,
    val total_price: Int,
    val status: String
)

data class WasteReservationRequest(
    val name: String,
    val phone: String,
    val address: String,
    val disposalDatetime: String,
    val total_price: Int,
    val status: String
)

data class WasteReservationResponse(
    val message: String,
    val reservation_id: Int
)

data class PendingCountResponse(
    val count: Int
)

data class CompletedCountResponse(
    val total: Int
)

data class TotalWasteCountResponse(
    val total: Int
)

data class CollectedWasteData(
    val reservation_id: Int,
    val count: Int
)

data class AiCategorizedWaste(
    val waste_id: Int,
    val category_id: Int,
    val ai_predicted_category: String,
    val user_corrected_category: String?,
    val recyclable: Boolean
)

// 서버 연결 테스트 응답
data class TestConnectionResponse(
    val message: String,
    val timestamp: String,
    val server: String
)

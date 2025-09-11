package com.example.project_g.network

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

interface AiApiService {
    
    @Multipart
    @POST("analyze")
    suspend fun analyzeImage(
        @Part image: MultipartBody.Part
    ): Response<AiAnalysisResponse>
}

// AI 분석 응답 데이터 클래스
data class AiAnalysisResponse(
    val results: List<DetectionResult>,
    val image_info: ImageInfo,
    val depth_available: Boolean,
    val processing_time: Double
)

data class DetectionResult(
    val label: String,
    val confidence: Double,
    val bbox: List<Double>, // [x1, y1, x2, y2]
    val size: SizeInfo,
    val disposal_info: DisposalInfo,
    val recyclable: Boolean,
    val suggestions: List<String>
)

data class SizeInfo(
    val width_px: Double,
    val height_px: Double,
    val width_cm: Double,
    val height_cm: Double,
    val thickness_cm: Double,
    val distance_cm: Double,
    val size_category: String // "소형", "중형", "대형"
)

data class DisposalInfo(
    val fee: Int,
    val fee_formatted: String
)

data class ImageInfo(
    val width: Int,
    val height: Int
)


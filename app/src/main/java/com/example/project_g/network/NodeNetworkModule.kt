package com.example.project_g.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object NodeNetworkModule {
    
    // Node 서버 URL - 실제 기기용으로 변경
    private const val BASE_URL = "http://192.168.64.46:3001/api/" // 실제 기기에서 PC 접근용
    
    // 에뮬레이터에서 테스트할 때는 아래 주소로 변경하세요
    // private const val BASE_URL = "http://10.0.2.2:3001/api/" // Android 에뮬레이터에서 localhost 접근용
    
    // 로컬 테스트용
    // private const val BASE_URL = "http://127.0.0.1:3001/api/" // 로컬 테스트용
    
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }
    
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()
    
    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
    
    val nodeApiService: NodeApiService = retrofit.create(NodeApiService::class.java)
    
    // 서버 URL을 동적으로 변경할 수 있는 메서드
    fun updateBaseUrl(newBaseUrl: String) {
        // 필요시 새로운 Retrofit 인스턴스 생성
    }
}

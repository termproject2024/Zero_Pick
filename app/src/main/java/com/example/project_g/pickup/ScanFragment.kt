package com.example.project_g.pickup
import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.project_g.R
import com.example.project_g.common.HideBottomNav
import com.example.project_g.data.repository.CartItem
import com.example.project_g.data.repository.CartStore
import com.example.project_g.main.ui.MainActivity
import com.example.project_g.pickup.CartFragment
import com.example.project_g.network.NodeNetworkModule
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

class ScanFragment : Fragment(), HideBottomNav {

    private var imageCapture: ImageCapture? = null
    private var previewView: PreviewView? = null
    private var taking = false

    private val reqCameraPerm = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) previewView?.let { startCamera(it) }
        else Toast.makeText(requireContext(), "카메라 권한이 필요합니다.", Toast.LENGTH_SHORT).show()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_scan, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        previewView = view.findViewById(R.id.previewView)
        val btn = view.findViewById<FloatingActionButton>(R.id.btnCapture)

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera(previewView!!)
        } else {
            reqCameraPerm.launch(Manifest.permission.CAMERA)
        }

        btn.setOnClickListener { if (!taking) takePhotoAndAddToCart(btn) }
        
        // 네트워크 연결 테스트
        testNetworkConnection()
    }
    
    private fun testNetworkConnection() {
        lifecycleScope.launch {
            try {
                Log.d("ScanFragment", "🔍 [ScanFragment] 네트워크 연결 테스트 시작")
                Log.d("ScanFragment", "🌐 [ScanFragment] 서버 URL: http://10.0.2.2:3001/api/")
                
                // 간단한 연결 테스트
                val response = NodeNetworkModule.nodeApiService.testConnection()
                Log.d("ScanFragment", "✅ [ScanFragment] 네트워크 연결 성공: ${response.code()}")
                Log.d("ScanFragment", "📊 [ScanFragment] 응답 내용: ${response.body()}")
                Toast.makeText(requireContext(), "서버 연결 성공!", Toast.LENGTH_SHORT).show()
                
                // AI 서버 상태 확인
                testAiServerStatus()
            } catch (e: Exception) {
                Log.e("ScanFragment", "❌ [ScanFragment] 네트워크 연결 실패", e)
                Log.e("ScanFragment", "❌ [ScanFragment] 에러 타입: ${e.javaClass.simpleName}")
                Log.e("ScanFragment", "❌ [ScanFragment] 에러 메시지: ${e.message}")
                Log.e("ScanFragment", "❌ [ScanFragment] 에러 원인: ${e.cause}")
                e.printStackTrace()
                
                val errorMessage = when {
                    e.message?.contains("ConnectException") == true -> "서버에 연결할 수 없습니다. 서버가 실행 중인지 확인하세요."
                    e.message?.contains("SocketTimeoutException") == true -> "서버 응답 시간이 초과되었습니다."
                    e.message?.contains("UnknownHostException") == true -> "서버 주소를 찾을 수 없습니다."
                    else -> "네트워크 오류: ${e.message}"
                }
                
                Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun testAiServerStatus() {
        lifecycleScope.launch {
            try {
                Log.d("ScanFragment", "🤖 [ScanFragment] AI 서버 상태 확인 시작")
                val response = NodeNetworkModule.nodeApiService.getAiServerStatus()
                Log.d("ScanFragment", "✅ [ScanFragment] AI 서버 상태: ${response.code()}")
                Log.d("ScanFragment", "📊 [ScanFragment] AI 서버 응답: ${response.body()}")
                Toast.makeText(requireContext(), "AI 서버 연결 성공!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e("ScanFragment", "❌ [ScanFragment] AI 서버 연결 실패", e)
                Log.e("ScanFragment", "❌ [ScanFragment] AI 서버 에러: ${e.message}")
                Toast.makeText(requireContext(), "AI 서버 연결 실패: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun startCamera(previewView: PreviewView) {
        val providerFuture = ProcessCameraProvider.getInstance(requireContext())
        providerFuture.addListener({
            val provider = providerFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setTargetRotation(previewView.display.rotation)
                .build()

            try {
                provider.unbindAll()
                provider.bindToLifecycle(
                    viewLifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture
                )
            } catch (e: Exception) {
                Log.e("ScanFragment", "bindToLifecycle error", e)
                Toast.makeText(requireContext(), "카메라 초기화 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    private fun takePhotoAndAddToCart(btn: View) {
        val capture = imageCapture ?: return
        taking = true
        btn.isEnabled = false

        val name = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.KOREA).format(System.currentTimeMillis())
        val fileName = "ZEROPICK_$name.jpg"

        // ✅ 컬렉션(Images) + 메타데이터만 넘긴다. (사전 insert 절대 금지)
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ZeroPick")
            }
        }

        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            requireContext().contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, // ✅ 컬렉션 URI
            values
        ).build()

        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(requireContext()),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                    val savedUri = result.savedUri
                    if (savedUri == null) {
                        onError(ImageCaptureException(ImageCapture.ERROR_FILE_IO, "저장된 URI 없음", null))
                        return
                    }

                    // AI 분석 → 품목/가격
                    viewLifecycleOwner.lifecycleScope.launch {
                        try {
                            Log.d("ScanFragment", "🔍 [ScanFragment] AI 분석 시작")
                            
                            val recognized = withContext(Dispatchers.IO) { 
                                analyzeWithAI(savedUri) 
                            }

                            Log.d("ScanFragment", "✅ [ScanFragment] AI 분석 완료: ${recognized.name}")

                            // 카트 추가 (사진 포함)
                            CartStore.addOrInc(
                                CartItem(
                                    itemId = recognized.id,
                                    name = recognized.name,
                                    unitPrice = recognized.price,
                                    photoUri = savedUri.toString()
                                )
                            )

                            // 장바구니로 이동
                            (activity as? MainActivity)?.pushFragment(CartFragment())
                            
                        } catch (e: Exception) {
                            Log.e("ScanFragment", "❌ [ScanFragment] AI 분석 실패", e)
                            Toast.makeText(requireContext(), "AI 분석 실패: ${e.message}", Toast.LENGTH_LONG).show()
                            
                            // 실패 시 더미 데이터로 대체
                            val fallback = dummyRecognize(savedUri.toString())
                            CartStore.addOrInc(
                                CartItem(
                                    itemId = fallback.id,
                                    name = fallback.name,
                                    unitPrice = fallback.price,
                                    photoUri = savedUri.toString()
                                )
                            )
                            (activity as? MainActivity)?.pushFragment(CartFragment())
                        }
                    }

                    taking = false
                    btn.isEnabled = true
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e("ScanFragment", "takePicture error", exception)
                    Toast.makeText(requireContext(), "촬영 실패: ${exception.message ?: exception.imageCaptureError}", Toast.LENGTH_LONG).show()
                    taking = false
                    btn.isEnabled = true
                }
            }
        )
    }

    private data class Recognized(val id: String, val name: String, val price: Long)
    
    private suspend fun analyzeWithAI(uri: android.net.Uri): Recognized {
        Log.d("ScanFragment", "🤖 [ScanFragment] AI 서버로 이미지 전송")
        
        // URI를 File로 변환
        val imageFile = uriToFile(uri)
        Log.d("ScanFragment", "📁 [ScanFragment] 이미지 파일 생성: ${imageFile.name}")
        
        // MultipartBody.Part 생성
        val requestFile = imageFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
        val imagePart = MultipartBody.Part.createFormData(
            "waste_image",
            imageFile.name,
            requestFile
        )
        
        // Node 서버로 이미지 전송 및 AI 분석
        val response = NodeNetworkModule.nodeApiService.uploadWasteImageTest(imagePart)
        
        if (response.isSuccessful) {
            val result = response.body()
            val aiAnalysis = result?.ai_analysis
            
            Log.d("ScanFragment", "📊 [ScanFragment] AI 분석 결과: $aiAnalysis")
            
            if (aiAnalysis?.success == true && aiAnalysis.analysis != null) {
                val analysis = aiAnalysis.analysis
                val category = analysis.category
                val confidence = analysis.confidence
                
                Log.d("ScanFragment", "🎯 [ScanFragment] 감지된 카테고리: $category (신뢰도: ${(confidence * 100).toInt()}%)")
                
                // AI 분석 결과를 기반으로 품목 정보 생성
                return when {
                    category.contains("의자") || category.contains("chair") -> 
                        Recognized("chair", "의자", 15000)
                    category.contains("수납장") || category.contains("cabinet") -> 
                        Recognized("cabinet", "수납장", 25000)
                    category.contains("병") || category.contains("bottle") -> 
                        Recognized("bottle", "병", 0) // 재활용품
                    category.contains("캔") || category.contains("can") -> 
                        Recognized("can", "캔", 0) // 재활용품
                    category.contains("종이") || category.contains("paper") -> 
                        Recognized("paper", "종이", 0) // 재활용품
                    else -> 
                        Recognized("unknown", "미분류 품목", 5000)
                }
            } else {
                Log.w("ScanFragment", "⚠️ [ScanFragment] AI 분석 실패, 기본값 사용")
                return dummyRecognize(uri.toString())
            }
        } else {
            Log.e("ScanFragment", "❌ [ScanFragment] 서버 응답 실패: ${response.code()}")
            throw Exception("AI 분석 서버 오류: ${response.message()}")
        }
    }
    
    private fun uriToFile(uri: android.net.Uri): File {
        val inputStream = requireContext().contentResolver.openInputStream(uri)
        val file = File.createTempFile("waste_", ".jpg", requireContext().cacheDir)
        val outputStream = FileOutputStream(file)
        
        inputStream?.use { input ->
            outputStream.use { output ->
                input.copyTo(output)
            }
        }
        
        return file
    }
    
    private fun dummyRecognize(photoUri: String): Recognized {
        return when ((System.currentTimeMillis() % 3).toInt()) {
            0 -> Recognized("desk_lamp", "책상 램프", 12000)
            1 -> Recognized("chair", "의자", 15000)
            else -> Recognized("small_table", "소형 테이블", 22000)
        }
    }
}

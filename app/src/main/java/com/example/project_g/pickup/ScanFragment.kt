package com.example.project_g.pickup

import android.Manifest
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.project_g.R
import com.example.project_g.application.viewmodel.WasteApplicationViewModel
import com.example.project_g.common.HideBottomNav
import com.example.project_g.data.repository.CartStore
import com.example.project_g.databinding.FragmentScanBinding
import com.example.project_g.main.ui.MainActivity
import com.example.project_g.pickup.CheckoutFragment
import com.example.project_g.network.NodeNetworkModule
import com.example.project_g.utils.SafeImageLoader
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream

class ScanFragment : Fragment(), HideBottomNav {

    private var _binding: FragmentScanBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var viewModel: WasteApplicationViewModel
    private var capturedImageUri: Uri? = null
    private var photoFile: File? = null
    
    // 카메라 권한 요청
    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            openCamera()
        } else {
            Toast.makeText(context, "카메라 권한이 필요합니다", Toast.LENGTH_SHORT).show()
        }
    }
    
    // 갤러리 권한 요청 (Android 13+)
    private val requestGalleryPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            pickImageLauncher.launch("image/*")
        } else {
            Toast.makeText(context, "갤러리 접근 권한이 필요합니다", Toast.LENGTH_SHORT).show()
        }
    }
    
    // 갤러리에서 이미지 선택 (Android 13+ Photo Picker 지원)
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            android.util.Log.d("ScanFragment", "갤러리에서 이미지 선택됨: $uri")
            capturedImageUri = it
            displayCapturedImage(it)
            binding.buttonAnalyze.visibility = View.VISIBLE
        } ?: run {
            android.util.Log.w("ScanFragment", "갤러리에서 이미지 선택 취소됨")
        }
    }
    
    // 카메라 촬영 결과 처리
    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            photoFile?.let { file ->
                if (file.exists()) {
                    val uri = FileProvider.getUriForFile(
                        requireContext(),
                        "${requireContext().packageName}.fileprovider",
                        file
                    )
                    capturedImageUri = uri
                    displayCapturedImage(uri)
                    binding.buttonAnalyze.visibility = View.VISIBLE
                    android.util.Log.d("ScanFragment", "카메라 촬영 성공: ${file.absolutePath}")
                } else {
                    android.util.Log.e("ScanFragment", "촬영된 파일이 존재하지 않습니다")
                    Toast.makeText(context, "촬영된 사진을 찾을 수 없습니다", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentScanBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        viewModel = ViewModelProvider(this)[WasteApplicationViewModel::class.java]
        
        setupClickListeners()
        observeViewModel()
    }
    
    private fun setupClickListeners() {
        // 갤럭시 스타일 이미지 선택 버튼
        binding.layoutImageSelector.setOnClickListener {
            showImagePickerDialog()
        }
        
        binding.buttonAnalyze.setOnClickListener {
            capturedImageUri?.let { uri ->
                analyzeImage(uri)
            }
        }
        
        binding.buttonRetake.setOnClickListener {
            resetCamera()
        }
        
        binding.buttonPayment.setOnClickListener {
            // 결제 화면으로 이동
            navigateToPayment()
        }
        
    }
    
    private fun showImagePickerDialog() {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_image_picker)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        
        // 카메라 옵션
        dialog.findViewById<View>(R.id.layoutCamera).setOnClickListener {
            dialog.dismiss()
            checkCameraPermissionAndOpen()
        }
        
        // 갤러리 옵션
        dialog.findViewById<View>(R.id.layoutGallery).setOnClickListener {
            dialog.dismiss()
            checkGalleryPermissionAndOpen()
        }
        
        // 취소 버튼
        dialog.findViewById<View>(R.id.buttonCancel).setOnClickListener {
            dialog.dismiss()
        }
        
        dialog.show()
    }
    
    private fun observeViewModel() {
        viewModel.analysisResult.observe(viewLifecycleOwner) { result ->
            result?.let {
                displayAnalysisResult(it)
                binding.buttonPayment.visibility = View.VISIBLE
            }
        }
        
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            binding.buttonAnalyze.isEnabled = !isLoading
        }
        
        viewModel.errorMessage.observe(viewLifecycleOwner) { error ->
            error?.let {
                Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            }
        }
    }
    
    private fun checkCameraPermissionAndOpen() {
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED -> {
                openCamera()
            }
            else -> {
                // 권한이 없으면 권한 요청
                requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
    
    private fun openCamera() {
        try {
            // 임시 파일 생성
            photoFile = File.createTempFile(
                "waste_photo_${System.currentTimeMillis()}_",
                ".jpg",
                requireContext().cacheDir
            )
            
            val photoUri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                photoFile!!
            )
            
            val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_OUTPUT, photoUri)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            
            takePictureLauncher.launch(takePictureIntent)
            android.util.Log.d("ScanFragment", "카메라 실행: ${photoFile!!.absolutePath}")
        } catch (e: Exception) {
            android.util.Log.e("ScanFragment", "카메라 실행 실패", e)
            Toast.makeText(context, "카메라를 실행할 수 없습니다: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun checkGalleryPermissionAndOpen() {
        // Android 13+ 에서는 Photo Picker를 사용하므로 권한 요청 없이 바로 실행
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            // Android 13+ 에서는 Photo Picker 사용 (권한 불필요)
            pickImageLauncher.launch("image/*")
        } else {
            // Android 12 이하에서는 기존 권한 방식 사용
            val permission = Manifest.permission.READ_EXTERNAL_STORAGE
            
            when {
                ContextCompat.checkSelfPermission(
                    requireContext(),
                    permission
                ) == PackageManager.PERMISSION_GRANTED -> {
                    pickImageLauncher.launch("image/*")
                }
                else -> {
                    requestGalleryPermissionLauncher.launch(permission)
                }
            }
        }
    }
    
    
    private fun displayCapturedImage(uri: Uri) {
        try {
            android.util.Log.d("ScanFragment", "이미지 표시 시작: ${uri}")
            
            // SafeImageLoader를 사용하여 안전하게 이미지 로드
            SafeImageLoader.loadImageSafely(
                imageView = binding.imageViewCaptured,
                imageUri = uri.toString(),
                defaultImageRes = R.drawable.sample
            )
            
            binding.imageViewCaptured.visibility = View.VISIBLE
            binding.textViewInstructions.visibility = View.GONE
            
            android.util.Log.d("ScanFragment", "이미지 표시 성공: ${uri}")
        } catch (e: Exception) {
            android.util.Log.e("ScanFragment", "이미지 표시 실패", e)
            Toast.makeText(context, "이미지를 불러올 수 없습니다: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun analyzeImage(uri: Uri) {
        lifecycleScope.launch {
            try {
                println("🔍 [Android] AI 분석 시작")
                viewModel.setLoading(true)
                
                // 먼저 서버 연결 테스트
                println("🔗 [Android] 서버 연결 테스트 중...")
                try {
                    val testResponse = NodeNetworkModule.nodeApiService.testConnection()
                    if (testResponse.isSuccessful) {
                        val testResult = testResponse.body()
                        println("✅ [Android] 서버 연결 성공: ${testResponse.code()}")
                        println("📊 [Android] 서버 응답: ${testResult?.message}")
                    } else {
                        println("❌ [Android] 서버 연결 실패: ${testResponse.code()}")
                        viewModel.setError("서버 연결 실패: ${testResponse.code()}")
                        return@launch
                    }
                } catch (e: Exception) {
                    println("❌ [Android] 서버 연결 실패: ${e.message}")
                    viewModel.setError("서버 연결 실패: ${e.message}")
                    return@launch
                }
        
        // URI를 File로 변환
        val imageFile = try {
            uriToFile(uri)
        } catch (e: Exception) {
            println("❌ [Android] URI to File 변환 실패: ${e.message}")
            viewModel.setError("이미지 파일 변환 실패: ${e.message}")
            return@launch
        }
        println("📁 [Android] 이미지 파일 생성: ${imageFile.name}, 크기: ${imageFile.length()} bytes")
        
        // MultipartBody.Part 생성
        val requestFile = imageFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
        val imagePart = MultipartBody.Part.createFormData(
            "waste_image",
            imageFile.name,
            requestFile
        )
                println("📤 [Android] MultipartBody 생성 완료")
        
        // Node 서버로 이미지 전송 및 AI 분석
                println("🚀 [Android] Node 서버로 요청 전송 중...")
                println("📤 [Android] 요청 URL: ${NodeNetworkModule.nodeApiService}")
                println("📤 [Android] 이미지 파일명: ${imageFile.name}")
                println("📤 [Android] 이미지 크기: ${imageFile.length()} bytes")
                
        val response = NodeNetworkModule.nodeApiService.uploadWasteImageTest(imagePart)
                
                println("📥 [Android] Node 서버 응답 받음: ${response.code()}")
                println("📊 [Android] 응답 성공 여부: ${response.isSuccessful}")
                
                if (response.isSuccessful) {
                    val result = response.body()
                    println("✅ [Android] AI 분석 성공")
                    println("📋 [Android] 분석 결과: ${result?.ai_analysis}")
                    viewModel.setAnalysisResult(result?.ai_analysis)
                } else {
                    val errorMsg = "AI 분석 실패: ${response.code()} - ${response.message()}"
                    println("❌ [Android] $errorMsg")
                    viewModel.setError(errorMsg)
                }
                
            } catch (e: Exception) {
                val errorMsg = "네트워크 오류: ${e.message}"
                println("💥 [Android] $errorMsg")
                println("💥 [Android] 오류 타입: ${e.javaClass.simpleName}")
                println("💥 [Android] 상세 오류:")
                e.printStackTrace()
                viewModel.setError(errorMsg)
            } finally {
                println("🏁 [Android] AI 분석 완료")
                viewModel.setLoading(false)
            }
        }
    }
    
    private fun uriToFile(uri: Uri): File {
        try {
            // 카메라 촬영의 경우 photoFile을 직접 사용
            if (photoFile != null && photoFile!!.exists()) {
                android.util.Log.d("ScanFragment", "카메라 촬영 파일 사용: ${photoFile!!.absolutePath}")
                return photoFile!!
            }
            
            // 갤러리 선택의 경우 URI를 파일로 변환
            val inputStream = try {
                requireContext().contentResolver.openInputStream(uri)
            } catch (e: SecurityException) {
                android.util.Log.e("ScanFragment", "URI 접근 권한 오류", e)
                throw Exception("이미지 접근 권한이 없습니다. 다시 시도해주세요.")
            } catch (e: Exception) {
                android.util.Log.e("ScanFragment", "URI 스트림 열기 오류", e)
                throw Exception("이미지 파일을 읽을 수 없습니다: ${e.message}")
            }
            
            if (inputStream == null) {
                throw Exception("이미지 파일을 읽을 수 없습니다")
            }
            
            val file = File.createTempFile("waste_", ".jpg", requireContext().cacheDir)
            val outputStream = FileOutputStream(file)
            
            inputStream.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            
            android.util.Log.d("ScanFragment", "URI to File 변환 성공: ${file.absolutePath}, 크기: ${file.length()} bytes")
            return file
        } catch (e: Exception) {
            android.util.Log.e("ScanFragment", "URI to File 변환 실패", e)
            throw Exception("이미지 파일 변환 실패: ${e.message}")
        }
    }
    
    private fun displayAnalysisResult(analysis: com.example.project_g.network.AiAnalysisResult) {
        android.util.Log.d("ScanFragment", "=== displayAnalysisResult 시작 ===")
        android.util.Log.d("ScanFragment", "analysis.success: ${analysis.success}")
        android.util.Log.d("ScanFragment", "analysis.analysis: ${analysis.analysis}")
        
        if (analysis.success) {
            analysis.analysis?.let { aiAnalysis ->
                android.util.Log.d("ScanFragment", "AI 분석 결과 상세:")
                android.util.Log.d("ScanFragment", "  - category: ${aiAnalysis.category}")
                android.util.Log.d("ScanFragment", "  - description: ${aiAnalysis.description}")
                android.util.Log.d("ScanFragment", "  - confidence: ${aiAnalysis.confidence}")
                android.util.Log.d("ScanFragment", "  - recyclable: ${aiAnalysis.recyclable}")
                
                // AI 서버에서 받은 실제 정보 사용
                val label = aiAnalysis.category // 이미 "가구류_의자" 형태로 변환됨
                val actualPrice = extractPriceFromDescription(aiAnalysis.description)
                
                android.util.Log.d("ScanFragment", "추출된 정보:")
                android.util.Log.d("ScanFragment", "  - label: $label")
                android.util.Log.d("ScanFragment", "  - actualPrice: $actualPrice")
                
                // UI에 표시
                binding.textViewWasteName.text = label
                binding.textViewWasteSize.text = "중형" // 기본값 (AI에서 size_category를 제공하지 않음)
                binding.textViewWastePrice.text = actualPrice
                
                // CartStore에 폐기물 정보 저장 (AI에서 받은 실제 정보 사용)
                saveToCart(label, actualPrice, label)
                
                android.util.Log.d("ScanFragment", "AI 분석 결과 저장 완료: label=$label, price=$actualPrice")
                
                binding.layoutAnalysisResult.visibility = View.VISIBLE
            }
        } else {
            android.util.Log.w("ScanFragment", "AI 분석 실패 - 기본 정보 사용")
            // 분석 실패 시 기본 정보 표시
            binding.textViewWasteName.text = "미분류_폐기물"
            binding.textViewWasteSize.text = "중형"
            binding.textViewWastePrice.text = "2,000원"
            
            // 기본 정보도 CartStore에 저장
            saveToCart("미분류_폐기물", "2,000원", "unknown")
            
            binding.layoutAnalysisResult.visibility = View.VISIBLE
        }
        
        binding.buttonRetake.visibility = View.VISIBLE
        binding.buttonPayment.visibility = View.VISIBLE
        
        // 사용자가 "결제하기" 버튼을 눌러야 결제창으로 이동
        android.util.Log.d("ScanFragment", "AI 분석 완료 - 사용자가 '결제하기' 버튼을 눌러야 결제창으로 이동")
    }
    
    private fun extractPriceFromDescription(description: String): String {
        // "처리비용: 5,000원" 형태에서 가격 추출
        android.util.Log.d("ScanFragment", "extractPriceFromDescription 호출: description='$description'")
        return try {
            val pricePattern = "처리비용:\\s*(.+)".toRegex()
            val matchResult = pricePattern.find(description)
            if (matchResult != null) {
                val extractedPrice = matchResult.groupValues[1].trim()
                android.util.Log.d("ScanFragment", "가격 추출 성공: '$extractedPrice'")
                extractedPrice
            } else {
                android.util.Log.w("ScanFragment", "가격 패턴 매칭 실패: '$description'")
                "가격 정보 없음"
            }
        } catch (e: Exception) {
            android.util.Log.e("ScanFragment", "가격 추출 오류", e)
            "가격 정보 없음"
        }
    }
    
    /**
     * 폐기물 정보를 CartStore에 저장
     */
    private fun saveToCart(name: String, priceText: String, category: String) {
        try {
            // 가격 텍스트에서 숫자만 추출 (예: "8,000원" -> 8000)
            val price = extractPriceFromText(priceText)
            
            // photoUri 처리 - 카메라 촬영의 경우 실제 파일 경로 사용
            val photoUriString = when {
                photoFile != null && photoFile!!.exists() -> {
                    // 카메라 촬영의 경우 실제 파일 경로 저장
                    photoFile!!.absolutePath
                }
                capturedImageUri != null -> {
                    // 갤러리 선택의 경우 URI 저장
                    capturedImageUri!!.toString()
                }
                else -> null
            }
            
            val cartItem = com.example.project_g.data.repository.CartItem(
                itemId = "waste_${System.currentTimeMillis()}_${category}",
                name = name,
                unitPrice = price,
                quantity = 1,
                photoUri = photoUriString
            )
            
            com.example.project_g.data.repository.CartStore.addOrInc(cartItem)
            
            android.util.Log.d("ScanFragment", "폐기물 정보 저장: name=$name, price=$price, photoUri=$photoUriString")
            android.util.Log.d("ScanFragment", "photoFile 존재: ${photoFile?.exists()}, capturedImageUri: $capturedImageUri")
        } catch (e: Exception) {
            android.util.Log.e("ScanFragment", "CartStore 저장 실패", e)
        }
    }
    
    /**
     * 가격 텍스트에서 숫자만 추출
     */
    private fun extractPriceFromText(priceText: String): Long {
        android.util.Log.d("ScanFragment", "extractPriceFromText 호출: priceText='$priceText'")
        return try {
            // "8,000원", "8,000", "8000원" 등에서 숫자만 추출
            val numberPattern = "\\d+".toRegex()
            val matches = numberPattern.findAll(priceText)
            val numbers = matches.map { it.value }.joinToString("")
            val result = numbers.toLongOrNull() ?: 0L
            android.util.Log.d("ScanFragment", "가격 숫자 추출 결과: '$numbers' -> $result")
            result
        } catch (e: Exception) {
            android.util.Log.e("ScanFragment", "가격 숫자 추출 오류", e)
            0L
        }
    }
    
    // 폐기물 카테고리별 정보 매핑 (AI 서버 라벨 기반)
    private fun getWasteInfo(category: String): WasteInfo {
        val categoryLower = category.lowercase()
        
        return when {
            // 가구류
            categoryLower.contains("가구") || categoryLower.contains("furniture") -> {
                when {
                    categoryLower.contains("서랍장") || categoryLower.contains("drawer") -> 
                        WasteInfo("가구류_서랍장", "대형", "8,000원")
                    categoryLower.contains("의자") || categoryLower.contains("chair") -> 
                        WasteInfo("가구류_의자", "중형", "5,000원")
                    categoryLower.contains("책상") || categoryLower.contains("desk") -> 
                        WasteInfo("가구류_책상", "대형", "10,000원")
                    categoryLower.contains("침대") || categoryLower.contains("bed") -> 
                        WasteInfo("가구류_침대", "대형", "15,000원")
                    categoryLower.contains("소파") || categoryLower.contains("sofa") -> 
                        WasteInfo("가구류_소파", "대형", "12,000원")
                    else -> WasteInfo("가구류", "대형", "8,000원")
                }
            }
            
            // 전자제품
            categoryLower.contains("전자") || categoryLower.contains("electronics") -> {
                when {
                    categoryLower.contains("tv") || categoryLower.contains("티비") -> 
                        WasteInfo("전자제품_TV", "대형", "5,000원")
                    categoryLower.contains("냉장고") || categoryLower.contains("refrigerator") -> 
                        WasteInfo("전자제품_냉장고", "대형", "8,000원")
                    categoryLower.contains("세탁기") || categoryLower.contains("washing") -> 
                        WasteInfo("전자제품_세탁기", "대형", "6,000원")
                    categoryLower.contains("컴퓨터") || categoryLower.contains("computer") -> 
                        WasteInfo("전자제품_컴퓨터", "중형", "4,000원")
                    else -> WasteInfo("전자제품", "대형", "5,000원")
                }
            }
            
            // 플라스틱
            categoryLower.contains("플라스틱") || categoryLower.contains("plastic") -> {
                when {
                    categoryLower.contains("병") || categoryLower.contains("bottle") -> 
                        WasteInfo("플라스틱_병", "소형", "3,000원")
                    categoryLower.contains("컵") || categoryLower.contains("cup") -> 
                        WasteInfo("플라스틱_컵", "소형", "2,000원")
                    categoryLower.contains("봉지") || categoryLower.contains("bag") -> 
                        WasteInfo("플라스틱_봉지", "소형", "1,000원")
                    else -> WasteInfo("플라스틱", "중형", "3,000원")
                }
            }
            
            // 유리
            categoryLower.contains("유리") || categoryLower.contains("glass") -> {
                when {
                    categoryLower.contains("병") || categoryLower.contains("bottle") -> 
                        WasteInfo("유리_병", "중형", "2,500원")
                    categoryLower.contains("컵") || categoryLower.contains("cup") -> 
                        WasteInfo("유리_컵", "소형", "2,000원")
                    else -> WasteInfo("유리", "중형", "2,500원")
                }
            }
            
            // 종이
            categoryLower.contains("종이") || categoryLower.contains("paper") -> {
                when {
                    categoryLower.contains("박스") || categoryLower.contains("box") -> 
                        WasteInfo("종이_박스", "중형", "1,500원")
                    categoryLower.contains("책") || categoryLower.contains("book") -> 
                        WasteInfo("종이_책", "소형", "1,000원")
                    else -> WasteInfo("종이", "소형", "1,000원")
                }
            }
            
            // 금속
            categoryLower.contains("금속") || categoryLower.contains("metal") -> {
                when {
                    categoryLower.contains("캔") || categoryLower.contains("can") -> 
                        WasteInfo("금속_캔", "소형", "1,500원")
                    categoryLower.contains("철") || categoryLower.contains("iron") -> 
                        WasteInfo("금속_철", "중형", "2,000원")
                    else -> WasteInfo("금속", "소형", "1,500원")
                }
            }
            
            // 의류
            categoryLower.contains("의류") || categoryLower.contains("clothing") -> {
                when {
                    categoryLower.contains("옷") || categoryLower.contains("clothes") -> 
                        WasteInfo("의류_옷", "소형", "1,000원")
                    categoryLower.contains("신발") || categoryLower.contains("shoes") -> 
                        WasteInfo("의류_신발", "소형", "1,500원")
                    else -> WasteInfo("의류", "소형", "1,000원")
                }
            }
            
            // 음식물
            categoryLower.contains("음식물") || categoryLower.contains("food") -> 
                WasteInfo("음식물_쓰레기", "소형", "무료")
            
            // 기본값 - AI에서 보낸 원본 라벨 사용
            else -> {
                val displayName = if (category.contains("_")) {
                    category // 이미 "가구류_서랍장" 형태인 경우 그대로 사용
                } else {
                    category // 단일 라벨인 경우 그대로 사용
                }
                WasteInfo(displayName, "중형", "2,000원")
            }
        }
    }
    
    data class WasteInfo(
        val name: String,
        val size: String,
        val price: String
    )
    
    private fun resetCamera() {
        // 임시 파일 정리
        photoFile?.let { file ->
            if (file.exists()) {
                try {
                    file.delete()
                    android.util.Log.d("ScanFragment", "임시 파일 삭제: ${file.absolutePath}")
                } catch (e: Exception) {
                    android.util.Log.w("ScanFragment", "임시 파일 삭제 실패", e)
                }
            }
        }
        
        capturedImageUri = null
        photoFile = null
        binding.imageViewCaptured.visibility = View.GONE
        binding.layoutAnalysisResult.visibility = View.GONE
        binding.buttonAnalyze.visibility = View.GONE
        binding.buttonRetake.visibility = View.GONE
        binding.buttonPayment.visibility = View.GONE
        binding.textViewInstructions.visibility = View.VISIBLE
        viewModel.clearAnalysisResult()
    }
    
    private fun navigateToPayment() {
        // 결제 화면으로 이동
        try {
            android.util.Log.d("ScanFragment", "=== navigateToPayment 시작 ===")
            android.util.Log.d("ScanFragment", "isAdded: $isAdded, activity: ${activity != null}")
            android.util.Log.d("ScanFragment", "CartStore 아이템 수: ${CartStore.items.value?.size ?: 0}")
            
            val checkoutFragment = CheckoutFragment()
            android.util.Log.d("ScanFragment", "CheckoutFragment 생성 완료")
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            
            val mainActivity = activity as? MainActivity
            if (mainActivity != null) {
                android.util.Log.d("ScanFragment", "MainActivity pushFragment 호출")
                mainActivity.pushFragment(checkoutFragment)
                android.util.Log.d("ScanFragment", "MainActivity pushFragment 완료")
            } else {
                android.util.Log.e("ScanFragment", "MainActivity가 null")
            }
        } catch (e: Exception) {
            android.util.Log.e("ScanFragment", "결제 화면 이동 오류", e)
            e.printStackTrace()
            Toast.makeText(context, "결제 화면을 불러올 수 없습니다", Toast.LENGTH_SHORT).show()
        }
    }
    
    
    override fun onDestroyView() {
        super.onDestroyView()
        
        // 임시 파일 정리
        photoFile?.let { file ->
            if (file.exists()) {
                try {
                    file.delete()
                    android.util.Log.d("ScanFragment", "onDestroyView에서 임시 파일 삭제: ${file.absolutePath}")
                } catch (e: Exception) {
                    android.util.Log.w("ScanFragment", "onDestroyView에서 임시 파일 삭제 실패", e)
                }
            }
        }
        
        _binding = null
    }
    
    companion object {
        fun newInstance() = ScanFragment()
    }
}
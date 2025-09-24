package com.example.project_g.application.ui

import android.Manifest
import android.app.Dialog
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
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.project_g.R
import com.example.project_g.application.viewmodel.WasteApplicationViewModel
import com.example.project_g.databinding.FragmentCameraCaptureBinding
import com.example.project_g.network.NodeNetworkModule
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream

class CameraCaptureFragment : Fragment() {
    
    private var _binding: FragmentCameraCaptureBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var viewModel: WasteApplicationViewModel
    private var capturedImageUri: Uri? = null
    
    // 카메라 권한 요청
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            openCamera()
        } else {
            Toast.makeText(context, "카메라 권한이 필요합니다", Toast.LENGTH_SHORT).show()
        }
    }
    
    // 카메라 실행
    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            capturedImageUri?.let { uri ->
                displayCapturedImage(uri)
                binding.buttonAnalyze.visibility = View.VISIBLE
            }
        }
    }
    
    // 갤러리에서 이미지 선택
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            capturedImageUri = it
            displayCapturedImage(it)
            binding.buttonAnalyze.visibility = View.VISIBLE
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCameraCaptureBinding.inflate(inflater, container, false)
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
            pickImageLauncher.launch("image/*")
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
                requestPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }
    
    private fun openCamera() {
        val photoFile = File.createTempFile(
            "waste_photo_",
            ".jpg",
            requireContext().cacheDir
        )
        capturedImageUri = Uri.fromFile(photoFile)
        takePictureLauncher.launch(capturedImageUri)
    }
    
    private fun displayCapturedImage(uri: Uri) {
        try {
            val inputStream = requireContext().contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            binding.imageViewCaptured.setImageBitmap(bitmap)
            binding.imageViewCaptured.visibility = View.VISIBLE
            binding.textViewInstructions.visibility = View.GONE
        } catch (e: Exception) {
            Toast.makeText(context, "이미지를 불러올 수 없습니다", Toast.LENGTH_SHORT).show()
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
                val imageFile = uriToFile(uri)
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
    
    private fun displayAnalysisResult(analysis: com.example.project_g.network.AiAnalysisResult) {
        if (analysis.success) {
            analysis.analysis?.let { aiAnalysis ->
                binding.textViewAnalysisResult.text = buildString {
                    appendLine("분석 결과:")
                    appendLine("카테고리: ${aiAnalysis.category}")
                    appendLine("신뢰도: ${(aiAnalysis.confidence * 100).toInt()}%")
                    appendLine("재활용 가능: ${if (aiAnalysis.recyclable) "예" else "아니오"}")
                    appendLine("설명: ${aiAnalysis.description}")
                    appendLine("\n처리 방법:")
                    aiAnalysis.suggestions.forEach { suggestion ->
                        appendLine("• $suggestion")
                    }
                }
            }
        } else {
            binding.textViewAnalysisResult.text = "분석 실패: ${analysis.error}"
        }
        
        binding.textViewAnalysisResult.visibility = View.VISIBLE
        binding.buttonRetake.visibility = View.VISIBLE
    }
    
    private fun resetCamera() {
        capturedImageUri = null
        binding.imageViewCaptured.visibility = View.GONE
        binding.textViewAnalysisResult.visibility = View.GONE
        binding.buttonAnalyze.visibility = View.GONE
        binding.buttonRetake.visibility = View.GONE
        binding.textViewInstructions.visibility = View.VISIBLE
        viewModel.clearAnalysisResult()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    
    companion object {
        fun newInstance() = CameraCaptureFragment()
    }
}
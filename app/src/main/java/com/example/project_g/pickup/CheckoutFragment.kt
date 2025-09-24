// com.example.project_g.pickup.CheckoutFragment.kt
package com.example.project_g.pickup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.project_g.R
import com.example.project_g.common.HideBottomNav
import com.example.project_g.data.repository.CartStore
import com.example.project_g.databinding.FragmentCheckoutBinding
import com.example.project_g.main.ui.HistoryItem
import com.example.project_g.main.ui.HistoryLine
import com.example.project_g.main.ui.LocalHistoryStore
import com.example.project_g.main.ui.MainActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class CheckoutFragment : Fragment(), HideBottomNav {

    private var _binding: FragmentCheckoutBinding? = null
    private val binding get() = _binding!!

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    private enum class PaymentMethod { TOSS }
    private var selectedMethod: PaymentMethod = PaymentMethod.TOSS
    private var total: Long = 0L
    private var isPaymentProcessing: Boolean = false
    private var isPaymentCompleted: Boolean = false
    private var isFragmentDestroyed: Boolean = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCheckoutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 뒤로 가기 처리
        binding.backArrow.setOnClickListener {
            try {
                if (isAdded && activity != null) {
                    parentFragmentManager.popBackStack()
                }
            } catch (e: Exception) {
                android.util.Log.e("CheckoutFragment", "뒤로가기 실패", e)
                requireActivity().onBackPressedDispatcher.onBackPressed()
            }
        }

        // 토스페이먼츠만 사용하므로 결제 방법 선택 제거
        
        // 금액 표시 (토스페이먼츠만 사용하므로 고정)
        val subtotal = CartStore.subtotal()
        val fee = 3000L
        total = subtotal + fee
        binding.itemCostAmount.text     = "%,d".format(subtotal)
        binding.shippingCostAmount.text = "%,d".format(fee)
        binding.totalAmount.text        = "%,d".format(total)

        // 사용자 정보 로드
        loadUserInfo()

        // 결제 버튼 (토스페이먼츠만 사용)
        binding.payButton.setOnClickListener {
            if (isPaymentProcessing) {
                Toast.makeText(requireContext(), "결제 처리 중입니다. 잠시만 기다려주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            
            // 토스페이먼츠 결제 처리
            processTossPayment()
        }
        
        // CheckoutFragment 생성 완료
        android.util.Log.d("CheckoutFragment", "=== CheckoutFragment 생성 완료 ===")
        android.util.Log.d("CheckoutFragment", "CartStore 아이템 수: ${CartStore.items.value?.size ?: 0}")
        android.util.Log.d("CheckoutFragment", "총 금액: $total")
        android.util.Log.d("CheckoutFragment", "사용자가 '결제하기' 버튼을 눌러야 결제 처리 시작")
    }
    
    override fun onResume() {
        super.onResume()
        android.util.Log.d("CheckoutFragment", "=== onResume 호출됨 ===")
        android.util.Log.d("CheckoutFragment", "isPaymentCompleted: $isPaymentCompleted")
        android.util.Log.d("CheckoutFragment", "isFragmentDestroyed: $isFragmentDestroyed")
        android.util.Log.d("CheckoutFragment", "isPaymentProcessing: $isPaymentProcessing")
        android.util.Log.d("CheckoutFragment", "isAdded: $isAdded")
        android.util.Log.d("CheckoutFragment", "activity: ${activity != null}")
        
        // Fragment가 이미 파괴되었거나 결제가 완료된 경우 처리하지 않음
        if (isFragmentDestroyed || isPaymentCompleted) {
            android.util.Log.d("CheckoutFragment", "Fragment 파괴됨 또는 결제 완료됨 - 처리 건너뜀")
            return
        }
        
        // 결제 처리 중이었는데 장바구니가 비어있으면 결제 완료로 간주
        if (isPaymentProcessing) {
            val itemsNow = CartStore.items.value ?: emptyList()
            if (itemsNow.isEmpty()) {
                android.util.Log.d("CheckoutFragment", "결제 처리 중이었는데 장바구니가 비어있음 - 결제 완료로 간주")
                closeAfterPayment()
                return
            } else {
                android.util.Log.d("CheckoutFragment", "결제 처리 중 - 상태만 초기화 (WebView 재열기 방지)")
                // WebView가 이미 열려있으므로 상태만 초기화
                isPaymentProcessing = false
                if (!isFragmentDestroyed && _binding != null) {
                    binding.payButton.isEnabled = true
                    binding.payButton.text = "결제하기"
                }
            }
        }
    }
    
    /**
     * 결제 완료 여부 확인
     */
    private fun checkPaymentCompletion() {
        try {
            // 장바구니가 비어있으면 결제 완료로 간주
            val itemsNow = CartStore.items.value ?: emptyList()
            if (itemsNow.isEmpty() && isPaymentProcessing) {
                android.util.Log.d("CheckoutFragment", "결제 완료 감지 - Fragment 닫기")
                isPaymentProcessing = false
                
                // Fragment 닫기
                if (isAdded && activity != null) {
                    parentFragmentManager.popBackStack()
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("CheckoutFragment", "결제 완료 확인 오류", e)
        }
    }
    
    /**
     * 결제 완료 후 Fragment 닫기 (외부에서 호출)
     */
    fun closeAfterPayment() {
        try {
            android.util.Log.d("CheckoutFragment", "=== 외부에서 결제 완료 호출 ===")
            android.util.Log.d("CheckoutFragment", "isPaymentCompleted: $isPaymentCompleted")
            android.util.Log.d("CheckoutFragment", "isFragmentDestroyed: $isFragmentDestroyed")
            android.util.Log.d("CheckoutFragment", "isAdded: $isAdded")
            android.util.Log.d("CheckoutFragment", "activity: ${activity != null}")
            android.util.Log.d("CheckoutFragment", "isDetached: $isDetached")
            
            // 이미 처리된 경우 중복 처리 방지
            if (isPaymentCompleted || isFragmentDestroyed) {
                android.util.Log.w("CheckoutFragment", "이미 처리됨 - 중복 처리 방지")
                return
            }
            
            isPaymentProcessing = false
            isPaymentCompleted = true
            
            // MainActivity의 결제 성공 처리 호출
            val mainActivity = activity as? MainActivity
            if (mainActivity != null) {
                android.util.Log.d("CheckoutFragment", "MainActivity 결제 성공 처리 호출")
                mainActivity.handlePaymentSuccess("결제가 완료되었습니다.")
            } else {
                android.util.Log.w("CheckoutFragment", "MainActivity가 null - 결제 내역 저장 실패")
            }
            
            // WebView는 사용자가 직접 닫도록 함 (자동 닫기 제거)
            android.util.Log.d("CheckoutFragment", "WebView는 사용자가 직접 닫도록 함")
            
            // Fragment가 여전히 활성 상태인지 확인
            if (isAdded && activity != null && !isDetached && !isFragmentDestroyed) {
                android.util.Log.d("CheckoutFragment", "Fragment 닫기 실행")
                parentFragmentManager.popBackStack()
            } else {
                android.util.Log.w("CheckoutFragment", "Fragment가 이미 닫혔거나 비활성 상태")
            }
        } catch (e: Exception) {
            android.util.Log.e("CheckoutFragment", "결제 완료 후 닫기 오류", e)
        }
    }

    
    /**
     * Toss 결제 처리
     */
    private fun processTossPayment() {
        // 중복 실행 방지
        if (isPaymentProcessing || isPaymentCompleted || isFragmentDestroyed) {
            android.util.Log.w("CheckoutFragment", "결제 처리 중이거나 완료됨 - 중복 실행 방지")
            return
        }
        
        CoroutineScope(Dispatchers.Main).launch {
            try {
                // Fragment 상태 재확인
                if (isFragmentDestroyed || !isAdded || activity == null) {
                    android.util.Log.w("CheckoutFragment", "Fragment가 파괴되었거나 비활성 상태 - 결제 처리 중단")
                    return@launch
                }
                
                // 결제 처리 상태 설정
                isPaymentProcessing = true
                binding.payButton.isEnabled = false
                binding.payButton.text = "결제 처리 중..."
                
                val itemsNow = CartStore.items.value ?: emptyList()
                val orderName = if (itemsNow.isNotEmpty()) {
                    val first = itemsNow.first()
                    val qtyTotal = itemsNow.sumOf { it.quantity }
                    if (qtyTotal > 1) "${first.name} 외 ${qtyTotal - 1}개" else first.name
                } else {
                    "AI 분석 폐기물"
                }
                
                // 사용자 정보 가져오기
                val uid = auth.currentUser?.uid
                val customerName = auth.currentUser?.displayName ?: "고객"
                val customerEmail = auth.currentUser?.email ?: "customer@example.com"
                
                // 외부 브라우저로 체크아웃 페이지 열기 (딥링크 플로우)
                val checkoutUrl = "http://192.168.64.46:3001/api/payments/checkout" +
                        "?amount=${total}" +
                        "&orderName=" + java.net.URLEncoder.encode(orderName, "UTF-8") +
                        "&customerName=" + java.net.URLEncoder.encode(customerName, "UTF-8")

                android.util.Log.d("CheckoutFragment", "결제 URL: $checkoutUrl")
                android.util.Log.d("CheckoutFragment", "금액: $total, 주문명: $orderName, 고객명: $customerName")

                // 서버 연결 테스트
                testServerConnection(checkoutUrl)
                
            } catch (e: Exception) {
                android.util.Log.e("CheckoutFragment", "결제 처리 중 오류", e)
                Toast.makeText(requireContext(), "결제 처리 중 오류가 발생했습니다.", Toast.LENGTH_SHORT).show()
                
                // 오류 시에만 상태 해제
                resetPaymentState()
            }
        }
    }
    
    /**
     * 서버 연결 테스트 및 결제 페이지 열기
     */
    private fun testServerConnection(checkoutUrl: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                android.util.Log.d("CheckoutFragment", "서버 연결 테스트 시작")
                
                // 서버 연결 테스트
                val testUrl = "http://192.168.64.46:3001/api/payments/checkout?amount=1000&orderName=테스트&customerName=테스트"
                val testRequest = okhttp3.Request.Builder()
                    .url(testUrl)
                    .build()
                
                val client = okhttp3.OkHttpClient.Builder()
                    .connectTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                
                val response = client.newCall(testRequest).execute()
                android.util.Log.d("CheckoutFragment", "서버 응답 코드: ${response.code}")
                
                if (response.isSuccessful) {
                    android.util.Log.d("CheckoutFragment", "서버 연결 성공 - 결제 페이지 열기")
                    
                    // 메인 스레드에서 Chrome Custom Tabs 실행
                    CoroutineScope(Dispatchers.Main).launch {
                        openPaymentPage(checkoutUrl)
                    }
                } else {
                    android.util.Log.e("CheckoutFragment", "서버 연결 실패: ${response.code}")
                    CoroutineScope(Dispatchers.Main).launch {
                        // 서버 연결 실패 시 테스트 결제로 진행
                        android.util.Log.d("CheckoutFragment", "서버 연결 실패 - 테스트 결제로 진행")
                        Toast.makeText(requireContext(), "서버 연결 실패. 테스트 결제로 진행합니다.", Toast.LENGTH_SHORT).show()
                        openPaymentPage(checkoutUrl)
                    }
                }
                
            } catch (e: Exception) {
                android.util.Log.e("CheckoutFragment", "서버 연결 테스트 오류", e)
                CoroutineScope(Dispatchers.Main).launch {
                    // 서버 연결 오류 시에도 테스트 결제로 진행
                    android.util.Log.d("CheckoutFragment", "서버 연결 오류 - 테스트 결제로 진행")
                    Toast.makeText(requireContext(), "서버 연결 오류. 테스트 결제로 진행합니다.", Toast.LENGTH_SHORT).show()
                    openPaymentPage(checkoutUrl)
                }
            }
        }
    }
    
    /**
     * 결제 페이지 열기
     */
    private fun openPaymentPage(checkoutUrl: String) {
        try {
            // Fragment 상태 재확인
            if (isFragmentDestroyed || !isAdded || activity == null) {
                android.util.Log.w("CheckoutFragment", "Fragment가 파괴되었거나 비활성 상태 - 결제 페이지 열기 중단")
                resetPaymentState()
                return
            }
            
            val builder = androidx.browser.customtabs.CustomTabsIntent.Builder()
            
            // Custom Tabs 설정
            builder.setShowTitle(true)
            builder.setUrlBarHidingEnabled(true) // URL 바 숨기기
            
            // 닫기 버튼 표시
            builder.addDefaultShareMenuItem()
            
            // 툴바 색상 설정 (앱과 일치)
            builder.setToolbarColor(android.graphics.Color.parseColor("#FFFFFF"))
            
            // 닫기 버튼 아이콘 설정
            builder.setCloseButtonIcon(android.graphics.BitmapFactory.decodeResource(
                requireContext().resources, 
                android.R.drawable.ic_menu_close_clear_cancel
            ))
            
            // 애니메이션 설정
            builder.setStartAnimations(requireContext(), android.R.anim.slide_in_left, android.R.anim.slide_out_right)
            builder.setExitAnimations(requireContext(), android.R.anim.slide_in_left, android.R.anim.slide_out_right)
            
            val customTabsIntent = builder.build()
            
            // Custom Tabs Connection Callback 설정
            val connection = object : androidx.browser.customtabs.CustomTabsServiceConnection() {
                override fun onCustomTabsServiceConnected(name: android.content.ComponentName, client: androidx.browser.customtabs.CustomTabsClient) {
                    android.util.Log.d("CheckoutFragment", "Custom Tabs 서비스 연결됨")
                }
                
                override fun onServiceDisconnected(name: android.content.ComponentName) {
                    android.util.Log.d("CheckoutFragment", "Custom Tabs 서비스 연결 해제됨")
                }
            }
            
            // Custom Tabs 서비스 바인딩
            androidx.browser.customtabs.CustomTabsClient.bindCustomTabsService(requireContext(), "com.android.chrome", connection)
            
            // URL 유효성 검사
            val uri = android.net.Uri.parse(checkoutUrl)
            android.util.Log.d("CheckoutFragment", "파싱된 URI: $uri")
            
            // Custom Tabs 실행
            customTabsIntent.launchUrl(requireContext(), uri)
            android.util.Log.d("CheckoutFragment", "Chrome Custom Tabs 실행 완료")
            
        } catch (e: Exception) {
            android.util.Log.e("CheckoutFragment", "Chrome Custom Tabs 실행 오류", e)
            Toast.makeText(requireContext(), "결제 페이지를 열 수 없습니다: ${e.message}", Toast.LENGTH_LONG).show()
            resetPaymentState()
        }
    }
    
    /**
     * 사용자 정보 로드
     */
    private fun loadUserInfo() {
        val uid = auth.currentUser?.uid
        if (uid != null) {
            db.collection("users").document(uid).get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val address = document.getString("address") ?: "주소 정보 없음"
                        val phone = document.getString("phone") ?: "전화번호 정보 없음"
                        
                        binding.addressText.text = address
                        binding.phoneText.text = phone
                        
                        android.util.Log.d("CheckoutFragment", "사용자 정보 로드 완료: $address, $phone")
                    } else {
                        android.util.Log.w("CheckoutFragment", "사용자 문서가 존재하지 않습니다")
                        setDefaultUserInfo()
                    }
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("CheckoutFragment", "사용자 정보 로드 실패", e)
                    setDefaultUserInfo()
                }
        } else {
            setDefaultUserInfo()
        }
    }
    
    /**
     * 기본 사용자 정보 설정
     */
    private fun setDefaultUserInfo() {
        binding.addressText.text = "주소 정보를 불러올 수 없습니다"
        binding.phoneText.text = "전화번호 정보를 불러올 수 없습니다"
    }
    
    /**
     * 결제 상태 초기화 (WebView 재열기 방지)
     */
    private fun resetPaymentState() {
        try {
            android.util.Log.d("CheckoutFragment", "결제 상태 초기화 (WebView 재열기 방지)")
            isPaymentProcessing = false
            
            // Fragment가 파괴되지 않았고 binding이 유효한 경우에만 UI 업데이트
            if (!isFragmentDestroyed && _binding != null) {
                binding.payButton.isEnabled = true
                binding.payButton.text = "결제하기"
            }
            
            // WebView는 이미 열려있을 수 있으므로 다시 열지 않음
            android.util.Log.d("CheckoutFragment", "WebView 재열기 방지 - 상태만 초기화")
        } catch (e: Exception) {
            android.util.Log.e("CheckoutFragment", "결제 상태 초기화 오류", e)
        }
    }
    
    

    /**
     * 결제 내역 저장 (간단한 버전)
     */
    private fun savePaymentHistory(title: String, amount: Long) {
        val dateStr = SimpleDateFormat("yyyy.MM.dd", Locale.KOREA).format(Date())
        val itemsNow = CartStore.items.value ?: emptyList()
        
        // CartStore의 실제 아이템 정보 사용
        val historyItems = if (itemsNow.isNotEmpty()) {
            itemsNow.map { item ->
                    HistoryLine(
                    name = item.name,
                    unitPrice = item.unitPrice,
                    quantity = item.quantity,
                        photoUri = null
                )
            }
        } else {
            listOf(HistoryLine(name = title, unitPrice = amount, quantity = 1, photoUri = null))
        }

        val historyItem = HistoryItem(
            title = title,
            total = amount,
            date = dateStr,
            items = historyItems
        )

        savePaymentHistoryItem(historyItem)
    }
    
    private fun savePaymentHistoryItem(item: HistoryItem) {
        LocalHistoryStore.add(item)
        
        // Firestore에도 저장
        val uid = auth.currentUser?.uid
        if (uid != null) {
            db.collection("users").document(uid).collection("payments").add(item)
                .addOnSuccessListener {
                    android.util.Log.d("CheckoutFragment", "Firestore 저장 성공")
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("CheckoutFragment", "Firestore 저장 실패", e)
                }
        }
        
        // 결제 완료 후 자동 이동은 MainActivity에서 처리
    }

    override fun onDestroyView() {
        super.onDestroyView()
        android.util.Log.d("CheckoutFragment", "onDestroyView 호출됨")
        isFragmentDestroyed = true
        _binding = null
    }
}




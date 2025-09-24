// com/example/project_g/main/ui/MainActivity.kt
package com.example.project_g.main.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.commit
import com.example.project_g.R
import com.example.project_g.auth.ui.LoginActivity
import com.example.project_g.data.model.Prefs
import com.example.project_g.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var auth: FirebaseAuth
    
    // 결제 결과를 처리하는 BroadcastReceiver
    private val paymentResultReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            try {
                android.util.Log.d("MainActivity", "=== 브로드캐스트 수신 ===")
                android.util.Log.d("MainActivity", "액션: ${intent?.action}")
                
                // Activity가 파괴되었거나 저장된 상태인 경우 처리하지 않음
                if (isFinishing || isDestroyed) {
                    android.util.Log.w("MainActivity", "Activity가 파괴되었거나 종료 중 - 브로드캐스트 처리 건너뜀")
                    return
                }
                
                when (intent?.action) {
                    "com.example.project_g.PAYMENT_SUCCESS" -> {
                        android.util.Log.d("MainActivity", "결제 성공 브로드캐스트 수신")
                        val message = intent.getStringExtra("payment_message") ?: "결제 완료"
                        android.util.Log.d("MainActivity", "결제 성공 메시지: $message")
                        handlePaymentSuccess(message)
                    }
                    "com.example.project_g.PAYMENT_FAILED" -> {
                        android.util.Log.d("MainActivity", "결제 실패 브로드캐스트 수신")
                        val message = intent.getStringExtra("payment_message") ?: "결제 실패"
                        android.util.Log.d("MainActivity", "결제 실패 메시지: $message")
                        handlePaymentFailure(message)
                    }
                    else -> {
                        android.util.Log.w("MainActivity", "알 수 없는 브로드캐스트 액션: ${intent?.action}")
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("MainActivity", "브로드캐스트 처리 오류", e)
                e.printStackTrace()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 로컬 히스토리 초기화 (이미 가지고 있던 로직 유지)
        LocalHistoryStore.init(applicationContext)

        auth = FirebaseAuth.getInstance()

        val prefs = Prefs(this)
        val currentUser = auth.currentUser
        val fromLogin = intent.getBooleanExtra("from_login", false)
        val navigateToHome = intent.getBooleanExtra("navigate_to_home", false)

        // 1) 로그인 안 되어 있으면 로그인 화면
        if (currentUser == null) {
            android.util.Log.d("MainActivity", "currentUser가 null, 로그인 화면으로 이동")
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // 2) 런처/알림에서 바로 진입 + keepSignedIn 꺼져있으면 로그인 강제
        if (!fromLogin && !prefs.keepSignedIn) {
            android.util.Log.d("MainActivity", "keepSignedIn이 false, 로그인 강제")
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        
        android.util.Log.d("MainActivity", "로그인 상태 확인 완료, 사용자: ${currentUser.uid}")

        // BroadcastReceiver 등록
        try {
            val filter = IntentFilter().apply {
                addAction("com.example.project_g.PAYMENT_SUCCESS")
                addAction("com.example.project_g.PAYMENT_FAILED")
            }
            registerReceiver(paymentResultReceiver, filter)
            android.util.Log.d("MainActivity", "브로드캐스트 리시버 등록 완료")
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "브로드캐스트 리시버 등록 실패", e)
            e.printStackTrace()
        }

        // 첫 화면 설정
        if (savedInstanceState == null) {
            // 결제 완료 후 홈 화면으로 이동하는 경우
            if (navigateToHome) {
                android.util.Log.d("MainActivity", "결제 완료 후 홈 화면으로 이동")
                replaceTopLevel(HomeFragment())
                binding.bottomNavigationView.selectedItemId = R.id.navigation_home
            } else {
                // 딥링크 결과가 없을 때만 홈 화면 표시
                replaceTopLevel(HomeFragment())
                binding.bottomNavigationView.selectedItemId = R.id.navigation_home
            }
        } else {
            // 복구 시 바텀네비 가시성 동기화
            supportFragmentManager.findFragmentById(R.id.container)?.let { toggleBottomBarFor(it) }
        }

        // 백스택 변경될 때마다 바텀네비 표시/숨김 동기화
        supportFragmentManager.addOnBackStackChangedListener {
            supportFragmentManager.findFragmentById(R.id.container)?.let { toggleBottomBarFor(it) }
        }

        // 프래그먼트 라이프사이클에서 포커스가 넘어올 때도 동기화 (보다 탄탄하게)
        supportFragmentManager.registerFragmentLifecycleCallbacks(
            object : FragmentManager.FragmentLifecycleCallbacks() {
                override fun onFragmentResumed(fm: FragmentManager, f: Fragment) {
                    toggleBottomBarFor(f)
                }
            },
            true
        )
        
        // 뒤로 가기 처리
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                handleBackPressed()
            }
        })
        

        // 하단 내비
        binding.bottomNavigationView.setOnItemSelectedListener { item ->
            android.util.Log.d("MainActivity", "OnItemSelectedListener 호출: ${item.itemId}")
            when (item.itemId) {
                R.id.navigation_home -> { 
                    android.util.Log.d("MainActivity", "홈 선택됨")
                    replaceTopLevel(HomeFragment())
                    true 
                }
                R.id.navigation_history -> { 
                    android.util.Log.d("MainActivity", "이용내역 선택됨")
                    replaceTopLevel(HistoryFragment())
                    true 
                }
                R.id.navigation_community -> { 
                    android.util.Log.d("MainActivity", "커뮤니티 선택됨")
                    replaceTopLevel(CommunityFragment())
                    true 
                }
                R.id.navigation_settings -> { 
                    android.util.Log.d("MainActivity", "설정 선택됨")
                    replaceTopLevel(SettingsFragment())
                    true 
                }
                else -> {
                    android.util.Log.w("MainActivity", "알 수 없는 아이템 선택: ${item.itemId}")
                    false
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        android.util.Log.d("MainActivity", "onResume 호출됨")
        
        // 딥링크 결제 결과 처리 (현재는 BroadcastReceiver 사용)
        handlePaymentResult()
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(paymentResultReceiver)
            android.util.Log.d("MainActivity", "브로드캐스트 리시버 해제 완료")
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "브로드캐스트 리시버 해제 실패", e)
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        
        android.util.Log.d("MainActivity", "=== onNewIntent 호출됨 ===")
        android.util.Log.d("MainActivity", "새로운 Intent: $intent")
        
        // close_webview Intent 처리 (현재는 사용하지 않음)
        if (intent?.data?.toString() == "myapp://close_webview") {
            android.util.Log.d("MainActivity", "close_webview Intent 수신 (자동 닫기 비활성화)")
            return
        }
        
        // BroadcastReceiver로 결제 결과를 처리하므로 onNewIntent에서는 처리하지 않음
        // 중복 처리를 방지하기 위해 제거
        android.util.Log.d("MainActivity", "onNewIntent - BroadcastReceiver로 결제 결과 처리하므로 여기서는 처리하지 않음")
    }

    /** 탑 레벨(메인 4탭) 전환: 기존 서브 백스택은 싹 비우고 교체 */
    fun replaceTopLevel(fragment: Fragment) {
        android.util.Log.d("MainActivity", "replaceTopLevel 호출: ${fragment::class.java.simpleName}")
        
        try {
            // Activity 상태 확인
            if (isFinishing || isDestroyed) {
                android.util.Log.w("MainActivity", "Activity가 파괴되었거나 종료 중 - Fragment 전환 건너뜀")
                return
            }
            
            // FragmentManager 상태 확인
            if (supportFragmentManager.isStateSaved) {
                android.util.Log.w("MainActivity", "FragmentManager 상태가 저장됨, Fragment 전환 건너뜀")
                return
            }
            
            // Fragment가 이미 추가되어 있는지 확인
            val currentFragment = supportFragmentManager.findFragmentById(R.id.container)
            if (currentFragment != null && currentFragment::class.java.simpleName == fragment::class.java.simpleName) {
                android.util.Log.d("MainActivity", "동일한 Fragment가 이미 표시됨: ${fragment::class.java.simpleName}")
                return
            }
            
            // 다른 탭에서 남아있던 서브 백스택 제거
            if (supportFragmentManager.backStackEntryCount > 0) {
                android.util.Log.d("MainActivity", "백스택 정리 중...")
                supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
            }

            supportFragmentManager.commit {
                setReorderingAllowed(true)
                setCustomAnimations(
                    R.anim.slide_in_right,  // enter
                    R.anim.slide_out_left,  // exit
                    R.anim.slide_in_left,   // popEnter
                    R.anim.slide_out_right  // popExit
                )
                replace(R.id.container, fragment)
                addToBackStack(fragment::class.java.simpleName)
            }
            
            // 탑 레벨은 바텀네비 보이도록
            toggleBottomBarFor(fragment)
            
            android.util.Log.d("MainActivity", "replaceTopLevel 완료: ${fragment::class.java.simpleName}")
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "replaceTopLevel 오류", e)
            e.printStackTrace()
            // 오류 발생 시에도 앱이 종료되지 않도록 예외를 던지지 않음
        }
    }

    /** 서브 화면(상세/작성/스캔 등) 진입: 백스택에 쌓고 바텀네비 숨김 */
    fun pushFragment(fragment: Fragment) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            setCustomAnimations(
                R.anim.slide_in_right,
                R.anim.slide_out_left,
                R.anim.slide_in_left,
                R.anim.slide_out_right
            )
            replace(R.id.container, fragment)
            addToBackStack(fragment::class.java.simpleName)
        }
        toggleBottomBarFor(fragment)
    }

    /** 현재 화면에 따라 바텀네비 표시/숨김 (카드 컨테이너ごと) */
    private fun toggleBottomBarFor(fragment: Fragment) {
        val visible = when (fragment) {
            is HomeFragment,
            is HistoryFragment,
            is CommunityFragment,
            is SettingsFragment -> true
            else -> false
        }
        // 카드 컨테이너(bnvContainer) 자체를 토글해야 배경만 남는 현상 방지
        binding.bnvContainer.visibility = if (visible) View.VISIBLE else View.GONE
    }

    /** 외부에서 탭 선택하려면 사용 */
    fun selectTab(menuId: Int) {
        android.util.Log.d("MainActivity", "selectTab 호출: menuId=$menuId")
        
        try {
            // Fragment 전환 먼저 처리
            when (menuId) {
                R.id.navigation_home -> { 
                    android.util.Log.d("MainActivity", "HomeFragment로 이동")
                    replaceTopLevel(HomeFragment())
                }
                R.id.navigation_history -> { 
                    android.util.Log.d("MainActivity", "HistoryFragment로 이동")
                    replaceTopLevel(HistoryFragment())
                }
                R.id.navigation_community -> { 
                    android.util.Log.d("MainActivity", "CommunityFragment로 이동")
                    replaceTopLevel(CommunityFragment())
                }
                R.id.navigation_settings -> { 
                    android.util.Log.d("MainActivity", "SettingsFragment로 이동")
                    replaceTopLevel(SettingsFragment())
                }
                else -> {
                    android.util.Log.w("MainActivity", "알 수 없는 menuId: $menuId")
                    return
                }
            }
            
            // Fragment 전환 성공 후 하단 네비게이션 업데이트
            binding.bottomNavigationView.selectedItemId = menuId
            android.util.Log.d("MainActivity", "selectTab 완료: menuId=$menuId")
            
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "selectTab 오류", e)
            e.printStackTrace()
            // 예외를 다시 던지지 않음으로써 앱 크래시 방지
        }
    }
    
    /** SuccessFragment에서 이용내역으로 이동할 때 사용 */
    fun goToHistory() {
        android.util.Log.d("MainActivity", "goToHistory 호출")
        try {
            replaceTopLevel(HistoryFragment())
            binding.bottomNavigationView.selectedItemId = R.id.navigation_history
            android.util.Log.d("MainActivity", "goToHistory 완료")
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "goToHistory 오류", e)
            e.printStackTrace()
        }
    }

    /** 딥링크 결제 결과 처리 (현재는 BroadcastReceiver 사용) */
    private fun handlePaymentResult() {
        // 현재는 BroadcastReceiver를 사용하므로 이 함수는 사용하지 않음
        // onResume에서 호출하면 사진 선택 시에도 홈으로 이동하는 문제 발생
        android.util.Log.d("MainActivity", "handlePaymentResult 호출됨 (BroadcastReceiver 사용으로 인해 무시)")
        
        // 테스트용: 결제 내역이 있는지 확인하고 저장
        val itemsNow = com.example.project_g.data.repository.CartStore.items.value ?: emptyList()
        if (itemsNow.isNotEmpty()) {
            android.util.Log.d("MainActivity", "장바구니에 아이템이 있음 - 결제 내역 저장 시도")
            savePaymentHistoryFromCart()
        } else {
            android.util.Log.d("MainActivity", "장바구니가 비어있음")
        }
    }
    
    /**
     * CheckoutFragment 닫기
     */
    private fun closeCheckoutFragment() {
        try {
            android.util.Log.d("MainActivity", "CheckoutFragment 닫기 시작")
            
            // Activity 상태 확인
            if (isFinishing || isDestroyed) {
                android.util.Log.w("MainActivity", "Activity가 파괴되었거나 종료 중 - CheckoutFragment 닫기 건너뜀")
                return
            }
            
            // FragmentManager 상태 확인
            if (supportFragmentManager.isStateSaved) {
                android.util.Log.w("MainActivity", "FragmentManager 상태가 저장됨, CheckoutFragment 닫기 건너뜀")
                return
            }
            
            // 현재 Fragment가 CheckoutFragment인지 확인
            val currentFragment = supportFragmentManager.findFragmentById(R.id.container)
            if (currentFragment is com.example.project_g.pickup.CheckoutFragment) {
                android.util.Log.d("MainActivity", "CheckoutFragment 발견 - 닫기")
                currentFragment.closeAfterPayment()
            } else {
                android.util.Log.d("MainActivity", "CheckoutFragment가 아님 - 백스택에서 CheckoutFragment 찾기")
                // 백스택에서 CheckoutFragment 찾아서 제거
                val backStackEntries = supportFragmentManager.backStackEntryCount
                for (i in backStackEntries - 1 downTo 0) {
                    val entry = supportFragmentManager.getBackStackEntryAt(i)
                    if (entry.name == "CheckoutFragment") {
                        android.util.Log.d("MainActivity", "백스택에서 CheckoutFragment 발견 - 제거")
                        supportFragmentManager.popBackStack(entry.id, 0)
                        break
                    }
                }
            }
            
            android.util.Log.d("MainActivity", "CheckoutFragment 닫기 완료")
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "CheckoutFragment 닫기 오류", e)
            e.printStackTrace()
        }
    }
    
    /**
     * 백스택을 완전히 정리하고 HistoryFragment로 이동
     */
    private fun clearBackStackAndNavigateToHistory() {
        try {
            android.util.Log.d("MainActivity", "clearBackStackAndNavigateToHistory 시작")
            
            // Activity 상태 확인
            if (isFinishing || isDestroyed) {
                android.util.Log.w("MainActivity", "Activity가 파괴되었거나 종료 중 - HistoryFragment 이동 건너뜀")
                return
            }
            
            // FragmentManager 상태 확인
            if (supportFragmentManager.isStateSaved) {
                android.util.Log.w("MainActivity", "FragmentManager 상태가 저장됨, HistoryFragment 이동 건너뜀")
                return
            }
            
            // 모든 백스택 제거
            if (supportFragmentManager.backStackEntryCount > 0) {
                android.util.Log.d("MainActivity", "백스택 정리 중...")
                supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
            }
            
            // HistoryFragment로 이동
            supportFragmentManager.commit {
                setReorderingAllowed(true)
                setCustomAnimations(
                    R.anim.slide_in_right,
                    R.anim.slide_out_left,
                    R.anim.slide_in_left,
                    R.anim.slide_out_right
                )
                replace(R.id.container, HistoryFragment())
                addToBackStack("HistoryFragment")
            }
            
            // 하단 네비게이션 업데이트
            binding.bottomNavigationView.selectedItemId = R.id.navigation_history
            
            // 바텀네비 표시
            binding.bnvContainer.visibility = View.VISIBLE
            
            android.util.Log.d("MainActivity", "HistoryFragment로 이동 완료")
            
            // 이동 완료 확인을 위한 추가 로그
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                try {
                    val currentFragment = supportFragmentManager.findFragmentById(R.id.container)
                    android.util.Log.d("MainActivity", "현재 Fragment: ${currentFragment?.javaClass?.simpleName}")
                    android.util.Log.d("MainActivity", "하단 네비게이션 선택된 아이템: ${binding.bottomNavigationView.selectedItemId}")
                    android.util.Log.d("MainActivity", "바텀네비 표시 상태: ${binding.bnvContainer.visibility}")
                } catch (e: Exception) {
                    android.util.Log.e("MainActivity", "이동 완료 확인 오류", e)
                }
            }, 1000)
            
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "HistoryFragment 이동 중 오류", e)
            e.printStackTrace()
            
            // 오류 발생 시에도 최소한 홈으로 이동
            try {
                if (!isFinishing && !isDestroyed) {
                    replaceTopLevel(HomeFragment())
                    binding.bottomNavigationView.selectedItemId = R.id.navigation_home
                    android.util.Log.d("MainActivity", "오류 발생으로 홈으로 이동")
                }
            } catch (e2: Exception) {
                android.util.Log.e("MainActivity", "홈으로 이동도 실패", e2)
            }
        }
    }
    
    /**
     * 뒤로 가기 처리
     */
    private fun handleBackPressed() {
        android.util.Log.d("MainActivity", "뒤로 가기 처리 시작")
        
        // 백스택이 있으면 Fragment 뒤로가기
        if (supportFragmentManager.backStackEntryCount > 0) {
            android.util.Log.d("MainActivity", "백스택에서 Fragment 제거")
            supportFragmentManager.popBackStack()
        } else {
            // 백스택이 없으면 앱 종료
            android.util.Log.d("MainActivity", "백스택 없음, 앱 종료")
            finish()
        }
    }
    
    /**
     * 결제 성공 처리
     */
    fun handlePaymentSuccess(message: String) {
        try {
            android.util.Log.d("MainActivity", "=== 결제 성공 처리 시작 ===")
            android.util.Log.d("MainActivity", "결제 성공 메시지: $message")
            
            // Activity 상태 확인
            if (isFinishing || isDestroyed) {
                android.util.Log.w("MainActivity", "Activity가 파괴되었거나 종료 중 - 결제 성공 처리 건너뜀")
                return
            }
            
            // CheckoutFragment 닫기
            closeCheckoutFragment()
            
            // 결제 내역 저장 (장바구니 아이템 기반)
            savePaymentHistoryFromCart()
            
            // 성공 메시지 표시
            android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
            
            // 잠시 후 HistoryFragment로 이동 (UI 업데이트를 위해)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                try {
                    android.util.Log.d("MainActivity", "지연된 HistoryFragment 이동 시작")
                    clearBackStackAndNavigateToHistory()
                    
                    // WebView는 사용자가 직접 닫도록 함 (자동 닫기 제거)
                    
                } catch (e: Exception) {
                    android.util.Log.e("MainActivity", "지연된 HistoryFragment 이동 오류", e)
                    // 오류 시 홈으로 이동
                    try {
                        replaceTopLevel(HomeFragment())
                        binding.bottomNavigationView.selectedItemId = R.id.navigation_home
                    } catch (e2: Exception) {
                        android.util.Log.e("MainActivity", "홈으로 이동도 실패", e2)
                    }
                }
            }, 500) // 0.5초 지연
            
            android.util.Log.d("MainActivity", "=== 결제 성공 처리 완료 ===")
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "결제 성공 처리 오류", e)
            e.printStackTrace()
            
            // 오류 발생 시에도 최소한 홈으로 이동
            try {
                android.widget.Toast.makeText(this, "결제 처리 중 오류가 발생했습니다.", android.widget.Toast.LENGTH_SHORT).show()
                replaceTopLevel(HomeFragment())
                binding.bottomNavigationView.selectedItemId = R.id.navigation_home
            } catch (e2: Exception) {
                android.util.Log.e("MainActivity", "홈으로 이동도 실패", e2)
            }
        }
    }
    
    /**
     * 결제 실패 처리
     */
    private fun handlePaymentFailure(message: String) {
        try {
            android.util.Log.d("MainActivity", "결제 실패 처리: $message")
            
            // 실패 메시지 표시
            android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
            
            // 홈 탭으로 이동
            selectTab(R.id.navigation_home)
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "결제 실패 처리 오류", e)
            e.printStackTrace()
        }
    }
    
    /**
     * 장바구니 아이템을 기반으로 결제 내역 저장
     */
    private fun savePaymentHistoryFromCart() {
        try {
            android.util.Log.d("MainActivity", "결제 내역 저장 시작")
            val itemsNow = com.example.project_g.data.repository.CartStore.items.value ?: emptyList()
            android.util.Log.d("MainActivity", "장바구니 아이템 개수: ${itemsNow.size}")
            
            if (itemsNow.isNotEmpty()) {
                val first = itemsNow.first()
                val qtyTotal = itemsNow.sumOf { it.quantity }
                val title = if (qtyTotal > 1) "${first.name} 외 ${qtyTotal - 1}개" else first.name
                
                val lines = itemsNow.map { item ->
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
                
                // 디버깅: HistoryItem 생성 확인
                android.util.Log.d("MainActivity", "HistoryItem 생성 완료: $title, 총액: $total")
                android.util.Log.d("MainActivity", "HistoryItem thumb: ${historyItem.thumb}")
                android.util.Log.d("MainActivity", "first.photoUri: ${first.photoUri}")
                android.util.Log.d("MainActivity", "thumb 길이: ${historyItem.thumb.length}")
                
                // 로컬 저장소에 저장
                try {
                    com.example.project_g.main.ui.LocalHistoryStore.add(historyItem)
                    android.util.Log.d("MainActivity", "로컬 저장소 저장 완료")
                } catch (e: Exception) {
                    android.util.Log.e("MainActivity", "로컬 저장소 저장 실패", e)
                }
                
                // Firestore에도 저장
                val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                if (uid != null) {
                    try {
                        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                            .collection("users").document(uid).collection("payments").add(historyItem)
                            .addOnSuccessListener {
                                android.util.Log.d("MainActivity", "Firestore 저장 성공")
                            }
                            .addOnFailureListener { e ->
                                android.util.Log.e("MainActivity", "Firestore 저장 실패", e)
                            }
                    } catch (e: Exception) {
                        android.util.Log.e("MainActivity", "Firestore 저장 중 오류", e)
                    }
                }
                
                android.util.Log.d("MainActivity", "결제 내역 저장 완료: $title, 총액: $total")
            } else {
                android.util.Log.w("MainActivity", "장바구니가 비어있어서 결제 내역을 저장할 수 없습니다")
            }
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "결제 내역 저장 중 오류", e)
            e.printStackTrace()
        }
    }
}

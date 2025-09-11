// com/example/project_g/main/ui/MainActivity.kt
package com.example.project_g.main.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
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

        // 1) 로그인 안 되어 있으면 로그인 화면
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // 2) 런처/알림에서 바로 진입 + keepSignedIn 꺼져있으면 로그인 강제
        if (!fromLogin && !prefs.keepSignedIn) {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // 첫 화면
        if (savedInstanceState == null) {
            replaceTopLevel(HomeFragment())
            binding.bottomNavigationView.selectedItemId = R.id.navigation_home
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

        // 하단 내비
        binding.bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> { replaceTopLevel(HomeFragment()); true }
                R.id.navigation_history -> { replaceTopLevel(HistoryFragment()); true }
                R.id.navigation_community -> { replaceTopLevel(CommunityFragment()); true }
                R.id.navigation_settings -> { replaceTopLevel(SettingsFragment()); true }
                else -> false
            }
        }
    }

    /** 탑 레벨(메인 4탭) 전환: 기존 서브 백스택은 싹 비우고 교체 */
    private fun replaceTopLevel(fragment: Fragment) {
        // 다른 탭에서 남아있던 서브 백스택 제거
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)

        supportFragmentManager.commit {
            setReorderingAllowed(true)
            setCustomAnimations(
                R.anim.slide_in_right,  // enter
                R.anim.slide_out_left,  // exit
                R.anim.slide_in_left,   // popEnter
                R.anim.slide_out_right  // popExit
            )
            replace(R.id.container, fragment)
        }
        // 탑 레벨은 바텀네비 보이도록
        toggleBottomBarFor(fragment)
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
        binding.bottomNavigationView.selectedItemId = menuId
    }
}

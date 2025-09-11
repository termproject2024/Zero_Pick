package com.example.project_g.auth.ui

import android.content.Intent
import android.os.Bundle
import android.text.method.PasswordTransformationMethod
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import com.example.project_g.common.SlideActivity
import com.example.project_g.databinding.ActivityLoginBinding
import com.example.project_g.main.ui.MainActivity
import com.example.project_g.data.model.Prefs
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : SlideActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private var passwordVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // 이전 keepSignedIn 값 복원
        binding.cbKeepSignedIn.isChecked = Prefs(this).keepSignedIn

        // 🔒 눈(보이기/숨기기) 토글: drawableEnd 터치 감지
        binding.editTextPassword.apply {
            transformationMethod = PasswordTransformationMethod.getInstance()
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_UP) {
                    val dEnd = compoundDrawablesRelative[2] // end/right
                    if (dEnd != null) {
                        val touchStart = width - paddingEnd - dEnd.bounds.width()
                        if (event.x >= touchStart) {
                            passwordVisible = !passwordVisible
                            transformationMethod = if (passwordVisible) null
                            else PasswordTransformationMethod.getInstance()
                            setSelection(text?.length ?: 0)
                            return@setOnTouchListener true
                        }
                    }
                }
                false
            }
        }

        // 로그인 버튼
        binding.buttonLogin.setOnClickListener {
            val email = binding.editTextId.text.toString().trim()
            val password = binding.editTextPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "아이디와 비밀번호를 입력해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        // ✅ 체크박스 상태 저장
                        Prefs(this).keepSignedIn = binding.cbKeepSignedIn.isChecked

                        Toast.makeText(this, "로그인 성공!", Toast.LENGTH_SHORT).show()

                        // ✅ Main 으로 이동 시, '방금 로그인했다' 플래그 전달
                        startActivity(
                            Intent(this, MainActivity::class.java).putExtra("from_login", true)
                        )
                        finish()
                    } else {
                        binding.textViewLoginError.visibility = View.VISIBLE
                        binding.textViewLoginError.text = "아이디 또는 비밀번호가 일치하지 않습니다."
                    }
                }
        }

        // 회원가입 이동 (앞으로 전환 자동)
        binding.textViewGoToSignup.setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }
    }
}

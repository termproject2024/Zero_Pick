package com.example.project_g.auth.ui

import android.content.Intent
import android.os.Bundle
import com.example.project_g.common.SlideActivity
import com.example.project_g.databinding.ActivitySignupDoneBinding

class SignupDoneActivity : SlideActivity() {

    private lateinit var binding: ActivitySignupDoneBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignupDoneBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.loginButtonDone.setOnClickListener {
            // Done → Login (스택 클리어: 뒤로가기 시 회원가입 화면으로 못 돌아오게)
            startActivity(
                Intent(this, LoginActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
            )
        }
    }
}

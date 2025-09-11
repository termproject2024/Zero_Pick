package com.example.project_g.auth.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.example.project_g.common.SlideActivity
import com.example.project_g.databinding.ActivitySignupBinding

class SignupActivity : SlideActivity() {

    private lateinit var binding: ActivitySignupBinding
    private val REQ_ADDRESS = 9001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 뒤로가기: 자동으로 뒤로 전환 애니메이션 적용 (SlideActivity.finish())
        binding.backButton.setOnClickListener { finish() }

        // 주소검색: AddressWebActivity로 이동 (앞으로 전환 자동 적용)
        binding.addressSearchButton.setOnClickListener {
            startActivityForResult(
                Intent(this, com.example.project_g.address.AddressWebActivity::class.java),
                REQ_ADDRESS
            )
        }

        // 회원가입 다음 단계(성별 선택)로 이동 (앞으로 전환 자동 적용)
        binding.signupButton.setOnClickListener {
            val email = binding.emailInput.text.toString().trim()
            val password = binding.passwordInput.text.toString().trim()
            val nickname = binding.nicknameInput.text.toString().trim()
            val phone = binding.phoneInput.text.toString().trim()
            val address = binding.addressInput.text.toString().trim()
            val dong = binding.dongInput.text.toString().trim()
            val hosu = binding.hosuInput.text.toString().trim()

            if (email.isEmpty() || password.isEmpty() || nickname.isEmpty()
                || phone.isEmpty() || address.isEmpty() || dong.isEmpty() || hosu.isEmpty()
            ) {
                Toast.makeText(this, "모든 정보를 입력해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            startActivity(Intent(this, SignupChooseActivity::class.java).apply {
                putExtra("email", email)
                putExtra("password", password)
                putExtra("nickname", nickname)
                putExtra("phone", phone)
                putExtra("address", address)
                putExtra("dong", dong)
                putExtra("hosu", hosu)
            })
        }
    }

    // 주소검색 결과 반영
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_ADDRESS && resultCode == Activity.RESULT_OK) {
            binding.addressInput.setText(data?.getStringExtra("selected_address").orEmpty())
        }
    }
}

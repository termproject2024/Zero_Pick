package com.example.project_g.auth.ui

import android.content.Intent
import android.os.Bundle
import android.widget.*
import com.example.project_g.R
import com.example.project_g.common.SlideActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SignupChooseActivity : SlideActivity() {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private lateinit var femaleIcon: ImageButton
    private lateinit var maleIcon: ImageButton
    private lateinit var confirmButton: Button
    private var selectedGender: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup_choose)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val backButton = findViewById<ImageButton>(R.id.back_button)
        femaleIcon = findViewById(R.id.female_icon)
        maleIcon = findViewById(R.id.male_icon)
        confirmButton = findViewById(R.id.confirm_button)

        // 초기: 비활성
        setActivated(false, false)

        femaleIcon.setOnClickListener { selectGender("여성") }
        maleIcon.setOnClickListener { selectGender("남성") }

        confirmButton.setOnClickListener {
            if (selectedGender != null) {
                saveUserGender(selectedGender)
            } else {
                Toast.makeText(this, "성별을 선택해주세요.", Toast.LENGTH_SHORT).show()
            }
        }

        backButton.setOnClickListener { finish() } // SlideActivity 가 뒤로 전환 적용
    }

    private fun selectGender(gender: String) {
        selectedGender = gender
        val isFemale = gender == "여성"
        setActivated(isFemale, !isFemale)

        // 눌렀을 때 ‘뿅’ 애니메이션
        val target = if (isFemale) femaleIcon else maleIcon
        target.animate()
            .scaleX(1.06f).scaleY(1.06f).setDuration(120)
            .withEndAction { target.animate().scaleX(1f).scaleY(1f).setDuration(80).start() }
            .start()
    }

    private fun setActivated(female: Boolean, male: Boolean) {
        femaleIcon.isActivated = female
        maleIcon.isActivated = male
    }

    private fun saveUserGender(gender: String?) {
        val email = intent.getStringExtra("email") ?: ""
        val password = intent.getStringExtra("password") ?: ""
        val nickname = intent.getStringExtra("nickname") ?: ""
        val phone = intent.getStringExtra("phone") ?: ""
        val address = intent.getStringExtra("address") ?: ""
        val dong = intent.getStringExtra("dong") ?: ""
        val hosu = intent.getStringExtra("hosu") ?: ""

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val userId = auth.currentUser?.uid ?: return@addOnCompleteListener

                    // ✅ 선택된 성별 기반 아바타 키 저장 (드로어블 이름과 매핑)
                    val avatarKey = if (gender == "여성") "women" else "men"

                    val user = hashMapOf(
                        "email" to email,
                        "nickname" to nickname,
                        "phone" to phone,
                        "address" to address,
                        "dong" to dong,
                        "hosu" to hosu,
                        "gender" to gender,
                        "avatar" to avatarKey   // ← 추가/보완
                    )

                    firestore.collection("users").document(userId)
                        .set(user as Map<String, Any>)
                        .addOnSuccessListener {
                            Toast.makeText(this, "회원가입 완료!", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this, SignupDoneActivity::class.java)) // 앞으로 전환 자동
                            // finish()는 선택 (스택 정리 원하면 활성화)
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "정보 저장 실패: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    Toast.makeText(this, "회원가입 실패: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish() // 뒤로 전환 자동
    }
}

package com.example.project_g.profile.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.project_g.R
import com.example.project_g.address.AddressWebActivity
import com.example.project_g.common.HideBottomNav
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileEditFragment : Fragment(R.layout.fragment_profile_edit), HideBottomNav {

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    private lateinit var tvEmail: TextView
    private lateinit var etNickname: EditText
    private lateinit var etPhone: EditText
    private lateinit var etAddress: EditText
    private lateinit var etDong: EditText
    private lateinit var etHosu: EditText
    private lateinit var btnAddressSearch: View
    private lateinit var btnSave: Button
    private lateinit var progress: ProgressBar
    private lateinit var toolbar: com.google.android.material.appbar.MaterialToolbar

    private val addrLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val addr = result.data?.getStringExtra("address").orEmpty()
            if (addr.isNotEmpty()) etAddress.setText(addr)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        toolbar = view.findViewById(R.id.toolbar)
        tvEmail = view.findViewById(R.id.tvEmail)
        etNickname = view.findViewById(R.id.etNickname)
        etPhone = view.findViewById(R.id.etPhone)
        etAddress = view.findViewById(R.id.etAddress)
        etDong = view.findViewById(R.id.etDong)
        etHosu = view.findViewById(R.id.etHosu)
        btnAddressSearch = view.findViewById(R.id.addressSearchButton)
        btnSave = view.findViewById(R.id.btnSave)
        progress = view.findViewById(R.id.progress)

        // 툴바 뒤로가기
        toolbar.setNavigationOnClickListener { 
            try {
                findNavController().navigateUp()
            } catch (e: Exception) {
                android.util.Log.e("ProfileEditFragment", "툴바 네비게이션 오류", e)
                // 네비게이션 실패 시 액티비티 종료로 대체
                activity?.finish()
            }
        }

        // 인자(설정 화면에서 전달) 우선 사용하고, 필요시 서버 fetch
        val argEmail = arguments?.getString("email").orEmpty()
        val argNickname = arguments?.getString("nickname").orEmpty()
        val argPhone = arguments?.getString("phone").orEmpty()
        val argAddress = arguments?.getString("address").orEmpty()

        tvEmail.text = argEmail
        etNickname.setText(argNickname)
        etPhone.setText(argPhone)
        etAddress.setText(argAddress)

        // 서버 값 보정(인자가 비어 있으면 Firestore에서 보충)
        val uid = auth.currentUser?.uid
        if (uid != null && (argNickname.isEmpty() || argPhone.isEmpty() || argAddress.isEmpty())) {
            progress(true)
            db.collection("users").document(uid).get()
                .addOnSuccessListener { d ->
                    if (argNickname.isEmpty()) etNickname.setText(d.getString("nickname").orEmpty())
                    if (argPhone.isEmpty()) etPhone.setText(d.getString("phone").orEmpty())
                    if (argAddress.isEmpty()) etAddress.setText(d.getString("address").orEmpty())
                }
                .addOnCompleteListener { progress(false) }
        }

        // 주소검색
        btnAddressSearch.setOnClickListener {
            addrLauncher.launch(Intent(requireContext(), AddressWebActivity::class.java))
        }

        // 저장
        btnSave.setOnClickListener { saveProfile() }
    }

    private fun saveProfile() {
        val uid = auth.currentUser?.uid ?: run {
            Toast.makeText(requireContext(), "로그인이 필요합니다.", Toast.LENGTH_SHORT).show()
            return
        }

        val nickname = etNickname.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val address = etAddress.text.toString().trim()
        val dong = etDong.text.toString().trim()
        val hosu = etHosu.text.toString().trim()

        if (nickname.isEmpty() || phone.isEmpty() || address.isEmpty()) {
            Toast.makeText(requireContext(), "닉네임/전화/주소는 필수입니다.", Toast.LENGTH_SHORT).show()
            return
        }

        progress(true)
        val updates = hashMapOf<String, Any>(
            "nickname" to nickname,
            "phone" to phone,
            "address" to address
        ).apply {
            if (dong.isNotEmpty()) put("dong", dong)
            if (hosu.isNotEmpty()) put("hosu", hosu)
        }

        db.collection("users").document(uid).update(updates)
            .addOnSuccessListener {
                Toast.makeText(requireContext(), "저장되었습니다.", Toast.LENGTH_SHORT).show()
                try {
                    findNavController().navigateUp() // Settings로 복귀
                } catch (e: Exception) {
                    android.util.Log.e("ProfileEditFragment", "네비게이션 오류", e)
                    // 네비게이션 실패 시 액티비티 종료로 대체
                    activity?.finish()
                }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("ProfileEditFragment", "프로필 저장 실패", e)
                Toast.makeText(requireContext(), "저장 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            }
            .addOnCompleteListener { progress(false) }
    }

    private fun progress(show: Boolean) {
        progress.visibility = if (show) View.VISIBLE else View.GONE
        btnSave.isEnabled = !show
    }
}

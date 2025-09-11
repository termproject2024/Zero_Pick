package com.example.project_g.payment.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.project_g.R
import com.example.project_g.common.HideBottomNav
import com.example.project_g.databinding.FragmentCardRegistrationBinding
import com.example.project_g.main.ui.MainActivity
import com.example.project_g.payment.data.CardRepository

class CardRegistrationFragment : Fragment(R.layout.fragment_card_registration), HideBottomNav {

    private var _binding: FragmentCardRegistrationBinding? = null
    private val binding get() = _binding!!

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCardRegistrationBinding.bind(view)

        binding.backButton.setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }

        // 입력 포맷 간단 처리
        binding.cardNumberEditText.addTextChangedListener(spacingFormatter(group = 4, maxGroups = 4))
        binding.expiryDateEditText.addTextChangedListener(expiryFormatter())

        binding.registerButton.setOnClickListener { submit() }
    }

    private fun submit() {
        val numberRaw = binding.cardNumberEditText.text?.toString()?.filter { it.isDigit() }.orEmpty()
        val expiry = binding.expiryDateEditText.text?.toString()?.trim().orEmpty()
        val cvv = binding.cvvEditText.text?.toString()?.trim().orEmpty()
        val holder = binding.cardHolderNameEditText.text?.toString()?.trim().orEmpty()

        if (numberRaw.length !in 13..19) {
            toast("카드 번호를 확인하세요.")
            return
        }
        if (!expiry.matches("""^(0[1-9]|1[0-2])/\d{2}$""".toRegex())) {
            toast("유효기간은 MM/YY 형식입니다.")
            return
        }
        if (cvv.length !in 3..4) {
            toast("CVC/CVC 3~4자리")
            return
        }
        if (holder.isEmpty()) {
            toast("소유자 이름을 입력하세요.")
            return
        }

        val brand = CardRepository.detectBrand(numberRaw)
        CardRepository.addCard(requireContext(), brand, numberRaw, holder, expiry)
        toast("카드가 등록되었습니다.")

        // 목록으로 돌아가기
        requireActivity().supportFragmentManager.popBackStack()
        (activity as? MainActivity)?.pushFragment(CardListFragment())
    }

    private fun toast(msg: String) =
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()

    private fun spacingFormatter(group: Int, maxGroups: Int) = object : TextWatcher {
        private var editing = false
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) {
            if (editing) return
            editing = true
            val digits = s.toString().filter { it.isDigit() }.take(group * maxGroups)
            val chunks = digits.chunked(group).joinToString(" ")
            s?.replace(0, s.length, chunks)
            editing = false
        }
    }

    private fun expiryFormatter() = object : TextWatcher {
        private var editing = false
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) {
            if (editing) return
            editing = true
            val digits = s.toString().filter { it.isDigit() }.take(4)
            val out = when {
                digits.length <= 2 -> digits
                else -> digits.substring(0, 2) + "/" + digits.substring(2)
            }
            s?.replace(0, s.length, out)
            editing = false
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

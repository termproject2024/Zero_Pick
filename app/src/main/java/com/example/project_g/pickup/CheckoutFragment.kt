// com.example.project_g.pickup.CheckoutFragment.kt
package com.example.project_g.pickup

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.project_g.R
import com.example.project_g.common.HideBottomNav
import com.example.project_g.data.repository.CartStore
import com.example.project_g.databinding.FragmentCheckoutBinding
import com.example.project_g.main.ui.HistoryItem
import com.example.project_g.main.ui.HistoryLine
import com.example.project_g.main.ui.LocalHistoryStore
import com.example.project_g.main.ui.MainActivity
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CheckoutFragment : Fragment(), HideBottomNav {

    private var _binding: FragmentCheckoutBinding? = null
    private val binding get() = _binding!!

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    private enum class PaymentMethod { VISA, HASKI }
    private var selectedMethod: PaymentMethod = PaymentMethod.VISA

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCheckoutBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 상단
        binding.titleText.text = "결제"
        binding.backArrow.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        // 신청자 정보 Firestore 연동
        val uid = auth.currentUser?.uid
        if (uid != null) {
            db.collection("users").document(uid).get()
                .addOnSuccessListener { doc ->
                    binding.addressText.text = doc.getString("address").orEmpty()
                    binding.phoneText.text   = doc.getString("phone").orEmpty()
                }
                .addOnFailureListener {
                    // 실패해도 화면은 유지
                }
        }

        // 금액 표시
        val subtotal = CartStore.subtotal()
        val fee = 3000L
        val total = subtotal + fee
        binding.itemCostAmount.text     = "%,d".format(subtotal)
        binding.shippingCostAmount.text = "%,d".format(fee)
        binding.totalAmount.text        = "%,d".format(total)

        // 결제수단 선택 토글
        applyPaymentSelection(selectedMethod)

        binding.visaCard.setOnClickListener {
            if (selectedMethod != PaymentMethod.VISA) {
                selectedMethod = PaymentMethod.VISA
                applyPaymentSelection(selectedMethod)
            }
        }
        binding.haskiCard.setOnClickListener {
            if (selectedMethod != PaymentMethod.HASKI) {
                selectedMethod = PaymentMethod.HASKI
                applyPaymentSelection(selectedMethod)
            }
        }

        // 결제 버튼
        binding.payButton.setOnClickListener {
            val itemsNow = CartStore.items.value ?: emptyList()
            if (itemsNow.isEmpty()) {
                Toast.makeText(requireContext(), "장바구니가 비어 있습니다.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val first = itemsNow.first()
            val qtyTotal = itemsNow.sumOf { it.quantity }
            val title = if (qtyTotal > 1) "${first.name} 외 ${qtyTotal - 1}개" else first.name
            val dateStr = SimpleDateFormat("yyyy.MM.dd", Locale.KOREA).format(Date())

            val lines = itemsNow.map {
                HistoryLine(
                    name = it.name,
                    unitPrice = it.unitPrice,
                    quantity = it.quantity,
                    photoUri = it.photoUri
                )
            }
            val thumb = first.photoUri ?: ""

            // 이용내역 저장 (사진/품목 상세 포함)
            LocalHistoryStore.add(
                HistoryItem(
                    title = title,
                    date = dateStr,
                    total = total,
                    status = "수거완료",
                    thumb = thumb,
                    items = lines
                )
            )

            // 카트 비우고 성공 화면
            CartStore.clear()
            (activity as? MainActivity)?.pushFragment(SuccessFragment())
        }
    }

    private fun applyPaymentSelection(method: PaymentMethod) {
        val green = Color.parseColor("#4CAF50")
        val grayStroke = Color.parseColor("#E0E0E0")

        fun MaterialCardView.setStroke(color: Int, widthDp: Int) {
            strokeColor = color
            strokeWidth = (widthDp * resources.displayMetrics.density).toInt()
        }

        when (method) {
            PaymentMethod.VISA -> {
                // VISA 선택
                binding.visaCard.setStroke(green, 2)
                binding.haskiCard.setStroke(grayStroke, 2)

                binding.visaSelectedIndicator.background =
                    ContextCompat.getDrawable(requireContext(), R.drawable.green_circle)
                binding.haskiUnselectedIndicator.background =
                    ContextCompat.getDrawable(requireContext(), R.drawable.gray_circle)
            }
            PaymentMethod.HASKI -> {
                // HASKI 선택
                binding.visaCard.setStroke(grayStroke, 2)
                binding.haskiCard.setStroke(green, 2)

                binding.visaSelectedIndicator.background =
                    ContextCompat.getDrawable(requireContext(), R.drawable.gray_circle)
                binding.haskiUnselectedIndicator.background =
                    ContextCompat.getDrawable(requireContext(), R.drawable.green_circle)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

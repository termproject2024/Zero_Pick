// com.example.project_g.history.ui.PaymentDetailBottomSheet.kt
package com.example.project_g.history.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.example.project_g.databinding.FragmentPaymentDetailBottomSheetBinding
import com.example.project_g.payment.data.PaymentStore
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class PaymentDetailBottomSheet : BottomSheetDialogFragment() {

    private var _binding: FragmentPaymentDetailBottomSheetBinding? = null
    private val binding get() = _binding!!

    private val moneyFmt = NumberFormat.getNumberInstance(Locale.KOREA)
    private val dateTimeFmt = SimpleDateFormat("yyyy년 M월 d일 HH:mm", Locale.KOREA)
    private val dayMonthFmt = SimpleDateFormat("M/d", Locale.KOREA)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Material3 BottomSheet
        setStyle(
            STYLE_NORMAL,
            com.google.android.material.R.style.ThemeOverlay_Material3_BottomSheetDialog
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPaymentDetailBottomSheetBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onStart() {
        super.onStart()
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            // 인스타 댓글창 느낌: 반쯤에서 시작 → 위로 드래그 시 확장
            isFitToContents = true
            state = BottomSheetBehavior.STATE_HALF_EXPANDED
            halfExpandedRatio = 0.6f
            skipCollapsed = false
            isDraggable = true
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        try {
            android.util.Log.d("PaymentDetailBottomSheet", "onViewCreated 시작")
            val args = requireArguments()

            val amount           = args.getLong(KEY_AMOUNT)
            val paidAtMillis     = args.getLong(KEY_PAID_AT)
            val pickupSchedule   = args.getLong(KEY_PICKUP_SCHEDULE, -1L).takeIf { it > 0L }

            val productName      = args.getString(KEY_PRODUCT_NAME).orEmpty()
            val quantity         = args.getInt(KEY_QUANTITY)
            val productAmount    = args.getLong(KEY_PRODUCT_AMOUNT)

            val orderId          = args.getString(KEY_ORDER_ID).orEmpty()
            val pickupId         = args.getString(KEY_PICKUP_ID).orEmpty()
            val pickupPlace      = args.getString(KEY_PICKUP_PLACE).orEmpty()

            val applicantName    = args.getString(KEY_APPLICANT).orEmpty()
            val address          = args.getString(KEY_ADDRESS).orEmpty()
            val phone            = args.getString(KEY_PHONE).orEmpty()

            val fallbackMethod   = args.getString(KEY_METHOD_FALLBACK)

            // 상단 상태
            binding.tvStatus.text = "결제가 완료되었어요!"
            binding.tvPickupSchedule.text = pickupSchedule?.let {
                "수거 예정: ${dayMonthFmt.format(Date(it))}"
            } ?: "수거 예정: -"

            // 결제 정보
            binding.tvAmount.text = "${moneyFmt.format(amount)}원"
            
            // 안전한 Context 사용
            val context = context
            val selected = if (context != null) {
                runCatching { PaymentStore.getSelectedCard(context) }.getOrNull()
            } else {
                null
            }
            
            binding.tvMethod.text = when {
                selected != null -> {
                    val label = selected.label?.takeIf { it.isNotBlank() }
                    val brand = selected.brand.ifBlank { "카드" }
                    val last4 = selected.last4.ifBlank { "****" }
                    if (label != null) "$label (${brand} •••• $last4)" else "${brand} •••• $last4"
                }
                !fallbackMethod.isNullOrBlank() -> fallbackMethod
                else -> "결제수단 없음"
            }
            binding.tvPaidAt.text = dateTimeFmt.format(Date(paidAtMillis))

            // 주문 상품
            binding.tvProductName.text = productName
            binding.tvQuantity.text = "${quantity}개"
            binding.tvProductAmount.text = "${moneyFmt.format(productAmount)}원"

            // 수거 정보
            binding.tvOrderId.text = orderId
            binding.tvPickupId.text = pickupId
            binding.tvPickupPlace.text = pickupPlace

            // 신청자
            binding.tvApplicant.text = applicantName
            binding.tvAddress.text = address
            binding.tvPhone.text = phone
            
            android.util.Log.d("PaymentDetailBottomSheet", "onViewCreated 완료")
        } catch (e: Exception) {
            android.util.Log.e("PaymentDetailBottomSheet", "onViewCreated 오류", e)
            e.printStackTrace()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_AMOUNT = "amount"
        private const val KEY_PAID_AT = "paidAtMillis"
        private const val KEY_PICKUP_SCHEDULE = "pickupScheduleMillis"

        private const val KEY_PRODUCT_NAME = "productName"
        private const val KEY_QUANTITY = "quantity"
        private const val KEY_PRODUCT_AMOUNT = "productAmount"

        private const val KEY_ORDER_ID = "orderId"
        private const val KEY_PICKUP_ID = "pickupId"
        private const val KEY_PICKUP_PLACE = "pickupPlace"

        private const val KEY_APPLICANT = "applicantName"
        private const val KEY_ADDRESS = "address"
        private const val KEY_PHONE = "phone"

        private const val KEY_METHOD_FALLBACK = "paymentMethodFallback"

        // ✅ Bundle만 사용하는 newInstance
        fun newInstance(
            amount: Long,
            paidAtMillis: Long,
            pickupScheduleMillis: Long? = null,
            productName: String,
            quantity: Int,
            productAmount: Long,
            orderId: String,
            pickupId: String,
            pickupPlace: String,
            applicantName: String,
            address: String,
            phone: String,
            paymentMethodFallback: String? = null
        ): PaymentDetailBottomSheet {
            return PaymentDetailBottomSheet().apply {
                arguments = Bundle().apply {
                    putLong(KEY_AMOUNT, amount)
                    putLong(KEY_PAID_AT, paidAtMillis)
                    if (pickupScheduleMillis != null) putLong(KEY_PICKUP_SCHEDULE, pickupScheduleMillis)

                    putString(KEY_PRODUCT_NAME, productName)
                    putInt(KEY_QUANTITY, quantity)
                    putLong(KEY_PRODUCT_AMOUNT, productAmount)

                    putString(KEY_ORDER_ID, orderId)
                    putString(KEY_PICKUP_ID, pickupId)
                    putString(KEY_PICKUP_PLACE, pickupPlace)

                    putString(KEY_APPLICANT, applicantName)
                    putString(KEY_ADDRESS, address)
                    putString(KEY_PHONE, phone)

                    putString(KEY_METHOD_FALLBACK, paymentMethodFallback)
                }
            }
        }
    }
}

// com.example.project_g.main.ui/HistoryFragment.kt
package com.example.project_g.main.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project_g.databinding.FragmentHistoryBinding
import com.example.project_g.history.ui.PaymentDetailBottomSheet
import com.example.project_g.pickup.HistoryAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: HistoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        try {
            binding.txtTitle.text = "이용내역"

            adapter = HistoryAdapter { item ->
                openBottomSheet(item)
            }

            binding.rvHistory.apply {
                layoutManager = LinearLayoutManager(context)
                adapter = this@HistoryFragment.adapter
                setHasFixedSize(true)
                itemAnimator = null
            }
        } catch (e: Exception) {
            android.util.Log.e("HistoryFragment", "onViewCreated 오류", e)
            e.printStackTrace()
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            android.util.Log.d("HistoryFragment", "onResume 시작")
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val list = withContext(Dispatchers.IO) { 
                        try {
                            LocalHistoryStore.getAll()
                        } catch (e: Exception) {
                            android.util.Log.e("HistoryFragment", "LocalHistoryStore.getAll() 오류", e)
                            emptyList<HistoryItem>()
                        }
                    }
                    android.util.Log.d("HistoryFragment", "히스토리 아이템 개수: ${list.size}")
                    
                    binding.emptyView.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                    adapter.submit(list)
                    android.util.Log.d("HistoryFragment", "adapter.submit 완료")
                } catch (e: Exception) {
                    android.util.Log.e("HistoryFragment", "onResume 처리 오류", e)
                    e.printStackTrace()
                    // 오류 시 빈 리스트로 설정
                    binding.emptyView.visibility = View.VISIBLE
                    adapter.submit(emptyList())
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("HistoryFragment", "onResume 초기화 오류", e)
            e.printStackTrace()
        }
    }

    private fun openBottomSheet(item: HistoryItem) {
        try {
            android.util.Log.d("HistoryFragment", "openBottomSheet 호출 - 아이템: ${item.title}")
            
            // Fragment가 아직 attached되지 않은 경우 처리
            if (!isAdded || activity == null) {
                android.util.Log.w("HistoryFragment", "Fragment가 attached되지 않음 - BottomSheet 열기 건너뜀")
                return
            }
            
            val paidAtMillis = parseDateOrNow(item.date)
            val orderId = genStableId("ORD", item.title, item.date)
            val pickupId = genStableId("TXN", item.title, item.date)

            PaymentDetailBottomSheet.newInstance(
                amount = item.total,
                paidAtMillis = paidAtMillis,
                pickupScheduleMillis = null,
                productName = item.title,
                quantity = 1,
                productAmount = item.total,
                orderId = orderId,
                pickupId = pickupId,
                pickupPlace = "-",
                applicantName = "-",
                address = "-",
                phone = "-",
                paymentMethodFallback = null
            ).show(childFragmentManager, "payment_detail")
            
            android.util.Log.d("HistoryFragment", "BottomSheet 표시 완료")
        } catch (e: Exception) {
            android.util.Log.e("HistoryFragment", "openBottomSheet 오류", e)
            e.printStackTrace()
        }
    }

    private fun parseDateOrNow(s: String): Long {
        val fmt = SimpleDateFormat("yyyy.MM.dd", Locale.KOREA)
        return runCatching { fmt.parse(s)?.time ?: System.currentTimeMillis() }
            .getOrDefault(System.currentTimeMillis())
    }

    private fun genStableId(prefix: String, title: String, date: String): String {
        val base = "$title|$date"
        val hash = base.hashCode().toUInt().toString(16)
        return "$prefix-$hash".uppercase()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}

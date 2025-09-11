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

        binding.txtTitle.text = "이용내역"

        adapter = HistoryAdapter { item ->
            openBottomSheet(item)
        }

        binding.rvHistory.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@HistoryFragment.adapter
            setHasFixedSize(true)
            itemAnimator = null
        }
    }

    override fun onResume() {
        super.onResume()
        viewLifecycleOwner.lifecycleScope.launch {
            val list = withContext(Dispatchers.IO) { LocalHistoryStore.getAll() }
            binding.emptyView.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            adapter.submit(list)
        }
    }

    private fun openBottomSheet(item: HistoryItem) {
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

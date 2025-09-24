package com.example.project_g.pickup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project_g.common.HideBottomNav
import com.example.project_g.data.repository.CartStore
import com.example.project_g.databinding.FragmentCartBinding
import com.example.project_g.main.ui.MainActivity
import com.example.project_g.pickup.ScanFragment

class CartFragment : Fragment(), HideBottomNav {

    private var _binding: FragmentCartBinding? = null
    private val binding get() = _binding!!
    private val adapter = CartAdapter()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCartBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.txtTitle.text = "장바구니"

        binding.rvCart.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCart.adapter = adapter

        CartStore.items.observe(viewLifecycleOwner) { list ->
            adapter.submit(list)
            binding.txtSubtotal.text = "합계: ₩%,d".format(CartStore.subtotal())
        }

        // 뒤로가기
        binding.btnBack.setOnClickListener {
            try {
                if (isAdded && activity != null) {
                    parentFragmentManager.popBackStack()
                }
            } catch (e: Exception) {
                android.util.Log.e("CartFragment", "뒤로가기 실패", e)
                requireActivity().onBackPressedDispatcher.onBackPressed()
            }
        }

        // 스캔 추가 → 스캔 화면으로 이동 (NavController X)
        binding.btnScanMore.setOnClickListener {
            (activity as? MainActivity)?.pushFragment(ScanFragment())
        }

        // 다음 → 결제 화면(프로젝트 프래그먼트 이름으로 교체)
        binding.btnNext.setOnClickListener {
            try {
                val checkoutClass = Class.forName("com.example.project_g.pickup.CheckoutFragment")
                val checkoutFragment = checkoutClass.newInstance() as Fragment
                (activity as? MainActivity)?.pushFragment(checkoutFragment)
            } catch (e: Throwable) {
                // TODO: 결제 화면 준비되면 클래스 직접 import해서 push로 변경
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

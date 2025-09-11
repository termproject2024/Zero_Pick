package com.example.project_g.pickup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.project_g.R
import com.example.project_g.common.HideBottomNav
import com.example.project_g.databinding.FragmentSuccessBinding
import com.example.project_g.main.ui.MainActivity

class SuccessFragment : Fragment(), HideBottomNav {

    private var _binding: FragmentSuccessBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSuccessBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.txtMsg.text = "결제가 완료되었습니다."

        binding.btnGoHistory.setOnClickListener {
            // (선택) 백스택 비우고
            requireActivity().supportFragmentManager.popBackStack(null, 1)

            // ✅ 하단 탭을 '이용내역'으로 선택 → MainActivity가 HistoryFragment로 교체
            (activity as? MainActivity)?.selectTab(R.id.navigation_history)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

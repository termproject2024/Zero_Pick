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

        binding.txtMsg.text = "수거신청이 완료되었습니다."

        binding.btnGoHistory.setOnClickListener {
            android.util.Log.d("SuccessFragment", "이용내역 버튼 클릭")
            
            // 가장 간단한 방법: 뒤로가기로 이전 화면으로 돌아가기
            try {
                if (isAdded && activity != null) {
                    android.util.Log.d("SuccessFragment", "뒤로가기 실행")
                    parentFragmentManager.popBackStack()
                } else {
                    android.util.Log.e("SuccessFragment", "Fragment가 추가되지 않음")
                }
            } catch (e: Exception) {
                android.util.Log.e("SuccessFragment", "뒤로가기 실패", e)
                e.printStackTrace()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

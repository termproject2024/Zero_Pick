// com/example/project_g/main/ui/HomeFragment.kt
package com.example.project_g.main.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.project_g.databinding.FragmentHomeBinding
import com.example.project_g.pickup.ScanFragment

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(v: View, savedInstanceState: Bundle?) {
        super.onViewCreated(v, savedInstanceState)

        // ✅ 수거신청 카드 클릭 → 스캔 화면으로 push (이제 AI 분석 포함)
        binding.requestCard.setOnClickListener {
            (activity as? MainActivity)?.pushFragment(ScanFragment())
        }

        binding.noticesMore.setOnClickListener {
            // TODO: 공지 목록으로 이동
        }

        binding.postItem.setOnClickListener {
            // TODO: 인기글 상세로 이동
        }

        // rvHomePopular 관련 코드는 제거 (레이아웃에 해당 id가 없음)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

package com.example.project_g.community_features.ui

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.project_g.R
import com.example.project_g.common.HideBottomNav
import com.example.project_g.community_features.data.ServiceLocator
import com.example.project_g.databinding.FragmentWritePostBinding
import com.example.project_g.main.ui.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WritePostFragment : Fragment(R.layout.fragment_write_post), HideBottomNav {

    private var _binding: FragmentWritePostBinding? = null
    private val binding get() = _binding!!

    private val repo by lazy { ServiceLocator.communityRepository }

    // 데모용 현재 사용자
    private val meUid = "me-uid"
    private val meName = "나"

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentWritePostBinding.bind(view)

        // ✅ 카테고리 드롭다운 세팅
        val items = resources.getStringArray(R.array.community_categories).toList()
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, items)
        binding.spCategory.setAdapter(adapter)
        binding.spCategory.setText(items.first(), false) // 기본 "자유"

        // 게시 버튼
        binding.postButton.setOnClickListener {
            submitPost()
        }
    }

    private fun submitPost() {
        val title = binding.titleEdittext.text?.toString()?.trim().orEmpty()
        val content = binding.contentEdittext.text?.toString()?.trim().orEmpty()
        val category = (binding.spCategory.text?.toString()?.trim() ?: "").ifEmpty { "자유" }

        if (title.isEmpty() || content.isEmpty()) {
            Toast.makeText(requireContext(), "제목과 내용을 입력하세요.", Toast.LENGTH_SHORT).show()
            return
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // 등록
                val postId = withContext(Dispatchers.IO) {
                    repo.addPost(meUid, meName, category, title, content)
                }
                Toast.makeText(requireContext(), "등록 완료", Toast.LENGTH_SHORT).show()

                // ✅ 쓰기 화면을 백스택에서 제거하고 커뮤니티 탭으로 복귀
                requireActivity().supportFragmentManager.popBackStack()
                (activity as? MainActivity)?.selectTab(R.id.navigation_community)

                // 만약 등록 직후 상세로 가고 싶으면 아래 두 줄로 교체:
                // requireActivity().supportFragmentManager.popBackStack()
                // (activity as? MainActivity)?.pushFragment(NewsPostFragment.newInstance(postId))

            } catch (e: Exception) {
                Toast.makeText(requireContext(), "등록 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

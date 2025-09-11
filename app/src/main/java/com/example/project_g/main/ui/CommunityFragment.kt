package com.example.project_g.main.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project_g.R
import com.example.project_g.community_features.data.CommunityListAdapter
import com.example.project_g.community_features.data.PopularPostAdapter
import com.example.project_g.community_features.data.ServiceLocator
import com.example.project_g.community_features.ui.NewsPostFragment
import com.example.project_g.community_features.ui.WritePostFragment
import com.example.project_g.community_features.viewmodel.CommunityViewModel
import com.example.project_g.databinding.FragmentCommunityBinding
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class CommunityFragment : Fragment(R.layout.fragment_community) {

    private var _binding: FragmentCommunityBinding? = null
    private val binding get() = _binding!!

    private val viewModel: CommunityViewModel by viewModels {
        object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return CommunityViewModel(ServiceLocator.communityRepository) as T
            }
        }
    }

    private lateinit var listAdapter: CommunityListAdapter
    private lateinit var popularAdapter: PopularPostAdapter

    // ✅ 프래그먼트 내부에서만 쓰는 카테고리 필터(전체=null)
    private var selectedCategory: String? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCommunityBinding.bind(view)

        // 리스트 어댑터
        listAdapter = CommunityListAdapter(
            onItemClick = { post ->
                (activity as? MainActivity)?.pushFragment(NewsPostFragment.newInstance(post.id))
            },
            onLikeClick = { post ->
                viewModel.like(post.id, uid = "me-uid", like = !post.isLikedByMe)
            }
        )
        popularAdapter = PopularPostAdapter(
            onItemClick = { post ->
                (activity as? MainActivity)?.pushFragment(NewsPostFragment.newInstance(post.id))
            }
        )

        // 리사이클러 설정
        binding.rvCommunityList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = listAdapter
        }
        binding.rvPopularPosts.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = popularAdapter
        }

        // 검색
        binding.searchBar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setQuery(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // ✅ 카테고리 ChipGroup (fragment_community.xml에 추가된 바)
        binding.chipGroupCategory.setOnCheckedStateChangeListener(chipListener)

        // 글쓰기
        binding.btnPost.setOnClickListener {
            (activity as? MainActivity)?.pushFragment(WritePostFragment())
        }

        // 데이터 수집
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.posts.collectLatest { list ->
                // ✅ 프래그먼트에서 로컬 필터 적용 (ViewModel 수정 불필요)
                val filtered = selectedCategory?.let { cat ->
                    list.filter { it.category == cat }
                } ?: list
                listAdapter.submitList(filtered)

                // 인기글(필터 반영)
                val top = filtered.maxByOrNull { it.likeCount }
                popularAdapter.submit(top)
            }
        }
    }

    // 카테고리 칩 리스너
    private val chipListener = ChipGroup.OnCheckedStateChangeListener { group, _ ->
        selectedCategory = when (group.checkedChipId) {
            R.id.chipFree     -> "자유"
            R.id.chipQuestion -> "질문"
            R.id.chipInfo     -> "정보"
            R.id.chipTrade    -> "거래"
            else              -> null // 전체
        }
        // posts Flow collect에서 자동 반영되므로 여기선 별도 호출 불필요
        // 필요시 강제 갱신을 원하면: viewModel.setQuery(binding.searchBar.text?.toString().orEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

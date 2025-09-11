package com.example.project_g.payment.ui

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.project_g.R
import com.example.project_g.common.HideBottomNav
import com.example.project_g.databinding.FragmentCardListBinding
import com.example.project_g.main.ui.MainActivity
import com.example.project_g.payment.data.CardRepository

class CardListFragment : Fragment(R.layout.fragment_card_list), HideBottomNav {

    private var _binding: FragmentCardListBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: CardAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCardListBinding.bind(view)

        adapter = CardAdapter(onSelect = { c ->
            CardRepository.select(requireContext(), c.id)
            load()
        })

        binding.cardListRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.cardListRecyclerView.adapter = adapter

        binding.backButton.setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }
        binding.addCardButton.setOnClickListener {
            (activity as? MainActivity)?.pushFragment(CardRegistrationFragment())
        }

        load()
    }

    override fun onResume() {
        super.onResume()
        load() // 등록 후 복귀 시 갱신
    }

    private fun load() {
        val list = CardRepository.getCards(requireContext())
        adapter.submit(list)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

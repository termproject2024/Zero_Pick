package com.example.project_g.payment.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.project_g.R
import com.example.project_g.payment.data.CardInfo

class CardAdapter(
    private val onSelect: (CardInfo) -> Unit
) : RecyclerView.Adapter<CardAdapter.VH>() {

    private val items = mutableListOf<CardInfo>()

    fun submit(list: List<CardInfo>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        private val check: ImageView = v.findViewById(R.id.selectedCheckmark)
        private val tvNumber: TextView = v.findViewById(R.id.cardNumberTextView)
        private val tvName: TextView = v.findViewById(R.id.cardHolderNameTextView)
        private val tvExpiry: TextView = v.findViewById(R.id.expiryDateTextView)

        fun bind(c: CardInfo) {
            check.visibility = if (c.isSelected) View.VISIBLE else View.GONE
            tvNumber.text = "•••• •••• •••• ${c.last4}"
            tvName.text = c.holderName
            tvExpiry.text = c.expiry
            itemView.setOnClickListener { onSelect(c) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_card, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = items.size
    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
}

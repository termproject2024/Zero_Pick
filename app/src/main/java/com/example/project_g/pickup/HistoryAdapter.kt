package com.example.project_g.pickup

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.project_g.R
import com.example.project_g.databinding.ItemHistoryBinding
import com.example.project_g.main.ui.HistoryItem
import java.io.File
import java.text.NumberFormat
import java.util.Locale

class HistoryAdapter(
    private val onDetailClick: ((HistoryItem) -> Unit)? = null
) : RecyclerView.Adapter<HistoryAdapter.VH>() {

    private val data = mutableListOf<HistoryItem>()
    private val moneyFmt = NumberFormat.getNumberInstance(Locale.KOREA)

    fun submit(list: List<HistoryItem>) {
        data.clear()
        data.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(data[position])
    override fun getItemCount(): Int = data.size

    inner class VH(private val b: ItemHistoryBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: HistoryItem) {
            // 텍스트
            b.txtTitle.text = item.title
            b.txtDate.text  = item.date
            b.txtTotal.text = "₩${moneyFmt.format(item.total)}"
            b.txtBadge.text = item.status

            // 썸네일: content://, file://, 또는 로컬 경로 모두 처리
            if (item.thumb.isNotBlank()) {
                val uri = when {
                    item.thumb.startsWith("content://") || item.thumb.startsWith("file://") ->
                        Uri.parse(item.thumb)
                    else -> Uri.fromFile(File(item.thumb))
                }
                runCatching { b.imgThumb.setImageURI(uri) }
            } else {
                // 필요 시 플레이스홀더
                // b.imgThumb.setImageResource(R.drawable.ic_placeholder)
            }

            // (선택) 상태 배지 스타일링 예시
            // 레이아웃에 badgeContainer가 있을 때만 동작
            runCatching {
                when (item.status) {
                    "수거완료" -> {
                        // 예: 초록 느낌
                        b.badgeContainer.setBackgroundResource(R.drawable.bg_badge_success)
                        // b.txtBadge.setTextColor(Color.parseColor("#1EAD5B"))
                    }
                    "수거예정" -> {
                        // 필요하면 다른 배경/색 지정
                        // b.badgeContainer.setBackgroundResource(R.drawable.bg_badge_pending)
                    }
                    else -> {
                        // 기본값
                        // b.badgeContainer.setBackgroundResource(R.drawable.bg_badge_default)
                    }
                }
            }

            // 상세 버튼
            b.btnDetail.setOnClickListener {
                onDetailClick?.invoke(item)
            }
        }
    }
}

package com.example.project_g.pickup

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.project_g.R
import com.example.project_g.databinding.ItemHistoryBinding
import com.example.project_g.main.ui.HistoryItem
import com.example.project_g.utils.SafeImageLoader
import java.io.File
import java.text.NumberFormat
import java.util.Locale

class HistoryAdapter(
    private val onDetailClick: ((HistoryItem) -> Unit)? = null
) : RecyclerView.Adapter<HistoryAdapter.VH>() {

    private val data = mutableListOf<HistoryItem>()
    private val moneyFmt = NumberFormat.getNumberInstance(Locale.KOREA)

    fun submit(list: List<HistoryItem>) {
        try {
            android.util.Log.d("HistoryAdapter", "submit 호출 - 아이템 개수: ${list.size}")
            data.clear()
            data.addAll(list)
            notifyDataSetChanged()
            android.util.Log.d("HistoryAdapter", "submit 완료")
        } catch (e: Exception) {
            android.util.Log.e("HistoryAdapter", "submit 오류", e)
            e.printStackTrace()
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        try {
            val b = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        } catch (e: Exception) {
            android.util.Log.e("HistoryAdapter", "onCreateViewHolder 오류", e)
            e.printStackTrace()
            // 기본 레이아웃으로 fallback
            val b = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        try {
            if (position >= 0 && position < data.size) {
                holder.bind(data[position])
            } else {
                android.util.Log.w("HistoryAdapter", "잘못된 position: $position, 데이터 크기: ${data.size}")
            }
        } catch (e: Exception) {
            android.util.Log.e("HistoryAdapter", "onBindViewHolder 오류", e)
            e.printStackTrace()
        }
    }
    override fun getItemCount(): Int = data.size

    inner class VH(private val b: ItemHistoryBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: HistoryItem) {
            try {
                android.util.Log.d("HistoryAdapter", "bind 호출 - 아이템: ${item.title}")
                
                // 텍스트
                b.txtTitle.text = item.title
                b.txtDate.text  = item.date
                b.txtTotal.text = "₩${moneyFmt.format(item.total)}"
                b.txtBadge.text = item.status

                // 썸네일: SafeImageLoader를 사용하여 안전하게 로드
                android.util.Log.d("HistoryAdapter", "=== 썸네일 로드 디버깅 ===")
                android.util.Log.d("HistoryAdapter", "아이템 제목: ${item.title}")
                android.util.Log.d("HistoryAdapter", "thumb URI: '${item.thumb}'")
                android.util.Log.d("HistoryAdapter", "thumb 길이: ${item.thumb.length}")
                android.util.Log.d("HistoryAdapter", "thumb isNullOrBlank: ${item.thumb.isNullOrBlank()}")
                android.util.Log.d("HistoryAdapter", "items 개수: ${item.items.size}")
                item.items.forEachIndexed { index, line ->
                    android.util.Log.d("HistoryAdapter", "  - items[$index]: ${line.name} -> photoUri: '${line.photoUri}'")
                }
                
                SafeImageLoader.loadImageSafely(
                    imageView = b.imgThumb,
                    imageUri = item.thumb,
                    defaultImageRes = R.drawable.sample
                )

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
                
                android.util.Log.d("HistoryAdapter", "bind 완료")
            } catch (e: Exception) {
                android.util.Log.e("HistoryAdapter", "bind 오류", e)
                e.printStackTrace()
            }
        }
    }
}

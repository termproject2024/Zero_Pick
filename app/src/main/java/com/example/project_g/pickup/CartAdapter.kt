package com.example.project_g.pickup

import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.project_g.R
import com.example.project_g.data.repository.CartItem
import com.example.project_g.data.repository.CartStore
import com.example.project_g.databinding.ItemCartBinding
// Glide/Coil 사용하려면 주석 해제 + 의존성 추가
// import com.bumptech.glide.Glide
// import coil.load

class CartAdapter : RecyclerView.Adapter<CartAdapter.VH>() {

    private val data = mutableListOf<CartItem>()

    fun submit(list: List<CartItem>) {
        data.clear()
        data.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemCartBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        if (position in 0 until data.size) {
            holder.bind(data[position])
        }
    }

    override fun getItemCount(): Int = data.size

    inner class VH(private val b: ItemCartBinding) : RecyclerView.ViewHolder(b.root) {

        fun bind(item: CartItem) {
            // 이름/가격/수량
            b.name.text = item.name
            b.price.text = "₩%,d".format(item.unitPrice)
            b.qty.text = item.quantity.toString()

            // ✅ 사진 바인딩 (photoUri가 있으면 표시, 없으면 플레이스홀더)
            val placeholder = R.drawable.ic_launcher_background // 또는 android.R.drawable.ic_menu_gallery
            if (!item.photoUri.isNullOrBlank()) {
                val uri = runCatching { Uri.parse(item.photoUri) }.getOrNull()
                if (uri != null) {
                    // (1) 표준 Android API로 표시
                    b.img.setImageURI(uri)

                    // (2) Glide/Coil을 쓰고 싶다면 아래 중 하나 택1
                    // Glide.with(b.img).load(uri).placeholder(placeholder).into(b.img)
                    // b.img.load(uri) { placeholder(placeholder) }
                } else {
                    b.img.setImageResource(placeholder)
                }
            } else {
                b.img.setImageResource(placeholder)
            }

            // 수량 +
            b.btnPlus.setOnClickListener {
                // bindingAdapterPosition 체크로 안전 보호
                if (bindingAdapterPosition != RecyclerView.NO_POSITION) {
                    CartStore.setQuantity(item.itemId, item.quantity + 1)
                }
            }

            // 수량 -
            b.btnMinus.setOnClickListener {
                if (bindingAdapterPosition != RecyclerView.NO_POSITION) {
                    val newQty = item.quantity - 1
                    if (newQty <= 0) {
                        CartStore.remove(item.itemId)
                    } else {
                        CartStore.setQuantity(item.itemId, newQty)
                    }
                }
            }

            // 삭제
            b.btnRemove.setOnClickListener {
                if (bindingAdapterPosition != RecyclerView.NO_POSITION) {
                    CartStore.remove(item.itemId)
                }
            }
        }
    }
}

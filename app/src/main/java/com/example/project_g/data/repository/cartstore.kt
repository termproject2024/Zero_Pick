package com.example.project_g.data.repository

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData

object CartStore {

    private val _items = MutableLiveData<List<CartItem>>(emptyList())
    val items: LiveData<List<CartItem>> = _items

    fun addOrInc(item: CartItem) {
        val list = _items.value?.toMutableList() ?: mutableListOf()
        val idx = list.indexOfFirst { it.itemId == item.itemId }
        if (idx >= 0) {
            val existing = list[idx]
            val mergedPhoto = item.photoUri ?: existing.photoUri   // ✅ 새로 온 사진이 있으면 반영
            list[idx] = existing.copy(
                quantity = existing.quantity + item.quantity,
                photoUri = mergedPhoto
            )
        } else {
            list.add(item)
        }
        _items.value = list
    }

    fun setQuantity(itemId: String, qty: Int) {
        val list = _items.value?.toMutableList() ?: return
        val i = list.indexOfFirst { it.itemId == itemId }
        if (i >= 0) {
            if (qty <= 0) list.removeAt(i)
            else list[i] = list[i].copy(quantity = qty)
            _items.value = list
        }
    }

    fun updatePhoto(itemId: String, photoUri: String?) { // ✅ 필요시 별도 갱신용
        val list = _items.value?.toMutableList() ?: return
        val i = list.indexOfFirst { it.itemId == itemId }
        if (i >= 0) {
            list[i] = list[i].copy(photoUri = photoUri)
            _items.value = list
        }
    }

    fun remove(itemId: String) {
        val list = _items.value?.toMutableList() ?: return
        _items.value = list.filterNot { it.itemId == itemId }
    }

    fun clear() {
        _items.value = emptyList()
    }

    fun subtotal(): Long =
        _items.value?.sumOf { it.unitPrice * it.quantity } ?: 0
}

package com.tqascend.lionandfriends.maker.ui.language

import android.content.Context
import com.tqascend.lionandfriends.maker.R
import com.tqascend.lionandfriends.maker.core.base.BaseAdapter
import com.tqascend.lionandfriends.maker.data.model.language.LanguageModel
import com.tqascend.lionandfriends.maker.databinding.ItemLanguageBinding

class LanguageAdapter (val context: Context) : BaseAdapter<LanguageModel, ItemLanguageBinding>(
    ItemLanguageBinding::inflate
) {
    var onItemClick: ((String) -> Unit) = {}
    override fun onBind(
        binding: ItemLanguageBinding, item: LanguageModel, position: Int
    ) {
        binding.apply {
            imvFlag.setImageResource(item.flag)
            tvLang.text = item.name

            val ratio = if (item.activate) {
                R.drawable.ic_select_lang
            } else {
                R.drawable.ic_un_select_lang
            }
            btnRadio.setImageResource(ratio)

            root.setOnClickListener {
                // Do not use the app-wide debounced click listener here: users can
                // intentionally switch between languages in quick succession.
                if (selectItem(position)) {
                    onItemClick.invoke(item.code)
                }
            }
        }
    }

    /** Updates only the previously selected row and the newly selected row. */
    fun selectItem(position: Int): Boolean {
        if (position !in items.indices || items[position].activate) return false

        val oldSelected = items.indexOfFirst { it.activate }
        items.forEach { it.activate = false }
        items[position].activate = true

        if (oldSelected >= 0) notifyItemChanged(oldSelected)
        notifyItemChanged(position)
        return true
    }

    /**
     * Keeps an already rendered list intact when only its selected item changes.
     * This avoids a full RecyclerView refresh after each tap.
     */
    fun submitLanguages(list: List<LanguageModel>) {
        val hasSameItems = items.size == list.size &&
            items.indices.all { index -> items[index].code == list[index].code }

        if (!hasSameItems) {
            submitList(list)
            return
        }

        val selectedPosition = list.indexOfFirst { it.activate }
        if (selectedPosition >= 0) {
            selectItem(selectedPosition)
        }
    }
}

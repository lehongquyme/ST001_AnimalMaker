package com.tqascend.lionandfriends.maker.ui.main.add_character.adapter

import android.annotation.SuppressLint
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.tqascend.lionandfriends.maker.R
import com.tqascend.lionandfriends.maker.core.base.BaseAdapter
import com.tqascend.lionandfriends.maker.core.extention.gone
import com.tqascend.lionandfriends.maker.core.extention.onClick
import com.tqascend.lionandfriends.maker.core.extention.visible
import com.tqascend.lionandfriends.maker.data.model.addcharacter.SelectedAddModel
import com.tqascend.lionandfriends.maker.databinding.ItemTextColorBinding
import kotlin.collections.addAll
import kotlin.text.clear

class TextColorAdapter :
    BaseAdapter<SelectedAddModel, ItemTextColorBinding>(ItemTextColorBinding::inflate) {
    var onChooseColorClick: (() -> Unit) = {}
    var onTextColorClick: ((Int, Int) -> Unit) = { _, _ -> }

    private var currentSelected = 1


    override fun onBind(binding: ItemTextColorBinding, item: SelectedAddModel, position: Int) {
        val context = binding.root.context
        binding.apply {
            // ── Luôn setup đúng content trước ──────────────────
            if (position == 0) {
                imvColor.gone()
                btnAddColor.visible()
                root.onClick { onChooseColorClick.invoke() }
            } else {
                imvColor.visible()
                btnAddColor.gone()
                imvColor.setBackgroundColor(item.color)
                root.onClick { onTextColorClick.invoke(item.color, position) }
            }

            // ── Sau đó mới apply selected state ────────────────
            if (item.isSelected) {
                frameShadown.visible()
                frame.strokeColor = ContextCompat.getColor(context, R.color.app_color12)
            } else {
                frameShadown.gone()
                frame.strokeColor = ContextCompat.getColor(context, R.color.transparent)
            }
        }
    }

    fun submitItem(position: Int, list: ArrayList<SelectedAddModel>) {
        if (position != currentSelected) {
            items.clear()
            items.addAll(list)

            notifyItemChanged(currentSelected)
            notifyItemChanged(position)

            currentSelected = position
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    fun submitListReset(list: ArrayList<SelectedAddModel>) {
        items.clear()
        items.addAll(list)
        currentSelected = 1
        notifyDataSetChanged()
    }
}
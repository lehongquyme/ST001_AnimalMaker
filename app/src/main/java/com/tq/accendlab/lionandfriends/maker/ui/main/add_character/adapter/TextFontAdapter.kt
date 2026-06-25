package com.tq.accendlab.lionandfriends.maker.ui.main.add_character.adapter

import android.annotation.SuppressLint
import android.content.Context
import com.tq.accendlab.lionandfriends.maker.R
import com.tq.accendlab.lionandfriends.maker.core.base.BaseAdapter
import com.tq.accendlab.lionandfriends.maker.core.extention.onClick
import com.tq.accendlab.lionandfriends.maker.core.extention.setFont
import com.tq.accendlab.lionandfriends.maker.data.model.addcharacter.SelectedAddModel
import com.tq.accendlab.lionandfriends.maker.databinding.ItemFontBinding
import kotlin.collections.addAll
import kotlin.text.clear


class TextFontAdapter(val context: Context) : BaseAdapter<SelectedAddModel, ItemFontBinding>(ItemFontBinding::inflate) {
    var onTextFontClick: ((Int, Int) -> Unit) = { _, _ -> }
    private var currentSelected = 0

    override fun onBind(binding: ItemFontBinding, item: SelectedAddModel, position: Int) {
        binding.apply {
            val res = if (item.isSelected) R.drawable.bg_100linear_stroker_white else R.drawable.bg_100_stroker_appcolor
            vFocus.setBackgroundResource(res)

            tvFont.setFont(item.color)
            val (color, elevation) = if (item.isSelected) R.color.app_color to 6f else R.color.app_color9 to 0f
            tvFont.setTextColor(context.getColor(color))
            cvMain.cardElevation = elevation
            root.onClick { onTextFontClick.invoke(item.color, position) }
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
    fun submitListReset(list: ArrayList<SelectedAddModel>){
        items.clear()
        items.addAll(list)
        currentSelected = 0
        notifyDataSetChanged()
    }
}
package com.leking.lionandfriends.maker.ui.language

import android.annotation.SuppressLint
import android.content.Context
import com.leking.lionandfriends.maker.R
import com.leking.lionandfriends.maker.core.base.BaseAdapter
import com.leking.lionandfriends.maker.core.extention.gone
import com.leking.lionandfriends.maker.core.extention.invisible
import com.leking.lionandfriends.maker.core.extention.loadImage
import com.leking.lionandfriends.maker.core.extention.onClick
import com.leking.lionandfriends.maker.core.extention.visible
import com.leking.lionandfriends.maker.data.model.language.LanguageModel
import com.leking.lionandfriends.maker.databinding.ItemLanguageBinding

class LanguageAdapter (val context: Context) : BaseAdapter<LanguageModel, ItemLanguageBinding>(
    ItemLanguageBinding::inflate
) {
    var onItemClick: ((String) -> Unit) = {}
    override fun onBind(
        binding: ItemLanguageBinding, item: LanguageModel, position: Int
    ) {
        binding.apply {
            loadImage(root, item.flag, imvFlag, false)
            tvLang.text = item.name

            val ratio = if (item.activate) {
                R.drawable.ic_select_lang
            } else {
                R.drawable.ic_un_select_lang
            }
            btnRadio.setImageResource(ratio)

//           if (item.activate) flFocus.visible() else flFocus.invisible()


            root.onClick {
                onItemClick.invoke(item.code)
            }
        }
    }
    @SuppressLint("NotifyDataSetChanged")
    fun submitItem(position: Int) {
        val oldSelected = items.indexOfFirst { it.activate }
        items.forEach { it.activate = false }
        items[position].activate = true
        // Chỉ update 2 item thay đổi, không redraw toàn bộ list
        if (oldSelected >= 0) notifyItemChanged(oldSelected)
        notifyItemChanged(position)
    }
}
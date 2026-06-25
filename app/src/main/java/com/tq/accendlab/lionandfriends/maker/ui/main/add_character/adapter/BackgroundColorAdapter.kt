package com.tq.accendlab.lionandfriends.maker.ui.main.add_character.adapter

import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.tq.accendlab.lionandfriends.maker.R
import com.tq.accendlab.lionandfriends.maker.core.base.BaseAdapter
import com.tq.accendlab.lionandfriends.maker.core.extention.gone
import com.tq.accendlab.lionandfriends.maker.core.extention.loadFromAsset
import com.tq.accendlab.lionandfriends.maker.core.extention.loadImage
import com.tq.accendlab.lionandfriends.maker.core.extention.onClick
import com.tq.accendlab.lionandfriends.maker.core.extention.visible
import com.tq.accendlab.lionandfriends.maker.data.model.addcharacter.SelectedAddModel
import com.tq.accendlab.lionandfriends.maker.databinding.ItemBackgroundColorBinding


class BackgroundColorAdapter : BaseAdapter<SelectedAddModel, ItemBackgroundColorBinding>(
    ItemBackgroundColorBinding::inflate
) {
    var onChooseColorClick: (() -> Unit) = {}
    var onBackgroundColorClick: ((Int, Int) -> Unit) = { _, _ -> }
    var currentSelected = -1

    override fun onBind(binding: ItemBackgroundColorBinding, item: SelectedAddModel, position: Int) {
        val context = binding.root.context

        binding.apply {
            // ← chỉ dùng currentSelected, không dùng item.isSelected
            if (currentSelected == position) {
                materialParent.apply {strokeColor = ContextCompat.getColor(context, R.color.app_color12)
                    setCardBackgroundColor(
                        ContextCompat.getColor(context, R.color.app_color4)
                    )}
            } else {
                materialParent.apply {strokeColor = ContextCompat.getColor(context, R.color.transparent)
                    setCardBackgroundColor(
                        ContextCompat.getColor(context, R.color.app_color8)
                    )
                    // tắt elevation mặc định để dùng custom shadow
                }
            }

            if (position == 0) {
                imvAddColor.visible()
                imvColor.gone()
                root.onClick { onChooseColorClick()}
            } else {
                imvAddColor.gone()
                imvColor.visible()
                imvColor.setBackgroundColor(item.color)
                root.onClick { onBackgroundColorClick(item.color, position) }
            }

        }
    }

    fun selectItem(position: Int) {
        if (position == currentSelected) return
        val old = currentSelected
        currentSelected = position
        if (old >= 0) notifyItemChanged(old)
        if (position >= 0) notifyItemChanged(position)
    }

    fun clearSelection() {
        if (currentSelected < 0) return
        val old = currentSelected
        currentSelected = -1
        notifyItemChanged(old)
    }
}
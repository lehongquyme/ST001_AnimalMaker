package com.tqascend.lionandfriends.maker.ui.main.myPony.adapter

import com.tqascend.lionandfriends.maker.R
import com.tqascend.lionandfriends.maker.core.base.BaseAdapter
import com.tqascend.lionandfriends.maker.core.extention.gone
import com.tqascend.lionandfriends.maker.core.extention.loadImage
import com.tqascend.lionandfriends.maker.core.extention.onClick
import com.tqascend.lionandfriends.maker.core.extention.visible
import com.tqascend.lionandfriends.maker.data.model.mypony.MyAlbumModel
import com.tqascend.lionandfriends.maker.databinding.ItemMyDesignBinding

class MyDesignAdapter() : BaseAdapter<MyAlbumModel, ItemMyDesignBinding>(ItemMyDesignBinding::inflate) {
    var onItemClick: ((String) -> Unit) = {}
    var onLongClick: ((Int) -> Unit) = {}
    var onItemTick: ((Int) -> Unit) = {}

    var onDeleteClick: ((String) -> Unit) = {}

    override fun onBind(binding: ItemMyDesignBinding, item: MyAlbumModel, position: Int) {
        binding.apply {
            loadImage(root, item.path, imvImage)

            if (item.isShowSelection) {
                btnSelect.visible()
                btnDelete.gone()
            } else {
                btnSelect.gone()
                btnDelete.visible()
            }

            btnSelect.setImageResource(
                if (item.isSelected) R.drawable.ic_selected else R.drawable.ic_not_select
            )

            // Click luôn navigate
            root.onClick { onItemClick.invoke(item.path) }

            root.setOnLongClickListener {
                if (items.any { it.isShowSelection }) return@setOnLongClickListener false
                onLongClick.invoke(position)
                true
            }

            btnDelete.onClick { onDeleteClick.invoke(item.path) }
            btnSelect.onClick { onItemTick.invoke(position) }
        }
    }
}
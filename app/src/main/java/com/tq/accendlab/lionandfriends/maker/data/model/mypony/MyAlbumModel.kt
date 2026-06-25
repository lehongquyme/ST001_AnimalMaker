package com.tq.accendlab.lionandfriends.maker.data.model.mypony

data class MyAlbumModel(
    val path: String,
    var isShowSelection: Boolean = false,
    var isSelected: Boolean = false,
    var idEdit:String,
    var type:Int=2
)

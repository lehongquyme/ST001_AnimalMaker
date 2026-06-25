package com.tq.accendlab.lionandfriends.maker.data.model.custom

data class QuickMixItem(
    val templateIndex: Int,
    val template: CustomModel,
    val selections: ArrayList<SelectionIndex>,
    val resolvedPaths: List<String?>,
    val position: Int
)
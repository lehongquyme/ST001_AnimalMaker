package com.tq.accendlab.lionandfriends.maker.core.extention

import com.tq.accendlab.lionandfriends.maker.data.model.custom.BodyPartModel
import com.tq.accendlab.lionandfriends.maker.data.model.custom.ColorModel
import com.tq.accendlab.lionandfriends.maker.data.model.custom.CustomModel
import com.google.gson.Gson

private val extensionGson = Gson()

fun CustomModel.withCleanListPath(): CustomModel {
    val cleanListPath = listPath.map { bp ->
        val bpJson = extensionGson.toJson(bp)
        val bodyPart = extensionGson.fromJson(bpJson, BodyPartModel::class.java)
        val cleanColors = bodyPart.listPath.map { color ->
            val colorJson = extensionGson.toJson(color)
            extensionGson.fromJson(colorJson, ColorModel::class.java)
        }
        bodyPart.copy(listPath = ArrayList(cleanColors))
    }
    return this.copy(listPath = ArrayList(cleanListPath))
}
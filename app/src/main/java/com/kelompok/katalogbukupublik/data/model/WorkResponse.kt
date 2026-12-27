package com.kelompok.katalogbukupublik.data.model

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class WorkResponse(
    @SerializedName("key")
    val key: String? = null,

    @SerializedName("title")
    val title: String? = null,

    @SerializedName("description")
    val descriptionElement: JsonElement? = null,

    @SerializedName("covers")
    val covers: List<Int>? = null,

    @SerializedName("subjects")
    val subjects: List<String>? = null,
) {
    /**
     * Memproses deskripsi dari API yang bisa berupa String biasa
     * atau Object {"type": "/type/text", "value": "..."}
     */
    val descriptionText: String?
        get() {
            if (descriptionElement == null || descriptionElement.isJsonNull) return null
            return try {
                when {
                    descriptionElement.isJsonPrimitive -> descriptionElement.asString
                    descriptionElement.isJsonObject -> {
                        val obj = descriptionElement.asJsonObject
                        if (obj.has("value") && !obj["value"].isJsonNull) {
                            obj["value"].asString
                        } else null
                    }
                    else -> null
                }
            } catch (_: Exception) {
                null
            }
        }
}

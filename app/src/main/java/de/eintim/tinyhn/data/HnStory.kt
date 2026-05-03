package de.eintim.tinyhn.data

import kotlinx.serialization.Serializable

@Serializable
data class HnStory(
    val id: Long,
    val title: String? = null,
    val by: String? = null,
    val score: Int = 0,
    val descendants: Int = 0,
    val time: Long = 0,
    val url: String? = null,
    val type: String? = null,
    val deleted: Boolean = false,
    val dead: Boolean = false,
) {
    val isValid: Boolean
        get() = (!deleted) && (!dead) && (title != null) && (type == "story")
}

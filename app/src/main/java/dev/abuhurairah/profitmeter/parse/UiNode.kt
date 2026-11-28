package dev.abuhurairah.profitmeter.parse

/**
 * A tiny, Android-free copy of the parts of the screen we care about.
 * Keeping it separate lets the parser be unit-tested on a normal computer.
 */
data class UiNode(
    /** Short view id, e.g. "info_textview_stage_price_view" (package prefix removed). */
    val id: String?,
    val text: String? = null,
    val children: List<UiNode> = emptyList(),
) {
    fun findAll(wantedId: String, out: MutableList<UiNode> = mutableListOf()): List<UiNode> {
        if (id == wantedId) out += this
        for (c in children) c.findAll(wantedId, out)
        return out
    }

    fun findFirst(wantedId: String): UiNode? {
        if (id == wantedId) return this
        for (c in children) c.findFirst(wantedId)?.let { return it }
        return null
    }
}

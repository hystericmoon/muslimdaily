package id.haho.muslimdaily.feature.duas.detail

import id.haho.muslimdaily.domain.myset.ResolvedItem

/**
 * Where a dua sits in its occasion, in the order the occasion page lists it: [position] counts
 * from 1 of [total] items (a variant group is one item), with the dua to open before and after.
 */
data class EventNeighbours(
    val position: Int,
    val total: Int,
    val previousId: String?,
    val nextId: String?,
) {
    companion object {
        /** Null when [duaId] is not in [items]. */
        fun of(items: List<ResolvedItem>, duaId: String): EventNeighbours? {
            val index = items.indexOfFirst { r -> r.item.forms.any { it.id == duaId } }
            if (index < 0) return null
            return EventNeighbours(
                position = index + 1,
                total = items.size,
                previousId = items.getOrNull(index - 1)?.form?.id,
                nextId = items.getOrNull(index + 1)?.form?.id,
            )
        }
    }
}

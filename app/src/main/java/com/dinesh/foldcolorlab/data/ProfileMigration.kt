package com.dinesh.foldcolorlab.data

/**
 * Pure preset migration policy: existing IDs are user-owned and are never overwritten.
 * This intentionally preserves even entries marked as presets because the app cannot
 * reliably infer whether a starter profile was edited in place by its owner.
 */
internal object ProfileMigration {
    fun mergePreservingExisting(existing: List<ColorProfile>, starter: List<ColorProfile>): List<ColorProfile> {
        val existingIds = existing.mapTo(mutableSetOf()) { it.id }
        val additions = starter.filterNot { it.id in existingIds }
        return additions + existing
    }
}

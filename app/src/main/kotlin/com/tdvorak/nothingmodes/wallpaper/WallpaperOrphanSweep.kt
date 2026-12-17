package com.tdvorak.nothingmodes.wallpaper

import java.io.File

/**
 * Deletes cropped wallpapers no automation or builder draft references any more.
 *
 * Crop saves write `files/wallpapers/<uuid>.jpg` before the automation itself
 * is saved, so abandoned edits, replaced crops, and deleted automations all
 * leak files. The sweep runs at process start; drafts persist their JSON in
 * Room, so a draft-restored crop survives because its filename still appears
 * in the draft blob.
 */
object WallpaperOrphanSweep {
    const val DIRECTORY_NAME = "wallpapers"

    /** Names of files inside the wallpaper directory that must be kept. */
    fun referencedNames(
        wallpaperUris: Collection<String>,
        draftBlobs: Collection<String>,
    ): Set<String> {
        val names = mutableSetOf<String>()
        for (uri in wallpaperUris) {
            val name = uri.substringAfterLast('/')
            if (name.endsWith(".jpg")) names += name
        }
        for (blob in draftBlobs) {
            // Draft JSON embeds the file URI verbatim; a plain substring scan
            // is cheaper than parsing and cannot miss a reference.
            UUID_NAME.findAll(blob).forEach { names += it.value }
        }
        return names
    }

    /** File names present on disk that nothing references. */
    fun orphanedNames(
        onDisk: Collection<String>,
        referenced: Set<String>,
    ): List<String> = onDisk.filter { it.endsWith(".jpg") && it !in referenced }

    /**
     * Deletes orphans inside [filesDir]; returns the number removed. Files
     * younger than [minAgeMillis] are kept regardless: a process restart mid-
     * edit must not sweep a crop whose draft never had the chance to persist.
     */
    fun sweep(
        filesDir: File,
        referenced: Set<String>,
        nowMillis: Long = System.currentTimeMillis(),
        minAgeMillis: Long = 24 * 60 * 60 * 1000L,
    ): Int {
        val dir = File(filesDir, DIRECTORY_NAME)
        val onDisk = dir.list()?.toList() ?: return 0
        var removed = 0
        for (name in orphanedNames(onDisk, referenced)) {
            val file = File(dir, name)
            if (nowMillis - file.lastModified() < minAgeMillis) continue
            if (file.delete()) removed += 1
        }
        return removed
    }

    private val UUID_NAME = Regex("[0-9a-fA-F-]{36}\\.jpg")
}

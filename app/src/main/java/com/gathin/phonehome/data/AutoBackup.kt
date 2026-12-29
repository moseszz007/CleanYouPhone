package com.gathin.phonehome.data

import android.content.Context
import java.io.File

/**
 * Keeps the latest settings JSON snapshot in app-private storage so a broken or
 * accidentally cleared configuration can be restored without picking a file.
 */
object AutoBackup {
    private const val FILE_NAME = "auto-backup.json"

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun save(context: Context, json: String): Boolean = runCatching {
        val target = file(context)
        val tmp = File(context.filesDir, "$FILE_NAME.tmp")
        tmp.writeText(json, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(json, Charsets.UTF_8)
            tmp.delete()
        }
        true
    }.getOrDefault(false)

    fun load(context: Context): String? = runCatching {
        val source = file(context)
        if (!source.exists()) null else source.readText(Charsets.UTF_8).takeIf { it.isNotBlank() }
    }.getOrNull()
}

package com.wayline.arrowescape.data

import android.content.Context
import com.wayline.arrowescape.core.progression.SaveData
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Offline-first atomic JSON save manager.
 * Writes to a temp file and renames atomically so crashes or battery loss never corrupt progress.
 */
class SaveManager(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val saveFile: File
        get() = File(context.filesDir, SAVE_FILE_NAME)

    private val backupFile: File
        get() = File(context.filesDir, "$SAVE_FILE_NAME.bak")

    fun load(): SaveData {
        return readFile(saveFile) ?: readFile(backupFile) ?: SaveData()
    }

    fun save(data: SaveData) {
        runCatching {
            val encoded = json.encodeToString(data)
            val tmp = File(context.filesDir, "$SAVE_FILE_NAME.tmp")
            tmp.writeText(encoded)
            if (saveFile.exists()) {
                saveFile.copyTo(backupFile, overwrite = true)
            }
            if (!tmp.renameTo(saveFile)) {
                saveFile.writeText(encoded)
                tmp.delete()
            }
        }
    }

    fun exportSaveJson(data: SaveData): String = json.encodeToString(data)

    fun importSaveJson(raw: String): Result<SaveData> = runCatching {
        val parsed = json.decodeFromString<SaveData>(raw.trim())
        save(parsed)
        parsed
    }

    private fun readFile(file: File): SaveData? {
        if (!file.exists()) return null
        return runCatching {
            json.decodeFromString<SaveData>(file.readText())
        }.getOrNull()
    }

    companion object {
        private const val SAVE_FILE_NAME = "wayline_save.json"
    }
}

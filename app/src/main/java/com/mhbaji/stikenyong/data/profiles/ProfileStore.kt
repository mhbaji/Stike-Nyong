package com.mhbaji.stikenyong.data.profiles

import org.json.JSONObject
import java.io.File

/** Where profiles live. The app uses [FileProfileStore]; tests use a fake. */
interface ProfileStore {
    fun loadProfiles(): List<Profile>
    fun saveProfile(profile: Profile)
    fun deleteProfile(id: String)
    fun loadActiveId(): String?
    fun saveActiveId(id: String)
}

/**
 * One JSON file per profile in `<dir>/profiles/`, plus `<dir>/settings.json` for app-wide choices.
 * Files are written to a temporary name first so a crash cannot leave half a file.
 */
class FileProfileStore(private val dir: File) : ProfileStore {

    private val profilesDir: File
        get() = File(dir, "profiles").also { it.mkdirs() }

    private val globalFile: File
        get() = File(dir, "settings.json")

    override fun loadProfiles(): List<Profile> =
        profilesDir.listFiles { file -> file.extension == "json" }
            .orEmpty()
            .mapNotNull { file ->
                runCatching { ProfileJson.fromJson(JSONObject(file.readText())) }.getOrNull()
            }
            .sortedWith(compareBy({ it.name.lowercase() }, { it.id }))

    override fun saveProfile(profile: Profile) {
        writeAtomically(fileFor(profile.id), ProfileJson.toJson(profile).toString(2))
    }

    override fun deleteProfile(id: String) {
        fileFor(id).delete()
    }

    override fun loadActiveId(): String? =
        runCatching { JSONObject(globalFile.readText()).optString("activeProfileId") }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }

    override fun saveActiveId(id: String) {
        val json = JSONObject().apply {
            put("schemaVersion", ProfileJson.SCHEMA_VERSION)
            put("activeProfileId", id)
        }
        writeAtomically(globalFile, json.toString(2))
    }

    private fun fileFor(id: String) = File(profilesDir, id.filter { it.isLetterOrDigit() || it == '-' } + ".json")

    private fun writeAtomically(target: File, text: String) {
        val temp = File(target.path + ".tmp")
        temp.writeText(text)
        if (!temp.renameTo(target)) {
            target.writeText(text)
            temp.delete()
        }
    }
}

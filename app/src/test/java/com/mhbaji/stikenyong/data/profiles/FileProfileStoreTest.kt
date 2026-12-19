package com.mhbaji.stikenyong.data.profiles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileProfileStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun savedProfilesComeBackSortedByName() {
        val store = FileProfileStore(folder.root)
        store.saveProfile(Profile(id = "b", name = "Zed"))
        store.saveProfile(Profile(id = "a", name = "amir"))

        assertEquals(listOf("amir", "Zed"), store.loadProfiles().map { it.name })
    }

    @Test
    fun savingAgainReplacesTheSameProfile() {
        val store = FileProfileStore(folder.root)
        store.saveProfile(Profile(id = "a", name = "One"))
        store.saveProfile(Profile(id = "a", name = "Two"))

        assertEquals(listOf("Two"), store.loadProfiles().map { it.name })
    }

    @Test
    fun deleteRemovesTheFile() {
        val store = FileProfileStore(folder.root)
        store.saveProfile(Profile(id = "a", name = "One"))
        store.deleteProfile("a")

        assertEquals(emptyList<Profile>(), store.loadProfiles())
    }

    @Test
    fun brokenFilesAreSkipped() {
        val store = FileProfileStore(folder.root)
        store.saveProfile(Profile(id = "a", name = "Good"))
        File(folder.root, "profiles/broken.json").writeText("{ not json")

        assertEquals(listOf("Good"), store.loadProfiles().map { it.name })
    }

    @Test
    fun activeIdIsRememberedAndEmptyAtFirst() {
        val store = FileProfileStore(folder.root)
        assertNull(store.loadActiveId())

        store.saveActiveId("a")

        assertEquals("a", store.loadActiveId())
    }
}

package com.mhbaji.stikenyong.data.profiles

import com.mhbaji.stikenyong.core.protocol.Action
import com.mhbaji.stikenyong.core.protocol.CommandMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileRepositoryTest {

    private class FakeStore : ProfileStore {
        val profiles = linkedMapOf<String, Profile>()
        var activeId: String? = null
        override fun loadProfiles() = profiles.values.toList()
        override fun saveProfile(profile: Profile) { profiles[profile.id] = profile }
        override fun deleteProfile(id: String) { profiles.remove(id) }
        override fun loadActiveId() = activeId
        override fun saveActiveId(id: String) { activeId = id }
    }

    private val store = FakeStore()
    private var counter = 0
    private fun newRepo() = ProfileRepository(store) { "id${++counter}" }

    @Test
    fun firstLaunchCreatesADefaultProfile() {
        val repo = newRepo()

        assertEquals(listOf("Default"), repo.state.value.profiles.map { it.name })
        assertEquals("Default", repo.state.value.active.name)
        assertEquals(1, store.profiles.size)
    }

    @Test
    fun rememberedActiveProfileIsRestored() {
        store.saveProfile(Profile("a", "Amir"))
        store.saveProfile(Profile("b", "Budi"))
        store.saveActiveId("b")

        assertEquals("Budi", newRepo().state.value.active.name)
    }

    @Test
    fun createMakesANewActiveProfileWithUniqueNames() {
        val repo = newRepo()

        val first = repo.create()
        val second = repo.create()

        assertEquals("Profile", first.name)
        assertEquals("Profile 2", second.name)
        assertEquals(second.id, repo.state.value.activeId)
        assertEquals(second.id, store.activeId)
    }

    @Test
    fun duplicateCopiesSettingsUnderANewName() {
        val repo = newRepo()
        val original = repo.state.value.active
        repo.update(original.copy(commands = CommandMap().with(Action.BRAKE, 'X')))

        val copy = repo.duplicate(original.id)!!

        assertEquals("Default copy", copy.name)
        assertEquals('X', copy.commands[Action.BRAKE])
        assertFalse(copy.id == original.id)
        assertEquals(copy.id, repo.state.value.activeId)
        assertNull(repo.duplicate("missing"))
    }

    @Test
    fun lastProfileCannotBeDeleted() {
        val repo = newRepo()

        assertFalse(repo.delete(repo.state.value.activeId))
        assertEquals(1, repo.state.value.profiles.size)
    }

    @Test
    fun deletingTheActiveProfileActivatesAnother() {
        val repo = newRepo()
        val defaultId = repo.state.value.activeId
        val extra = repo.create()

        assertTrue(repo.delete(extra.id))

        assertEquals(defaultId, repo.state.value.activeId)
        assertEquals(defaultId, store.activeId)
        assertFalse(store.profiles.containsKey(extra.id))
    }

    @Test
    fun updateSavesAndKeepsNamesUnique() {
        val repo = newRepo()
        val extra = repo.create()

        assertTrue(repo.update(extra.copy(name = "default")))

        assertEquals("default 2", repo.state.value.profiles.first { it.id == extra.id }.name)
        assertEquals("default 2", store.profiles.getValue(extra.id).name)
    }

    @Test
    fun updateKeepsItsOwnNameWithoutRenaming() {
        val repo = newRepo()
        val active = repo.state.value.active

        assertTrue(repo.update(active.copy(streamIntervalMs = 100)))

        assertEquals("Default", repo.state.value.active.name)
        assertEquals(100L, repo.state.value.active.streamIntervalMs)
    }

    @Test
    fun updateRejectsBadCharactersBlankNamesAndUnknownProfiles() {
        val repo = newRepo()
        val active = repo.state.value.active

        assertFalse(repo.update(active.copy(commands = CommandMap().with(Action.BRAKE, 'F'))))
        assertFalse(repo.update(active.copy(name = "   ")))
        assertFalse(repo.update(active.copy(id = "nope")))
        assertEquals(active, repo.state.value.active)
    }

    @Test
    fun updateKeepsControlsInsideTheScreen() {
        val repo = newRepo()
        val active = repo.state.value.active
        val offScreen = ControlLayout(mapOf(ControlId.THROTTLE to WidgetLayout(0.95f, 0.9f, 0.5f, 0.5f)))

        repo.update(active.copy(layout = offScreen))

        val saved = repo.state.value.active.layout
        assertEquals(WidgetLayout(0.5f, 0.5f, 0.5f, 0.5f), saved[ControlId.THROTTLE])
        assertEquals(ControlLayout.DEFAULT_ITEMS.getValue(ControlId.STEERING), saved[ControlId.STEERING])
    }

    @Test
    fun updateCleansIntervalAndButtonLabels() {
        val repo = newRepo()
        val active = repo.state.value.active

        repo.update(active.copy(streamIntervalMs = 9999, buttonLabels = listOf("  A very long button name ", "B")))

        val saved = repo.state.value.active
        assertEquals(Profile.MAX_INTERVAL_MS, saved.streamIntervalMs)
        assertEquals(listOf("A very long", "B", ""), saved.buttonLabels)
    }
}

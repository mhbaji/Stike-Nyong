package com.mhbaji.stikenyong.data.profiles

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

data class ProfilesState(val profiles: List<Profile>, val activeId: String) {
    val active: Profile get() = profiles.first { it.id == activeId }
}

/** The list of profiles and which one is active. There is always at least one. */
class ProfileRepository(
    private val store: ProfileStore,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    private val _state = MutableStateFlow(load())
    val state: StateFlow<ProfilesState> = _state.asStateFlow()

    private fun load(): ProfilesState {
        var profiles = store.loadProfiles()
        if (profiles.isEmpty()) {
            val first = Profile(id = newId(), name = DEFAULT_NAME)
            store.saveProfile(first)
            profiles = listOf(first)
        }
        val active = profiles.firstOrNull { it.id == store.loadActiveId() } ?: profiles.first()
        return ProfilesState(profiles, active.id)
    }

    fun select(id: String) {
        if (_state.value.profiles.none { it.id == id }) return
        _state.update { it.copy(activeId = id) }
        store.saveActiveId(id)
    }

    /** Adds a profile with default settings and makes it active. */
    fun create(): Profile {
        val profile = Profile(id = newId(), name = uniqueName(NEW_NAME))
        add(profile)
        select(profile.id)
        return profile
    }

    /** Copies a profile (settings included) and makes the copy active. */
    fun duplicate(id: String): Profile? {
        val source = _state.value.profiles.firstOrNull { it.id == id } ?: return null
        val copy = source.copy(
            id = newId(),
            name = uniqueName("${source.name} ${COPY_SUFFIX}".take(Profile.MAX_NAME_LENGTH)),
        )
        add(copy)
        select(copy.id)
        return copy
    }

    /** Returns false when it is the last profile, which cannot be deleted. */
    fun delete(id: String): Boolean {
        val current = _state.value
        if (current.profiles.size <= 1 || current.profiles.none { it.id == id }) return false
        val remaining = current.profiles.filterNot { it.id == id }
        store.deleteProfile(id)
        val newActive = if (current.activeId == id) remaining.first().id else current.activeId
        _state.value = ProfilesState(remaining, newActive)
        store.saveActiveId(newActive)
        return true
    }

    /**
     * Saves an edited profile. Returns false (and changes nothing) if the name is blank,
     * the profile does not exist, or the characters are not valid.
     */
    fun update(profile: Profile): Boolean {
        if (!profile.commands.isValid) return false
        val name = profile.name.trim().take(Profile.MAX_NAME_LENGTH)
        if (name.isEmpty()) return false
        if (_state.value.profiles.none { it.id == profile.id }) return false

        val saved = profile.copy(
            name = uniqueName(name, excludingId = profile.id),
            streamIntervalMs = profile.streamIntervalMs.coerceIn(Profile.MIN_INTERVAL_MS, Profile.MAX_INTERVAL_MS),
            layout = profile.layout.sanitized(),
            buttonLabels = List(Profile.BUTTON_COUNT) { i ->
                profile.buttonLabels.getOrNull(i).orEmpty().trim().take(Profile.MAX_BUTTON_LABEL_LENGTH).trimEnd()
            },
        )
        store.saveProfile(saved)
        _state.update { current ->
            current.copy(profiles = current.profiles.map { if (it.id == saved.id) saved else it })
        }
        return true
    }

    private fun add(profile: Profile) {
        store.saveProfile(profile)
        _state.update { it.copy(profiles = it.profiles + profile) }
    }

    /** [base] if no other profile uses it (ignoring case), otherwise "base 2", "base 3", ... */
    private fun uniqueName(base: String, excludingId: String? = null): String {
        val taken = _state.value.profiles
            .filter { it.id != excludingId }
            .map { it.name.lowercase() }
            .toSet()
        if (base.lowercase() !in taken) return base
        var n = 2
        while ("$base $n".lowercase() in taken) n++
        return "$base $n"
    }

    companion object {
        const val DEFAULT_NAME = "Default"
        const val NEW_NAME = "Profile"
        const val COPY_SUFFIX = "copy"
    }
}

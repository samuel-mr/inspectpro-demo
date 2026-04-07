package com.inspectpro.profile.domain

import java.util.UUID

@JvmInline
value class ProfileId(val value: UUID) {
    companion object {
        fun of(uuid: UUID): ProfileId = ProfileId(uuid)
    }

    override fun toString() = value.toString()
}

@JvmInline
value class DisplayName private constructor(val value: String) {
    companion object {
        private val ALLOWED = Regex("^[a-zA-Z0-9 \\-]{1,100}$")

        fun of(raw: String): DisplayName {
            require(raw.isNotBlank()) { "Display name must not be blank" }
            require(raw.length < 100) { "Display name must not exceed 100 characters" }
            require(ALLOWED.matches(raw.trim())) {
                "Display name may only contain alphanumeric characters, spaces, and hyphens"
            }
            return DisplayName(raw.trim())
        }
    }
}

@JvmInline
value class UserId(val value: UUID) {
    companion object {
        fun of(uuid: UUID): UserId = UserId(uuid)
    }

    override fun toString() = value.toString()
}

enum class ProfileType {
    BASIC,
    VERIFIED_PROFESSIONAL;
}

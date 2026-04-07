package com.inspectpro.profile.domain

import com.inspectpro.credential.domain.GracePeriod
import java.time.Instant
import java.time.LocalDate

object ProfileConfig {
    // Just to avoid magic strings
    const val MIN_APPROVED_CREDENTIALS = 2
}

class Profile private constructor(
    val id: ProfileId,
    val userId: UserId,
    private var _displayName: DisplayName,
    private var _type: ProfileType,
    val createdAt: Instant,
) {
    val displayName: DisplayName get() = _displayName
    val type: ProfileType get() = _type

    companion object {

        fun create(id: ProfileId, userId: UserId, displayName: DisplayName): Profile =
            Profile(
                id = id,
                userId = userId,
                _displayName = displayName,
                _type = ProfileType.BASIC,
                createdAt = Instant.now(),
            )

        fun reconstruct(
            id: ProfileId,
            userId: UserId,
            displayName: DisplayName,
            type: ProfileType,
            createdAt: Instant,
        ): Profile = Profile(id, userId, displayName, type, createdAt)
    }

    fun updateDisplayName(newName: DisplayName) {
        _displayName = newName
    }

    // Promote if ≥2 approved credentials.
    fun tryPromoteToVerified(approvedCredentialCount: Int): Boolean {
        require(approvedCredentialCount >= 0) { "Credential count cannot be negative" }
        return if (approvedCredentialCount >= ProfileConfig.MIN_APPROVED_CREDENTIALS && _type == ProfileType.BASIC) {
            _type = ProfileType.VERIFIED_PROFESSIONAL
            true
        } else false
    }

    // Downgrade to BASIC if no approved or pending credentials remain
    fun downgradeIfEligible(
        approvedCount: Int,
        pendingCount: Int,
    ): Boolean {
        return if (_type == ProfileType.VERIFIED_PROFESSIONAL && approvedCount == 0 && pendingCount == 0) {
            _type = ProfileType.BASIC
            true
        } else false
    }

}

data class PendingInfoToDowngrade(val create: Instant)
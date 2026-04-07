package com.inspectpro.credential.domain

import com.inspectpro.profile.domain.ProfileId
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@JvmInline
value class GracePeriod(val date: LocalDate) {
    companion object{
        fun ofDays(submittedOn: Instant, days: Long) = GracePeriod(
            submittedOn.atZone(ZoneOffset.UTC).toLocalDate().minusDays(days)
        )
    }
}

/**
 * Credential aggregate root – professional certification.
 * Status flows: PENDING → APPROVED/REJECTED → EXPIRED
 */
class Credential private constructor(
    val id: UUID,
    val profileId: ProfileId,
    val type: CredentialType,
    val issuer: String,
    val licenseNumber: String,
    val expiryDate: LocalDate,
    private var _status: CredentialStatus,
    val createdAt: Instant,
) {
    val status: CredentialStatus get() = _status

    companion object {
        fun create(
            id: UUID,
            profileId: ProfileId,
            type: CredentialType,
            issuer: String,
            licenseNumber: String,
            expiryDate: LocalDate,
        ): Credential {
            require(issuer.isNotBlank()) { "Issuer must not be blank" }
            require(licenseNumber.isNotBlank()) { "License number must not be blank" }
            require(expiryDate.isAfter(LocalDate.now())) { "Expiry date must be in the future" }
            return Credential(
                id,
                profileId,
                type,
                issuer,
                licenseNumber,
                expiryDate,
                CredentialStatus.PENDING,
                Instant.now()
            )
        }

        fun reconstruct(
            id: UUID,
            profileId: ProfileId,
            type: CredentialType,
            issuer: String,
            licenseNumber: String,
            expiryDate: LocalDate,
            status: CredentialStatus,
            createdAt: Instant,
        ): Credential = Credential(id, profileId, type, issuer, licenseNumber, expiryDate, status, createdAt)
    }

    fun markExpired() {
        check(_status == CredentialStatus.APPROVED) {
            "Only APPROVED credentials can be EXPIRED!, current: $_status"
        }
        _status = CredentialStatus.EXPIRED
    }
}

package com.inspectpro.credential.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

enum class CredentialType {
    // related to air systems
    HVAC_LICENSE,
    // related to environmental
    EPA_CERTIFICATION,

    INSURANCE,
    // work permission
    STATE_LICENSE;
}

enum class CredentialStatus {
    // TODO: a Renewal is represented by
    PENDING,
    APPROVED,
    REJECTED,
    EXPIRED;

    // Status flow: PENDING → APPROVED / REJECTED → EXPIRED
    fun canTransitionTo(next: CredentialStatus): Boolean = when (this) {
        PENDING  -> next == APPROVED || next == REJECTED
        APPROVED -> next == EXPIRED
        REJECTED -> false
        EXPIRED  -> false
    }
}

@JvmInline
value class GracePeriod(val date: LocalDate) {
    companion object {
        fun ofDays(submittedOn: Instant, days: Long) = GracePeriod(
            submittedOn.atZone(ZoneOffset.UTC).toLocalDate().minusDays(days)
        )
    }
}

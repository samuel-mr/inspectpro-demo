package com.inspectpro.credential.domain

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

package com.inspectpro.credential.infra

import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Table("credentials")
open class CredentialTable(
    @Id
    val credentialId: UUID,
    val profileId: UUID,
    val type: String,
    val issuer: String,
    val licenseNumber: String,
    val expiryDate: LocalDate,
    val status: String = "PENDING",
    val createdAt: Instant = Instant.now(),
)

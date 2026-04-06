package com.inspectpro.credential.infra

import jakarta.persistence.Entity as JpaEntity
import jakarta.persistence.Id as JpaId
import jakarta.persistence.Table as JpaTable
import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@JpaEntity
@JpaTable(name = "credentials")
@Table("credentials")
open class CredentialTable(
    @Id
    @JpaId
    val credentialId: UUID,
    val profileId: UUID,
    val type: String,
    val issuer: String,
    val licenseNumber: String,
    val expiryDate: LocalDate,
    val status: String = "PENDING",
    val createdAt: Instant = Instant.now(),
)

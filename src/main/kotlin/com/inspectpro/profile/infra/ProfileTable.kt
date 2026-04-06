package com.inspectpro.profile.infra

import jakarta.persistence.Entity
import jakarta.persistence.Id as JpaId
import jakarta.persistence.Table as JpaTable
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.Version
import org.springframework.data.relational.core.mapping.Table
import java.time.Instant
import java.util.UUID

@Entity
@JpaTable(name = "profiles")
@Table("profiles")
open class ProfileTable(
    @Id
    @JpaId
    val profileId: UUID,
    val userId: UUID,
    val displayName: String,
    val type: String = "BASIC",
    val createdAt: Instant = Instant.now(),
    @Version
    var version: Long? = null,
)
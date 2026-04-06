package com.inspectpro.profile.infra

import org.springframework.data.annotation.Id
import org.springframework.data.annotation.Version
import org.springframework.data.relational.core.mapping.Table
import java.time.Instant
import java.util.UUID

@Table("profiles")
open class ProfileTable(
    @Id
    val profileId: UUID,
    val userId: UUID,
    val displayName: String,
    val type: String = "BASIC",
    val createdAt: Instant = Instant.now(),
    @Version
    var version: Long? = null,
)
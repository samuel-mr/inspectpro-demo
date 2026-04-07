package com.inspectpro.credential.infra

import org.springframework.data.r2dbc.repository.Query
import org.springframework.data.repository.reactive.ReactiveCrudRepository
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

interface CredentialRepository : ReactiveCrudRepository<CredentialTable, UUID> {

    @Query("""
        SELECT credential_id, profile_id, type, issuer, license_number, expiry_date, status, created_at
        FROM credentials
        WHERE status = 'APPROVED' AND expiry_date < :today
    """)
    fun findApprovedExpiredCredentials(today: LocalDate): Flux<CredentialTable>

    @Query("UPDATE credentials SET status = :status WHERE credential_id = :id")
    fun updateStatus(id: UUID, status: String): Mono<Long>

    // APPROVED and PENDING credential count - grouped
    @Query("""
        SELECT profile_id,
               COUNT(*) FILTER (WHERE status = 'APPROVED') AS approved_count,
               COUNT(*) FILTER (WHERE status = 'PENDING' and date(created_at) > :graceLimit)  AS pending_count
        FROM credentials
        WHERE profile_id = ANY(:profileIds)
        GROUP BY profile_id
    """)
    fun countStatusesByProfileIds(profileIds: List<UUID>, graceLimit: LocalDate): Flux<ProfileStatusCounts>

    @Query("""
        SELECT credential_id, profile_id, type, issuer, license_number, expiry_date, status, created_at
        FROM credentials
        WHERE status = 'APPROVED' AND expiry_date = :warningDate
    """)
    fun findApprovedExpiringOn(warningDate: LocalDate): Flux<CredentialTable>

    fun findByProfileId(profileId: UUID): Flux<CredentialTable>
}

data class ProfileStatusCounts(
    val profileId: UUID,
    val approvedCount: Long,
    val pendingCount: Long,
)
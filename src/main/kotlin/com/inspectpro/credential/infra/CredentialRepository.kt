package com.inspectpro.credential.infra

import org.springframework.data.r2dbc.repository.Query
import org.springframework.data.repository.reactive.ReactiveCrudRepository
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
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

}

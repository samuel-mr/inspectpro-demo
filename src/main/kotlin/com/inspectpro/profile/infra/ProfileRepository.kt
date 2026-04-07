package com.inspectpro.profile.infra

import org.springframework.data.repository.reactive.ReactiveCrudRepository
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import java.util.UUID

interface ProfileRepository : ReactiveCrudRepository<ProfileTable, UUID> {
    fun findByUserId(userId: UUID): Flux<ProfileTable>
    fun findFirstByUserId(userId: UUID): Mono<ProfileTable>
}

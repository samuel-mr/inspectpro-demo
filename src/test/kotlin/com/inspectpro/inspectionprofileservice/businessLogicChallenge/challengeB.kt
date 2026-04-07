package com.inspectpro.inspectionprofileservice.businessLogicChallenge

import com.inspectpro.credential.domain.GracePeriod
import com.inspectpro.credential.infra.CredentialRepository
import com.inspectpro.credential.infra.ProfileStatusCounts
import com.inspectpro.profile.application.ProfileVerificationService
import com.inspectpro.profile.domain.ProfileType
import com.inspectpro.profile.infra.ProfileRepository
import com.inspectpro.profile.infra.ProfileTable
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import reactor.core.publisher.Flux
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class challengeB : BehaviorSpec({

    val credentialRepository = mockk<CredentialRepository>()
    val profileRepository = mockk<ProfileRepository>()
    val profileVerificationService = ProfileVerificationService(profileRepository, credentialRepository)

    fun profileRow(profileId: UUID, type: String) = ProfileTable(
        profileId = profileId,
        userId = UUID.randomUUID(),
        displayName = "Test Inspector",
        type = type,
    )

    given("A VP's only credential expires today") {
        val profileId = UUID.randomUUID()
        val profileIds: List<UUID> = listOf(profileId)
        val profileRow = profileRow(profileId, ProfileType.VERIFIED_PROFESSIONAL.name)

        val SIMULATE_ACTIVE_EXPIRATION_DATE_WORKING: Long = 1
        val counters = ProfileStatusCounts(profileId, 0, SIMULATE_ACTIVE_EXPIRATION_DATE_WORKING)
        val gracePeriod = GracePeriod(LocalDate.of(2026, 4, 7))

        `when`("But they submitted a renewal 3 days ago (status: PENDING).") {
            every { profileRepository.findAllById(profileIds) } returns Flux.just(profileRow)
            every { credentialRepository.countStatusesByProfileIds(profileIds, gracePeriod.date) } returns Flux.just(
                counters
            )
            var profileToUpdate = profileVerificationService.buildProfileTypeUpdates(profileIds, gracePeriod)
            then("must be empty") {
                profileToUpdate shouldBe emptyList()
            }
        }
    }

    given("GracePeriod.ofDays") {

        `when`("created with 0 days") {
            val instant = Instant.parse("2026-04-15T12:00:00Z")
            val result = GracePeriod.ofDays(instant, 0)

            then("both dates must be the same") {
                result.date shouldBe LocalDate.of(2026, 4, 15)
            }
        }

        `when`("created with 7 days") {
            val instant = Instant.parse("2026-04-15T12:00:00Z")
            val result = GracePeriod.ofDays(instant, 7)

            then("must be 8 (day)") {
                result.date shouldBe LocalDate.of(2026, 4, 8)
            }
        }

        `when`("days will back to previous month") {
            val instant = Instant.parse("2026-04-01T00:00:00Z")
            val result = GracePeriod.ofDays(instant, 1)

            then("date must be previous month") {
                result.date shouldBe LocalDate.of(2026, 3, 31)
            }
        }

        `when`("days will back to previous year") {
            val instant = Instant.parse("2026-01-01T00:00:00Z")
            val result = GracePeriod.ofDays(instant, 1)

            then("date must be previous year") {
                result.date shouldBe LocalDate.of(2025, 12, 31)
            }
        }

        `when`("instant is 10:30pm as Lima time zone") {
            val instant = Instant.parse("2026-04-14T20:59:00-05:00")
            val result = GracePeriod.ofDays(instant, 0)

            then("the real UTC time must be the next day") {
                result.date shouldBe LocalDate.of(2026, 4, 15)
            }
        }


    }

})
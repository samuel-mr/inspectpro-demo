package com.inspectpro.inspectionprofileservice.regularTest.credentials

import com.inspectpro.credential.application.CredentialService
import com.inspectpro.credential.application.processExpiredResult
import com.inspectpro.credential.domain.CredentialStatus
import com.inspectpro.credential.domain.CredentialType
import com.inspectpro.credential.infra.CredentialRepository
import com.inspectpro.credential.infra.CredentialTable
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.beInstanceOf
import io.mockk.every
import io.mockk.mockk
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
/*
class CredentialServiceTest : BehaviorSpec({

    val credentialRepository = mockk<CredentialRepository>()
    val service = CredentialService(credentialRepository)

    val today = LocalDate.of(2026, 1, 2)

    Given("processExpired") {

        When("there are no expired credentials") {
            every { credentialRepository.findApprovedExpiredCredentials(today) } returns Flux.empty()

            Then("returns NoCredentialsToExpire") {
                val result = service.processExpired(today)
                result shouldBe processExpiredResult.NoCredentialsToExpire
            }
        }

        When("there are expired credentials and all succeed") {
            val profileId1 = UUID.randomUUID()
            val credId1 = UUID.randomUUID()

            val profileId2 = UUID.randomUUID()
            val credId2 = UUID.randomUUID()

            val table1 = buildCredentialTable(credId1, profileId1)
            val table2 = buildCredentialTable(credId2, profileId2)


            every { credentialRepository.findApprovedExpiredCredentials(today) } returns
                    Flux.just(table1, table2)

            every { credentialRepository.updateStatus(credId1, CredentialStatus.EXPIRED.name) } returns
                    Mono.just(1)
            every { credentialRepository.updateStatus(credId2, CredentialStatus.EXPIRED.name) } returns
                    Mono.just(1)

            Then("returns Processed with correct counts") {

                val raw_result = service.processExpired(today)
                // Its better check the type before 'as' to have clear error message
                raw_result should beInstanceOf<processExpiredResult.Processed>()
                val result = raw_result as processExpiredResult.Processed

                result.resume.affectedCredentials.size shouldBe 2
                result.resume.affectedProfiles shouldBe 2
                result.resume.affectedCredentials[0].status shouldBe CredentialStatus.EXPIRED
                result.resume.affectedCredentials[1].status shouldBe CredentialStatus.EXPIRED
            }
        }

        When("two credentials belong to the same profile") {
            val profileId = UUID.randomUUID()
            val credId1 = UUID.randomUUID()
            val credId2 = UUID.randomUUID()

            val table1 = buildCredentialTable(credId1, profileId)
            val table2 = buildCredentialTable(credId2, profileId)

            every { credentialRepository.findApprovedExpiredCredentials(today) } returns
                    Flux.just(table1, table2)

            every { credentialRepository.updateStatus(any(), any()) } returns Mono.just(1)

            Then("affectedProfiles counts distinct profiles only") {
                val raw_result = service.processExpired(today)
                // Its better check the type before 'as' to have clear error message
                raw_result should beInstanceOf<processExpiredResult.Processed>()
                val result = raw_result as processExpiredResult.Processed

                result.resume.affectedCredentials.size shouldBe 2
                result.resume.affectedProfiles shouldBe 1
                result.resume.affectedCredentials[0].status shouldBe CredentialStatus.EXPIRED
                result.resume.affectedCredentials[1].status shouldBe CredentialStatus.EXPIRED
            }
        }

        When("one credential fails to update (e.g. domain invariant or repo error)") {
            val profileId1 = UUID.randomUUID()
            val profileId2 = UUID.randomUUID()
            val credId1 = UUID.randomUUID()
            val credId2 = UUID.randomUUID()

            val rowOk = buildCredentialTable(credId1, profileId1)
            // internal rule: status != APPROVED → markExpired() will throw
            val rowBad = buildCredentialTable(credId2, profileId2, status = CredentialStatus.EXPIRED.name)

            every { credentialRepository.findApprovedExpiredCredentials(today) } returns
                    Flux.just(rowOk, rowBad)

            every { credentialRepository.updateStatus(any(), any()) } returns
                    Mono.just(1)

            Then("skips the failing credential and still processes the rest") {
                val raw_result = service.processExpired(today)
                // Its better check the type before 'as' to have clear error message
                raw_result should beInstanceOf<processExpiredResult.Processed>()
                val result = raw_result as processExpiredResult.Processed

                result.resume.affectedCredentials.size shouldBe 1
                result.resume.affectedProfiles shouldBe 1
            }
        }

        When("the repository throws while fetching expired credentials") {
            every { credentialRepository.findApprovedExpiredCredentials(today) } returns
                    Flux.error(RuntimeException("DB down"))

            Then("propagates the exception") {
                shouldThrow<RuntimeException> {
                    service.processExpired(today)
                }
            }
        }
    }
})*/

// ── helpers ──────────────────────────────────────────────────────────────────

private fun buildCredentialTable(
    credentialId: UUID = UUID.randomUUID(),
    profileId: UUID = UUID.randomUUID(),
    status: String = CredentialStatus.APPROVED.name,
    expiryDate: LocalDate = LocalDate.of(2025, 1, 10),
) = CredentialTable(
    credentialId = credentialId,
    profileId = profileId,
    type = CredentialType.HVAC_LICENSE.name,
    issuer = "Issuer Corp",
    licenseNumber = "LIC-001",
    expiryDate = expiryDate,
    status = status,
    createdAt = Instant.now(),
)
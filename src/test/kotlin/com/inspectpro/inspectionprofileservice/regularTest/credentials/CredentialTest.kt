package com.inspectpro.inspectionprofileservice.regularTest.credentials

import com.inspectpro.credential.application.CredentialService
import com.inspectpro.credential.application.processExpiredResult
import com.inspectpro.credential.domain.CredentialStatus
import com.inspectpro.credential.domain.CredentialType
import com.inspectpro.credential.domain.GracePeriod
import com.inspectpro.credential.infra.CredentialRepository
import com.inspectpro.credential.infra.CredentialTable
import com.inspectpro.profile.application.ProfileVerificationService
import com.inspectpro.profile.infra.ProfileRepository
import com.inspectpro.profile.infra.ProfileTable
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.springframework.transaction.ReactiveTransaction
import org.springframework.transaction.reactive.TransactionCallback
import org.springframework.transaction.reactive.TransactionalOperator
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class CredentialServiceTest : BehaviorSpec({

    val credentialRepository = mockk<CredentialRepository>()
    val profileRepository = mockk<ProfileRepository>()
    val profileVerificationService = mockk<ProfileVerificationService>()
    val txOperator = mockk<TransactionalOperator>()
    val mockTx = mockk<ReactiveTransaction>(relaxed = true)

    val service = CredentialService(
        credentialRepository, profileRepository, profileVerificationService, txOperator
    )

    val today = LocalDate.of(2025, 6, 1)
    val gracePeriod = GracePeriod(LocalDate.of(2025, 5, 25))

    fun approvedCredentialRow(profileId: UUID) = CredentialTable(
        credentialId = UUID.randomUUID(),
        profileId = profileId,
        type = CredentialType.HVAC_LICENSE.name,
        issuer = "Alguien issuer",
        licenseNumber = "LIC-001",
        expiryDate = today.minusDays(1),
        status = CredentialStatus.APPROVED.name,
        createdAt = Instant.now(),
    )

    fun profileRow(profileId: UUID, type: String) = ProfileTable(
        profileId = profileId,
        userId = UUID.randomUUID(),
        displayName = "Test Inspector",
        type = type,
    )

    // This lets repository mocks inside the txOperator block be verified normally.
    fun setupTxOperator() {
        every { txOperator.execute<Any>(any()) } answers {
            Flux.from(firstArg<TransactionCallback<Any>>().doInTransaction(mockTx))
        }
    }

    afterTest { clearAllMocks() }


    given("there are no expired credentials") {
        beforeTest {
            every { credentialRepository.findApprovedExpiredCredentials(today) } returns Flux.empty()
        }

        `when`("processExpired is called") {
            then("returns NoCredentialsToExpire and don't call a transaction") {
                val result = service.processExpired(today, gracePeriod)

                result shouldBe processExpiredResult.NoCredentialsToExpire
                verify(exactly = 0) { txOperator.execute<Any>(any()) }
            }
        }
    }

    // It's just a happy path ...
    given("an APPROVED credential + a profile downgradable") {
        val profileId = UUID.randomUUID()
        val credentialRow = approvedCredentialRow(profileId)
        val profileAsBasicRow = profileRow(profileId, type = "BASIC")

        beforeTest {
            setupTxOperator()
            every { credentialRepository.findApprovedExpiredCredentials(today) } returns Flux.just(credentialRow)
            every { credentialRepository.updateStatus(credentialRow.credentialId, "EXPIRED") } returns Mono.just(1L)
            coEvery { profileVerificationService.buildProfileTypeUpdates(any(), gracePeriod) } returns listOf(
                profileAsBasicRow
            )
            every { profileRepository.saveAll(any<Iterable<ProfileTable>>()) } returns Flux.just(profileAsBasicRow)
        }

        `when`("processExpired is called") {
            then("all internal methods must be called (happy path)") {
                service.processExpired(today, gracePeriod)

                verify(exactly = 1) { txOperator.execute<Any>(any()) }
                verify(exactly = 1) { credentialRepository.updateStatus(credentialRow.credentialId, "EXPIRED") }
                verify(exactly = 1) { profileRepository.saveAll(listOf(profileAsBasicRow)) }
            }

            then("returns Processed with correct internal values") {
                val result = service.processExpired(today, gracePeriod)

                result.shouldBeInstanceOf<processExpiredResult.Processed>()
                val processed = result as processExpiredResult.Processed
                processed.resume.affectedProfiles shouldBe listOf(profileId)
                processed.resume.affectedCredentials shouldHaveSize 1
            }
        }
    }
})
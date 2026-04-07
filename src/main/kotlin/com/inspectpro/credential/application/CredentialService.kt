package com.inspectpro.credential.application

import com.github.f4b6a3.uuid.UuidCreator
import com.inspectpro.credential.domain.Credential
import com.inspectpro.credential.domain.CredentialStatus
import com.inspectpro.credential.domain.CredentialType
import com.inspectpro.credential.domain.GracePeriod
import com.inspectpro.credential.infra.CredentialRepository
import com.inspectpro.credential.infra.CredentialTable
import com.inspectpro.profile.application.ProfileVerificationService
import com.inspectpro.profile.domain.ProfileId
import com.inspectpro.profile.infra.ProfileRepository
import com.inspectpro.profile.infra.ProfileTable
import kotlinx.coroutines.reactive.awaitFirstOrNull
import kotlinx.coroutines.reactive.awaitSingle
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.reactive.TransactionalOperator
import org.springframework.transaction.reactive.executeAndAwait
import java.time.LocalDate
import java.util.UUID
import kotlin.collections.mutableSetOf
import kotlin.text.insert

sealed interface SubmitCredentialResult {
    data class Success(val credential: CredentialTable) : SubmitCredentialResult
    data class ValidationError(val message: String) : SubmitCredentialResult
}

data class ExpiryPlan(
    val affectedProfileIds: List<UUID>,
    val affectedCredentials: List<Credential>,
    val profilesToSave: List<ProfileTable>,
)

data class ProcessedItem(
    val affectedProfiles: List<UUID>,
    val affectedCredentials: List<Credential>
)

sealed interface processExpiredResult {
    object NoCredentialsToExpire : processExpiredResult
    object InfraError : processExpiredResult
    data class Processed(val resume: ProcessedItem) : processExpiredResult
}

sealed interface GetCredentialResult {
    data class Success(val credential: CredentialTable) : GetCredentialResult
    data object NotFound : GetCredentialResult
    data object AccessDenied : GetCredentialResult
}

@Service
class CredentialService(
    private val credentialRepository: CredentialRepository,
    private val profileRepository: ProfileRepository,
    private val profileVerificationService: ProfileVerificationService,
    private val txOperator: TransactionalOperator,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    suspend fun processExpired(today: LocalDate, gracePeriod: GracePeriod): processExpiredResult {
        val plan = buildProfileAndCredentialToExpire(today, gracePeriod)
            ?: return processExpiredResult.NoCredentialsToExpire

        // persist credentails and profiles as transaction
        txOperator.executeAndAwait {
            plan.affectedCredentials.forEach { credential ->
                credentialRepository.updateStatus(credential.id, credential.status.name).awaitSingle()
            }
            if (plan.profilesToSave.isNotEmpty()) {
                profileRepository.saveAll(plan.profilesToSave).collectList().awaitSingle()
            }
        }

        plan.affectedCredentials.forEach { credential ->
            log.info("Expired credential {} (profile={})", credential.id, credential.profileId.value)
        }

        if (plan.profilesToSave.isNotEmpty()) {
            log.info("Re-evaluated {} profile(s) after credential expiry", plan.profilesToSave.size)
        }

        return processExpiredResult.Processed(
            resume = ProcessedItem(
                affectedProfiles = plan.affectedProfileIds,
                affectedCredentials = plan.affectedCredentials,
            )
        )
    }

    private suspend fun buildProfileAndCredentialToExpire(today: LocalDate, gracePeriod: GracePeriod): ExpiryPlan? {
        val expiredTables = credentialRepository
            .findApprovedExpiredCredentials(today)
            .collectList()
            .awaitSingle()

        if (expiredTables.isEmpty()) return null

        // only in-memory transitions only
        val affectedProfileIds = linkedSetOf<UUID>()
        val affectedCredentials = mutableListOf<Credential>()

        expiredTables.forEach { row ->
            try {
                val credential = row.toDomain()
                credential.markExpired()  // enforces invariant: only APPROVED → EXPIRED
                affectedProfileIds.add(row.profileId)
                affectedCredentials.add(credential)
            } catch (e: Exception) {
                log.error(
                    "Failed to expire credential {} – skipping (other credentials still processed)",
                    row.credentialId, e
                )
            }
        }

        if (affectedCredentials.isEmpty()) return null

        // compute profile type updates in memory
        val profilesToSave =
            profileVerificationService.buildProfileTypeUpdates(affectedProfileIds.toList(), gracePeriod)
        return ExpiryPlan(
            affectedProfileIds = affectedProfileIds.toList(),
            affectedCredentials = affectedCredentials,
            profilesToSave = profilesToSave,
        )
    }

    suspend fun findApproachingExpiry(today: LocalDate, warningDays: Long = 30): List<Credential> =
        credentialRepository
            .findApprovedExpiringOn(today.plusDays(warningDays))
            .collectList()
            .awaitSingle()
            .map { it.toDomain() }

    suspend fun list(profileId: UUID): List<CredentialTable> =
        credentialRepository.findByProfileId(profileId).collectList().awaitSingle()

    suspend fun getById(id: UUID, profileId: UUID): GetCredentialResult {
        val credential = credentialRepository.findById(id).awaitFirstOrNull()
            ?: return GetCredentialResult.NotFound
        if (credential.profileId != profileId) return GetCredentialResult.AccessDenied
        return GetCredentialResult.Success(credential)
    }

    suspend fun submit(
        profileId: UUID,
        type: String,
        issuer: String,
        licenseNumber: String,
        expiryDate: LocalDate,
    ): SubmitCredentialResult {
        val credential = try {
            // ... just to check internal validations
            Credential.create(
                id = UuidCreator.getTimeOrderedEpoch(),
                profileId = ProfileId(profileId),
                type = CredentialType.valueOf(type.uppercase()),
                issuer = issuer,
                licenseNumber = licenseNumber,
                expiryDate = expiryDate,
            )
        } catch (e: IllegalArgumentException) {
            return SubmitCredentialResult.ValidationError(e.message ?: "Invalid credential")
        }

        val table = credential.toTable()
        val saved = credentialRepository.save( table  ).awaitSingle()

        return SubmitCredentialResult.Success(saved)
    }
}

fun CredentialTable.toDomain(): Credential = Credential.reconstruct(
    id = credentialId,
    profileId = ProfileId(profileId),
    type = CredentialType.valueOf(type),
    issuer = issuer,
    licenseNumber = licenseNumber,
    expiryDate = expiryDate,
    status = CredentialStatus.valueOf(status),
    createdAt = createdAt,
)

fun Credential.toTable(): CredentialTable = CredentialTable(
    credentialId = id,
    profileId = profileId.value,
    type = type.name,
    issuer = issuer,
    licenseNumber = licenseNumber,
    expiryDate = expiryDate,
    status = status.name,
    createdAt = createdAt,
)
package com.inspectpro.credential.application
import com.inspectpro.credential.domain.Credential
import com.inspectpro.credential.domain.CredentialStatus
import com.inspectpro.credential.domain.CredentialType
import com.inspectpro.credential.infra.CredentialRepository
import com.inspectpro.credential.infra.CredentialTable
import com.inspectpro.profile.domain.ProfileId
import kotlinx.coroutines.reactive.awaitSingle
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.LocalDate
import java.util.UUID
import kotlin.collections.mutableSetOf

data class ProcessedItem(
    val affectedProfiles: Int,
    val affectedCredentials: List<Credential>
)

sealed interface processExpiredResult {
    object NoCredentialsToExpire : processExpiredResult
    object InfraError : processExpiredResult
    data class Processed(val resume: ProcessedItem) : processExpiredResult
}

@Service
class CredentialService(
    private val credentialRepository: CredentialRepository
) {
    private val log = LoggerFactory.getLogger(javaClass)

    suspend fun processExpired(today: LocalDate): processExpiredResult {

        var expiredTables =
            credentialRepository
                .findApprovedExpiredCredentials(today)
                .collectList()
                .awaitSingle()

        if (expiredTables.isEmpty()) {
            return processExpiredResult.NoCredentialsToExpire
        }

        val affectedProfileIds = mutableSetOf<UUID>()
        val affectedCredentials = mutableListOf<Credential>()

        expiredTables.forEach { table ->
            try {
                val domain = table.toDomain()
                domain.markExpired()  // enforces invariant: only APPROVED can transition to EXPIRED
                credentialRepository.updateStatus(domain.id, domain.status.name).awaitSingle()

                affectedProfileIds.add(table.profileId)
                affectedCredentials.add(domain)
                log.info("Expired credential {} (profile={})", table.credentialId, table.profileId)
            } catch (e: Exception) {
                log.error(
                    "Failed to expire credential {} – skipping (other credentials still processed)",
                    table.credentialId, e
                )
            }
        }
        return processExpiredResult.Processed(
            resume = ProcessedItem(
                affectedProfiles = affectedProfileIds.size,
                affectedCredentials
            )
        )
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
package com.inspectpro.profile.application

import com.inspectpro.credential.domain.GracePeriod
import com.inspectpro.credential.infra.CredentialRepository
import com.inspectpro.credential.infra.ProfileStatusCounts
import com.inspectpro.profile.domain.DisplayName
import com.inspectpro.profile.domain.Profile
import com.inspectpro.profile.domain.ProfileId
import com.inspectpro.profile.domain.ProfileType
import com.inspectpro.profile.domain.UserId
import com.inspectpro.profile.infra.ProfileRepository
import com.inspectpro.profile.infra.ProfileTable
import kotlinx.coroutines.reactive.awaitSingle
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class ProfileVerificationService(
    private val profileRepository: ProfileRepository,
    private val credentialRepository: CredentialRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    // Loads all data needed to update profile type and returns only the rows that actually changed.
    suspend fun buildProfileTypeUpdates(
        profileIds: List<UUID>,
        gracePeriod: GracePeriod,
    ): List<ProfileTable> {
        if (profileIds.isEmpty()) return emptyList()

        // Get profiles
        val profileRows = profileRepository.findAllById(profileIds)
            .collectList().awaitSingle()
            .associateBy { it.profileId }

        // Get counters by profiles
        val counts: Map<UUID, ProfileStatusCounts> = credentialRepository
            .countStatusesByProfileIds(profileIds, gracePeriod.date)
            .collectList().awaitSingle()
            .associateBy { it.profileId }

        // Apply domain rules,
        val toUpdate: List<ProfileTable> = profileRows.values.mapNotNull { row ->
            checkToPromoteOrDowngrade(row, counts)
        }

        return toUpdate
    }

    private fun checkToPromoteOrDowngrade(
        row: ProfileTable,
        counts: Map<UUID, ProfileStatusCounts>
    ): ProfileTable? {
        val profile = Profile.reconstruct(
            id = ProfileId.of(row.profileId),
            userId = UserId.of(row.userId),
            displayName = DisplayName.of(row.displayName),
            type = ProfileType.valueOf(row.type),
            createdAt = row.createdAt,
        )
        val counter =
            counts[row.profileId] ?: throw IllegalStateException("Missing profileId ${row.profileId} in counts")

        val changed =
            profile.tryPromoteToVerified(counter.approvedCount.toInt()) ||
                    profile.downgradeIfEligible(counter.approvedCount.toInt(), counter.pendingCount.toInt())

        if (!changed) return null

        log.info(
            "Profile {} type changed: {} → {}",
            row.profileId, row.type, profile.type.name
        )
        return ProfileTable(
            profileId = row.profileId,
            userId = row.userId,
            displayName = profile.displayName.value,
            type = profile.type.name,
            createdAt = row.createdAt,
            version = row.version,
        )
    }
}

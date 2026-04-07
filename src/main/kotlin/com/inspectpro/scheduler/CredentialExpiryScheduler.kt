package com.inspectpro.scheduler

import com.inspectpro.credential.application.CredentialService
import com.inspectpro.credential.application.processExpiredResult
import com.inspectpro.credential.domain.GracePeriod
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class CredentialExpiryScheduler(
    private val credentialService: CredentialService,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    // @Scheduled does not support suspend – soo coroutine scope required
    private val scope = CoroutineScope(Dispatchers.Default)

    @Scheduled(cron = "*/10 * * * * *", zone = "UTC")
    fun runDailyExpiryCheck() {
        scope.launch {
            val today = LocalDate.now(ZoneOffset.UTC)
            val gracePeriod = GracePeriod.ofDays(Instant.now(), 7)
            log.info("Starting daily credential expiry check for date: {}", today)
            when (val result = credentialService.processExpired(today, gracePeriod)) {
                processExpiredResult.NoCredentialsToExpire -> {
                    log.info("⏹️ There is no credentials to expire")
                }

                processExpiredResult.InfraError -> {
                    log.warn("❌ Internal infra error, bypassed")
                }

                is processExpiredResult.Processed -> {
                    val affectedProfileIds: List<UUID> = result.resume.affectedProfiles
                    log.info(
                        "✅ Marked {} credential(s) as EXPIRED across {} profile(s)",
                        result.resume.affectedCredentials.size, affectedProfileIds.size
                    )

                    // 30-day expiry warnings
                    val approaching = credentialService.findApproachingExpiry(today)

                    approaching.forEach { credential ->
                        log.warn(
                            "EXPIRATION WARNING: Credential {} (profile={}) expires on {} – {} days remaining",
                            credential.id,
                            credential.profileId.value,
                            credential.expiryDate,
                            ChronoUnit.DAYS.between(today, credential.expiryDate),
                        )
                    }
                }
            }


            log.info("Daily credential expiry check completed")
        }
    }
}
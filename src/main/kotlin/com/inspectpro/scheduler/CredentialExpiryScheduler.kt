package com.inspectpro.scheduler

import com.inspectpro.credential.application.CredentialService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@Component
class CredentialExpiryScheduler(
    private val credentialService: CredentialService,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    // @Scheduled does not support suspend – soo coroutine scope required
    private val scope = CoroutineScope(Dispatchers.Default)

    @Scheduled(cron = "0 0 2 * * *", zone = "UTC")
    fun runDailyExpiryCheck() {
        scope.launch {
            val today = LocalDate.now(ZoneOffset.UTC)
            log.info("Starting daily credential expiry check for date: {}", today)

            val expiredTables = credentialService
                .findApprovedExpiredCredentials(today)

            if (expiredTables.isEmpty()) {
                log.info("No credentials to expire today")
            }

            val affectedProfileIds = mutableSetOf<UUID>()

            expiredTables.forEach { table ->
                try {
                    credentialService.expireCredential(table)
                    affectedProfileIds.add(table.profileId)
                    log.info("Expired credential {} (profile={})", table.credentialId, table.profileId)
                } catch (e: Exception) {
                    log.error(
                        "Failed to expire credential {} – skipping (other credentials still processed)",
                        table.credentialId, e
                    )
                }
            }

            if (affectedProfileIds.isNotEmpty()) {
                log.info(
                    "Marked {} credential(s) as EXPIRED across {} profile(s)",
                    expiredTables.size, affectedProfileIds.size
                )
            }
        }
    }
}
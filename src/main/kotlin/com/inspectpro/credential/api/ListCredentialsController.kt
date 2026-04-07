package com.inspectpro.credential.api

import com.inspectpro.credential.api.GeneralHardcode.Companion.HARCODE_PROFILE_ID
import com.inspectpro.credential.application.CredentialService
import com.inspectpro.credential.infra.CredentialTable
import org.springframework.web.bind.annotation.RestController
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag

import kotlinx.coroutines.reactive.awaitSingle
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/credentials")
@Tag(name = "Credentials", description = "Professional credential management")
class ListCredentialsController(
    private val credentialService: CredentialService,
) {
    @GetMapping
    @Operation(
        summary = "List credentials for current profile (the profileId it's hardcoded)",
        responses = [ApiResponse(responseCode = "200", description = "Credential list")]
    )
    suspend fun handle(): ResponseEntity<List<Response>> {
        // I didn't implement the security feautures, soo it's hardcoded for testing purpose
        val profileId = HARCODE_PROFILE_ID
        val credentials = credentialService.list(profileId).map { Response.from(it) }
        return ResponseEntity.ok(credentials)
    }

    data class Response(
        val credentialId: UUID,
        val profileId: UUID,
        val type: String,
        val issuer: String,
        val licenseNumber: String,
        val expiryDate: LocalDate,
        val status: String,
        val createdAt: Instant,
    ) {
        companion object {
            fun from(table: CredentialTable) = Response(
                credentialId = table.credentialId,
                profileId = table.profileId,
                type = table.type,
                issuer = table.issuer,
                licenseNumber = table.licenseNumber,
                expiryDate = table.expiryDate,
                status = table.status,
                createdAt = table.createdAt,
            )
        }
    }
}

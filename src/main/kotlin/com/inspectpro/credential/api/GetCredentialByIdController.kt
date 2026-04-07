package com.inspectpro.credential.api

import com.inspectpro.credential.api.GeneralHardcode.Companion.HARCODE_PROFILE_ID
import com.inspectpro.credential.application.CredentialService
import com.inspectpro.credential.application.GetCredentialResult
import com.inspectpro.credential.infra.CredentialTable
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class GeneralHardcode{
    companion object {
        val HARCODE_PROFILE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111")
    }
}

@RestController
@RequestMapping("/api/v1/credentials")
@Tag(name = "Credentials", description = "Professional credential management")
class GetCredentialByIdController(
    private val credentialService: CredentialService,
) {
    @GetMapping("/{id}")
    @Operation(
        summary = "Get credential by ID. e.g for the input (for ok workflow : c1111111-0000-0000-0000-000000000001  ... for forbidden: c2222222-0000-0000-0000-000000000001)",
        responses = [
            ApiResponse(responseCode = "200", description = "Credential found"),
            ApiResponse(responseCode = "403", description = "Access denied"),
            ApiResponse(responseCode = "404", description = "Not found"),
        ]
    )
    suspend fun handle(@PathVariable id: UUID): ResponseEntity<Response> {
        val profileId = HARCODE_PROFILE_ID

        return when (val result = credentialService.getById(id, profileId)) {
            is GetCredentialResult.Success -> ResponseEntity.ok(Response.from(result.credential))
            is GetCredentialResult.NotFound -> ResponseEntity.notFound().build()
            is GetCredentialResult.AccessDenied -> ResponseEntity.status(HttpStatus.FORBIDDEN).build()
        }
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

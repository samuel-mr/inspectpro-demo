package com.inspectpro.credential.api

import com.inspectpro.credential.api.GeneralHardcode.Companion.HARCODE_PROFILE_ID
import com.inspectpro.credential.application.CredentialService
import com.inspectpro.credential.application.SubmitCredentialResult
import com.inspectpro.credential.infra.CredentialTable
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/credentials")
@Tag(name = "Credentials", description = "Professional credential management")
class SubmitCredentialController(
    private val credentialService: CredentialService,
) {
    @PostMapping
    @Operation(
        summary = "Create a credential",
        description = "",
        responses = [
            ApiResponse(responseCode = "201", description = "Credential submitted"),
            ApiResponse(responseCode = "422", description = "Validation error"),
        ]
    )
    suspend fun handle(@Valid @RequestBody request: Request): ResponseEntity<Response> {
        val profileId = HARCODE_PROFILE_ID
        return when (
            val result = credentialService.submit(
                profileId = profileId,
                type = request.type,
                issuer = request.issuer,
                licenseNumber = request.licenseNumber,
                expiryDate = request.expiryDate,
            )
        ) {
            is SubmitCredentialResult.Success ->
                ResponseEntity.created(URI.create("/api/v1/credentials/${result.credential.credentialId}"))
                    .body(Response.from(result.credential))
            is SubmitCredentialResult.ValidationError ->
                ResponseEntity.badRequest().build()
        }
    }

    data class Request(
        @field:NotBlank val type: String,
        @field:NotBlank val issuer: String,
        @field:NotBlank val licenseNumber: String,
        @field:NotNull val expiryDate: LocalDate,
    )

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
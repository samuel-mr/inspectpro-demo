package com.inspectpro.inspectionprofileservice.regularTest.profile

import com.inspectpro.profile.domain.DisplayName
import com.inspectpro.profile.domain.Profile
import com.inspectpro.profile.domain.ProfileConfig
import com.inspectpro.profile.domain.ProfileId
import com.inspectpro.profile.domain.ProfileType
import com.inspectpro.profile.domain.UserId
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import java.util.UUID

const val USER1 = "TestUser1"

class ProfileTest : BehaviorSpec({

    fun newProfile() = Profile.create(
        id = ProfileId(UUID.randomUUID()),
        userId = UserId(UUID.randomUUID()),
        displayName = DisplayName.of(USER1),
    )

    fun vipProfile() = Profile.reconstruct(
        id = ProfileId(UUID.randomUUID()),
        userId = UserId(UUID.randomUUID()),
        displayName = DisplayName.of("VP User"),
        type = ProfileType.VERIFIED_PROFESSIONAL,
        createdAt = Instant.now(),
    )

    given("a new profile") {
        val profile = newProfile()
//
        then("type should be BASIC") {
            profile.type shouldBe ProfileType.BASIC
        }
//
        then("display name should match the one provided") {
            profile.displayName.value shouldBe USER1
        }
    }


    given("a BASIC profile and a credential count") {

        // TODO : Pending to looking for another way more concise because the test are pretty the same
        `when`("there are 2 approved credentials") {
            val profile = newProfile()
            val promoted =
                profile.tryPromoteToVerified(approvedCredentialCount = ProfileConfig.MIN_APPROVED_CREDENTIALS)
            then("the profile should be promoted to VERIFIED_PROFESSIONAL") {
                promoted shouldBe true
                profile.type shouldBe ProfileType.VERIFIED_PROFESSIONAL
            }
        }

        `when`("there are more than 2 approved credentials") {
            val profile = newProfile()
            val promoted = profile.tryPromoteToVerified(approvedCredentialCount = 5)
            then("the profile is still promoted") {
                promoted shouldBe true
                profile.type shouldBe ProfileType.VERIFIED_PROFESSIONAL
            }
        }

        `when`("there is only 1 approve credential") {
            val profile = newProfile()
            val promoted = profile.tryPromoteToVerified(approvedCredentialCount = 1)
            then("the profile should remain BASIC") {
                promoted shouldBe false
                profile.type shouldBe ProfileType.BASIC
            }
        }

        `when`("there are 0 approved credentials") {
            val profile = newProfile()
            val promoted = profile.tryPromoteToVerified(approvedCredentialCount = 0)
            then("the profile should remain BASIC") {
                promoted shouldBe false
                profile.type shouldBe ProfileType.BASIC
            }
        }
    }


    given("a VERIFIED_PROFESSIONAL profile") {

        `when`("has 0 approved AND 0 pending credentials") {
            val profile = vipProfile()
            val downgraded = profile.downgradeIfEligible(approvedCount = 0, pendingCount = 0)
            then("should be downgraded to BASIC") {
                downgraded shouldBe true
                profile.type shouldBe ProfileType.BASIC
            }
        }

        `when`("it has 0 approved credentials but 1 PENDING (renewal grace period)") {
            val profile = vipProfile()
            val downgraded = profile.downgradeIfEligible(approvedCount = 0, pendingCount = 1)
            then("it should NOT be downgraded – the pending renewal protects VP status") {
                downgraded shouldBe false
                profile.type shouldBe ProfileType.VERIFIED_PROFESSIONAL
            }
        }

        `when`("it still has approved credentials") {
            val profile = vipProfile()
            val downgraded = profile.downgradeIfEligible(approvedCount = 2, pendingCount = 0)
            then("it should NOT be downgraded") {
                downgraded shouldBe false
                profile.type shouldBe ProfileType.VERIFIED_PROFESSIONAL
            }
        }
    }

    given("a BASIC profile evaluated for downgrade eligibiliti") {
        `when`("has 0 approve and 0 pending credential") {
            val profile = newProfile()
            val downgraded = profile.downgradeIfEligible(approvedCount = 0, pendingCount = 0)
            then("it should not change (already BASIC)") {
                downgraded shouldBe false
                profile.type shouldBe ProfileType.BASIC
            }
        }
    }

    given("a profile with an existing display name") {
        val profile = newProfile()

        `when`("updateDisplayName is called with a new name") {
            val newName = DisplayName.of("Maria G")
            profile.updateDisplayName(newName)
            then("the display name should reflect the new value") {
                profile.displayName shouldBe newName
            }
        }
    }

})

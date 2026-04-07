package com.inspectpro.inspectionprofileservice.regularTest.profile

import com.inspectpro.profile.domain.DisplayName
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe

class DisplayNameTest : BehaviorSpec({

    given("display name that is ok") {

        `when`("contains only alphanumeric characters") {
            val name = DisplayName.of("Yoni2")
            then("is ok") {
                name.value shouldBe "Yoni2"
            }
        }

        `when`("has whitespace") {
            val name = DisplayName.of("  Bob  ")
            then("it is trimmed") {
                name.value shouldBe "Bob"
            }
        }

        `when`("is less than 100 characters") {
            val name = DisplayName.of("A".repeat(99))
            then("is ok") {
                name.value.length shouldBe 99
            }
        }
    }

    given("display name that is invalid") {

        `when`("is blank") {
            then("should throw IllegalArgumentException") {
                shouldThrow<IllegalArgumentException> { DisplayName.of("") }
                shouldThrow<IllegalArgumentException> { DisplayName.of("   ") }
            }
        }

        `when`("Is more than 100 characters") {
            then("should throw IllegalArgumentException") {
                shouldThrow<IllegalArgumentException> { DisplayName.of("A".repeat(101)) }
            }
        }

        `when`("contains special characters") {
            then("should throw IllegalArgumentException") {
                shouldThrow<IllegalArgumentException> { DisplayName.of("Bach@") }
                shouldThrow<IllegalArgumentException> { DisplayName.of("#1") }
            }
        }
    }
})

# Domain Context:
- I have worked on Profile (incomplete), Credential (incomplete), and the "Scheduled Jobs" (semi-complete)
# Tech decisions:
- Library:
  - WebFlux + R2DBC : used with coroutines instead of traditional approach, because it's more readable
  - Flyway: migration, about the generated code it allows to manipulate the syntax
  - JPA : Used only in dev-time. To add some tag for Flyway's migration 
  - UUID v7 for IDs : great for distributed system/microservice/event driven arch
    - trade-off: @Version needed https://github.com/samuel-mr/inspectpro-demo/blob/de2ed233c14b375af285d646937572a03c07d84b/src/main/kotlin/com/inspectpro/profile/infra/ProfileTable.kt#L23
  - Scheduler: use the Unix-time format (easy to read ...when you learn the format)
  - Kotest: I think the behavior spec is more readable https://github.com/samuel-mr/inspectpro-demo/blob/e862b2f036a6578fadfb4f60acdb55854bed5213/src/test/kotlin/com/inspectpro/inspectionprofileservice/regularTest/profile/DisplayNameTest.kt#L34

# How I work
1. implement the domain -> create test for domain (100% code coverage for pure logic) -> continue with the higher-level layers ... but in this case it's incomplete

# Business Logic Challenges
- Challenge B: Credential Expiration Grace Period
  - Should they keep VP status? How do you implement the "grace period" logic? Show your database query or code logic
    - (answer): Yes, they should.
    - context: 
      - Initially, I planned to implement two main approaches: a) pure DDD and b) a hybrid model. So far, I've only finished the hybrid one (CredentialExpiryScheduler) https://github.com/samuel-mr/inspectpro-demo/blob/e862b2f036a6578fadfb4f60acdb55854bed5213/src/main/kotlin/com/inspectpro/scheduler/CredentialExpiryScheduler.kt#L28
      - The applied hybrid approach it's focus on reading few data from the database
      - The grace period is set on value object https://github.com/samuel-mr/inspectpro-demo/blob/e862b2f036a6578fadfb4f60acdb55854bed5213/src/main/kotlin/com/inspectpro/scheduler/CredentialExpiryScheduler.kt#L31
      - The grace period is used into the SQL https://github.com/samuel-mr/inspectpro-demo/blob/a1fe2319ee53a82953c062090bbd48f650172e02/src/main/kotlin/com/inspectpro/credential/infra/CredentialRepository.kt#L27
      - (Assuming this isn't resource-heavy) For real-world scenario this one could be a full DDD so all those rows would have been loaded into memory aim to do the logic and test clear and complete in code
      - Test for grace-period: unit test https://github.com/samuel-mr/inspectpro-demo/blob/237531264c5ffaae7d301f3f2ae5302e78c610e9/src/test/kotlin/com/inspectpro/inspectionprofileservice/businessLogicChallenge/challengeB.kt#L53
      - Test for the challenge itself: For my current implementation (no full data in-memory) The right approach is using integration or E2E tests (with Playwright), but I didn't have enough time, I've only implemented a simple behavioral test (happy path) https://github.com/samuel-mr/inspectpro-demo/blob/237531264c5ffaae7d301f3f2ae5302e78c610e9/src/test/kotlin/com/inspectpro/inspectionprofileservice/businessLogicChallenge/challengeB.kt#L32

# Incomplete work
- Several try-catches are missing since I'm still deciding how to organize the global handlers.
- Each layer needs its own try-catch for log enrichment, but I need more time to structure the internal exceptions—especially for db (or other external) issues like index locks that, for example, should trigger email alerts
- The credential it's only implemented to create, get and list. the create process is incomplete

# Required
### Database Design: 
- incomplete

### Challenge Solutions:
- Described in 'Business Logic Challenges' section

### Trade-offs:
- Testing: Given more time, I would refactor this to make the intent of the objects clearer and easier to read, maybe applying some builder pattern. https://github.com/samuel-mr/inspectpro-demo/blob/237531264c5ffaae7d301f3f2ae5302e78c610e9/src/test/kotlin/com/inspectpro/inspectionprofileservice/regularTest/credentials/CredentialTest.kt#L47
- Testing: I would sarch for something more simple instead of almost repeat the same test structure https://github.com/samuel-mr/inspectpro-demo/blob/e862b2f036a6578fadfb4f60acdb55854bed5213/src/test/kotlin/com/inspectpro/inspectionprofileservice/regularTest/profile/ProfileTest.kt#L47 like "inlineData" https://dev.to/hbolajraf/c-unit-tests-with-xunit-and-complex-inline-data-object-312h
- Domain errors: This implementation in incorrect, it's just to avoid to collapse in case there are some error. I need to check how to create the bubble propagation with rich information. https://github.com/samuel-mr/inspectpro-demo/blob/a1fe2319ee53a82953c062090bbd48f650172e02/src/main/kotlin/com/inspectpro/credential/application/CredentialService.kt#L164
- Domain structure: In general, I try to move the logic close to the domain, but in this case, this implementation it's an hibrid, so some logic are in the domain entities, I didn't complete a full DDD example https://github.com/samuel-mr/inspectpro-demo/blob/e862b2f036a6578fadfb4f60acdb55854bed5213/src/main/kotlin/com/inspectpro/profile/domain/Profile.kt#L47
### Asumptions
- The endpoint structure will be:
  - Controller : with the handler and response/request data class. It's easy to maintain https://github.com/samuel-mr/inspectpro-demo/blob/a1fe2319ee53a82953c062090bbd48f650172e02/src/main/kotlin/com/inspectpro/credential/api/GetCredentialByIdController.kt#L51
  - Pattern Matching: used to return workflow/expected information across layers. More code, but easy to follow: https://github.com/samuel-mr/inspectpro-demo/blob/a1fe2319ee53a82953c062090bbd48f650172e02/src/main/kotlin/com/inspectpro/credential/api/GetCredentialByIdController.kt#L44
  
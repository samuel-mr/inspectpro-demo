plugins {
    kotlin("jvm") version "2.2.21"
    kotlin("plugin.spring") version "2.2.21"
    kotlin("plugin.jpa") version "2.2.21" // for table entity to flyway r2dbc
    id("org.springframework.boot") version "4.0.5"
    id("io.spring.dependency-management") version "1.1.7"
}

group = "com.inspectpro"
version = "0.0.1-SNAPSHOT"
description = "InspectPro"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-data-r2dbc")
    implementation("org.springframework.boot:spring-boot-starter-webclient")
    implementation("org.springframework.boot:spring-boot-starter-webflux")
    implementation("io.projectreactor.kotlin:reactor-kotlin-extensions")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-reactor")
    implementation("org.springframework:spring-jdbc")
    implementation("tools.jackson.module:jackson-module-kotlin")
    runtimeOnly("org.postgresql:postgresql")
    runtimeOnly("org.postgresql:r2dbc-postgresql")
    testImplementation("org.springframework.boot:spring-boot-starter-data-r2dbc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webclient-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webflux-test")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    // Flyway (without test)
    compileOnly("org.springframework.boot:spring-boot-starter-flyway")
    compileOnly("org.flywaydb:flyway-database-postgresql")
        // Compile-only JPA & Flyway for IDE schema generation (completely ignored at runtime, pure R2DBC stack)
    compileOnly("org.springframework.boot:spring-boot-starter-data-jpa")

    // Docker
    developmentOnly("org.springframework.boot:spring-boot-docker-compose")

    // UUID v7
    implementation("com.github.f4b6a3:uuid-creator:6.1.0")

    // Kotest – BehaviorSpec runner + assertions
    testImplementation("io.kotest:kotest-runner-junit5:6.1.9")
    testImplementation("io.kotest:kotest-assertions-core:6.1.9")
    // MockK – standalone mock library (springmockk wraps it for @MockkBean)
    testImplementation("io.mockk:mockk:1.14.2")
    testImplementation("com.ninja-squad:springmockk:5.0.1")

    // Swagger / OpenAPI
    implementation("org.springdoc:springdoc-openapi-starter-webflux-ui:3.0.2")
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict", "-Xannotation-default-target=param-property")
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
    // To allow byte-buddy-agent from Mockito without warnings
    jvmArgs("-XX:+EnableDynamicAgentLoading")
    // To suppress VM's Class Data Sharing (CDS) warnings because the optimization is disabled
    jvmArgs("-Xshare:off")
}

package com.inspectpro

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling
class InspectProApplication

fun main(args: Array<String>) {
    runApplication<InspectProApplication>(*args)
}

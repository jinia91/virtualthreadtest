package com.test.virtual_thread_test

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class VirtualThreadTestApplication

fun main(args: Array<String>) {
	runApplication<VirtualThreadTestApplication>(*args)
}

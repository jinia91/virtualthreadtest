package com.test.virtual_thread_test

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import kotlin.system.measureTimeMillis

@Service
class TestService(
    private val testDataRepository: TestDataRepository
) {
    private val logger = LoggerFactory.getLogger(TestService::class.java)

    data class TestResult(
        val threadName: String,
        val isVirtualThread: Boolean,
        val durationMs: Long,
        val message: String
    )

    fun performHeavyOperation(): TestResult {
        val currentThread = Thread.currentThread()
        val threadName = currentThread.name
        val isVirtual = currentThread.isVirtual

        logger.info("Starting heavy operation on thread: $threadName (virtual: $isVirtual)")

        val duration = measureTimeMillis {
            testDataRepository.heavyOperation()
        }

        logger.info("Completed heavy operation on thread: $threadName in ${duration}ms")

        return TestResult(
            threadName = threadName,
            isVirtualThread = isVirtual,
            durationMs = duration,
            message = "Heavy operation completed successfully"
        )
    }
}

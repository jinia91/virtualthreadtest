package com.test.virtual_thread_test

import org.slf4j.LoggerFactory
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.*

@RestController
@RequestMapping("/api/test")
class TestController(
    private val testService: TestService
) {
    private val logger = LoggerFactory.getLogger(TestController::class.java)

    data class TestResponse(
        val requestId: String,
        val threadName: String,
        val isVirtualThread: Boolean,
        val durationMs: Long,
        val message: String,
        val timestamp: Long = System.currentTimeMillis()
    )

    @GetMapping("/heavy")
    fun performHeavyOperation(): TestResponse {
        val requestId = UUID.randomUUID().toString()
        logger.info("Received request $requestId on thread: ${Thread.currentThread().name}")

        val result = testService.performHeavyOperation()

        return TestResponse(
            requestId = requestId,
            threadName = result.threadName,
            isVirtualThread = result.isVirtualThread,
            durationMs = result.durationMs,
            message = result.message
        )
    }
}

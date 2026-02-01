package com.test.virtual_thread_test

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.Executors
import kotlin.system.measureTimeMillis
import kotlin.test.assertTrue

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class VirtualThreadConcurrencyTest {

    @LocalServerPort
    private var port: Int = 0

    @Test
    fun `test 100 concurrent requests complete in parallel using virtual threads`() {
        val httpClient = HttpClient.newBuilder()
            .executor(Executors.newVirtualThreadPerTaskExecutor())
            .connectTimeout(Duration.ofSeconds(5))
            .build()

        val url = "http://localhost:$port/api/test/heavy"
        println("Testing concurrent requests to: $url")
        println("Expected: ~10-20 seconds for 100 concurrent 10-second operations")
        println("Sequential would take: ~1000 seconds")
        println("-".repeat(80))

        val totalTimeMs = measureTimeMillis {
            val futures = (1..100).map { requestNum ->
                val request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .timeout(Duration.ofSeconds(30))
                    .build()

                httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                    .thenApply { response ->
                        val threadInfo = response.body()
                        println("Request #$requestNum completed - $threadInfo")
                        response
                    }
            }

            // Wait for all requests to complete
            futures.forEach { future ->
                val response = future.join()
                assertTrue(response.statusCode() == 200, "Expected HTTP 200 but got ${response.statusCode()}")
                assertTrue(response.body().contains("Virtual Thread"),
                    "Expected virtual thread but got: ${response.body()}")
            }
        }

        val totalTimeSec = totalTimeMs / 1000.0
        println("-".repeat(80))
        println("RESULTS:")
        println("Total time for 100 concurrent requests: %.2f seconds".format(totalTimeSec))
        println("Average time per request: %.2f seconds".format(totalTimeSec / 100))

        // With virtual threads and proper concurrency, 100 parallel 10-second operations
        // should complete in roughly 10-20 seconds (allowing for overhead and coordination)
        // If they completed sequentially, it would take ~1000 seconds
        assertTrue(
            totalTimeSec < 30,
            "Expected total time < 30 seconds (proving parallelism), but got %.2f seconds. " +
                "This suggests requests are running sequentially, not concurrently."
                    .format(totalTimeSec)
        )

        assertTrue(
            totalTimeSec >= 10,
            "Expected total time >= 10 seconds (the duration of each DB operation), but got %.2f seconds."
                .format(totalTimeSec)
        )

        println("✓ Test PASSED: Virtual threads enabled true parallelism!")
        println("  With only 1 Tomcat thread but virtual threads enabled,")
        println("  100 concurrent 10-second operations completed in %.2f seconds".format(totalTimeSec))
    }
}

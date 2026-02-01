package com.test.virtual_thread_test

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.Executors
import kotlin.system.measureTimeMillis

/**
 * Standalone test runner for concurrency testing.
 *
 * Usage:
 * 1. Start the Spring Boot application (VirtualThreadTestApplication)
 * 2. Run this main function
 * 3. Observe that 100 concurrent 10-second requests complete in ~10-20 seconds
 *
 * This proves Virtual Threads work: with 1 Tomcat thread but Virtual Threads enabled,
 * concurrent blocking operations run in parallel, not sequentially.
 */
fun main(args: Array<String>) {
    val port = args.getOrNull(0)?.toIntOrNull() ?: 8080
    val numRequests = args.getOrNull(1)?.toIntOrNull() ?: 100

    println("=".repeat(80))
    println("VIRTUAL THREAD CONCURRENCY TEST")
    println("=".repeat(80))
    println("Configuration:")
    println("  Server URL: http://localhost:$port/api/test/heavy")
    println("  Number of concurrent requests: $numRequests")
    println("  Expected time: ~10-20 seconds (with virtual threads)")
    println("  Sequential time would be: ~${numRequests * 10} seconds")
    println("=".repeat(80))
    println()

    val httpClient = HttpClient.newBuilder()
        .executor(Executors.newVirtualThreadPerTaskExecutor())
        .connectTimeout(Duration.ofSeconds(5))
        .build()

    val url = "http://localhost:$port/api/test/heavy"

    // Warm-up request
    println("Sending warm-up request...")
    try {
        val warmupRequest = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .GET()
            .timeout(Duration.ofSeconds(30))
            .build()

        val warmupResponse = httpClient.send(warmupRequest, HttpResponse.BodyHandlers.ofString())
        println("Warm-up response: ${warmupResponse.body()}")
        println()
    } catch (e: Exception) {
        println("ERROR: Failed to connect to server at $url")
        println("Make sure the Spring Boot application is running on port $port")
        println("Error: ${e.message}")
        return
    }

    println("Starting $numRequests concurrent requests...")
    println("-".repeat(80))

    var successCount = 0
    var failureCount = 0
    val threadNames = mutableSetOf<String>()

    val totalTimeMs = measureTimeMillis {
        val futures = (1..numRequests).map { requestNum ->
            val request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .timeout(Duration.ofSeconds(30))
                .build()

            httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply { response ->
                    val threadInfo = response.body()

                    synchronized(System.out) {
                        if (response.statusCode() == 200) {
                            successCount++
                            // Extract thread name from response
                            val threadNameMatch = Regex("thread: ([^,}]+)").find(threadInfo)
                            threadNameMatch?.groupValues?.get(1)?.let { threadNames.add(it) }

                            if (requestNum % 10 == 0 || requestNum <= 5 || requestNum > numRequests - 5) {
                                println("Request #$requestNum completed - $threadInfo")
                            }
                        } else {
                            failureCount++
                            println("Request #$requestNum FAILED - Status: ${response.statusCode()}")
                        }
                    }
                    response
                }
                .exceptionally { ex ->
                    synchronized(System.out) {
                        failureCount++
                        println("Request #$requestNum ERROR - ${ex.message}")
                    }
                    null
                }
        }

        // Wait for all requests to complete
        futures.forEach { it?.join() }
    }

    val totalTimeSec = totalTimeMs / 1000.0

    println("-".repeat(80))
    println()
    println("=".repeat(80))
    println("RESULTS")
    println("=".repeat(80))
    println("Total requests: $numRequests")
    println("Successful: $successCount")
    println("Failed: $failureCount")
    println("Unique thread names: ${threadNames.size}")
    println("Thread names sample: ${threadNames.take(5)}")
    println()
    println("Total time: %.2f seconds".format(totalTimeSec))
    println("Average time per request: %.2f seconds".format(totalTimeSec / numRequests))
    println("Requests per second: %.2f".format(numRequests / totalTimeSec))
    println()

    val isParallel = totalTimeSec < 30
    val isSequential = totalTimeSec > (numRequests * 9)

    when {
        isParallel -> {
            println("✓ SUCCESS: Virtual threads are working!")
            println("  $numRequests concurrent 10-second operations completed in %.2f seconds".format(totalTimeSec))
            println("  This proves true parallelism with virtual threads.")
        }
        isSequential -> {
            println("✗ FAILURE: Requests appear to be running sequentially!")
            println("  $numRequests 10-second operations took %.2f seconds".format(totalTimeSec))
            println("  Expected ~10-20 seconds with virtual threads.")
            println("  Check that virtual threads are enabled in application.yml")
        }
        else -> {
            println("⚠ UNCLEAR: Results are ambiguous")
            println("  Total time: %.2f seconds".format(totalTimeSec))
            println("  Expected: 10-20 seconds for parallel execution")
            println("  Expected: ~${numRequests * 10} seconds for sequential execution")
        }
    }
    println("=".repeat(80))
}

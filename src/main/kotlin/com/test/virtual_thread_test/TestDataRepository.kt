package com.test.virtual_thread_test

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface TestDataRepository : JpaRepository<TestData, Long> {

    @Query(value = "SELECT SLEEP(10)", nativeQuery = true)
    fun heavyOperation(): Int
}

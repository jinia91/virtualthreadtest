package com.test.virtual_thread_test

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "test_data")
data class TestData(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(nullable = false)
    val data: String,

    @Column(nullable = false)
    val createdAt: LocalDateTime = LocalDateTime.now()
)

package com.example.investtrack.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "investments")
data class InvestmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String,
    val principal: Double,
    val expectedRate: Double,
    val maturityDateMillis: Long?,
    val payoutCycleDays: Int
)

@Entity(
    tableName = "credit_events",
    indices = [Index(value = ["dedupKey"], unique = true)]
)
data class CreditEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val amount: Double,
    val accountTail: String?,
    val referenceId: String?,
    val sourcePackage: String,
    val rawText: String,
    val timestampMillis: Long,
    val dedupKey: String
)

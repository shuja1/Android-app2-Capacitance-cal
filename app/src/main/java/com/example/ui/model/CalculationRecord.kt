package com.example.ui.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class CalculationRecord(
    val id: String = UUID.randomUUID().toString(),
    val type: CalculatorType,
    val modeLabel: String,
    val primaryValue: String,
    val primaryUnit: String,
    val inputsSummary: String,
    val detailsSummary: String,
    val timestampMillis: Long = System.currentTimeMillis(),
) {
    val formattedTime: String
        get() = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestampMillis))

    fun toShareText(): String = buildString {
        appendLine("Elemensys VoltLab Cal — ${type.title} ($modeLabel)")
        appendLine("Result: $primaryValue $primaryUnit")
        appendLine("Inputs: $inputsSummary")
        if (detailsSummary.isNotBlank()) {
            appendLine("Details: $detailsSummary")
        }
    }
}

package com.zeropay.app.domain

// Ignore every legacy preference, including automation enabled on an older build.
enum class OperationMode { MANUAL }
fun parseOperationMode(value: String?): OperationMode = OperationMode.MANUAL

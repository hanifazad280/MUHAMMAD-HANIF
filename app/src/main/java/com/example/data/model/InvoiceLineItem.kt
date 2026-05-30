package com.example.data.model

import java.util.UUID

data class InvoiceLineItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val unitPrice: Double,
    val quantity: Int,
    val unit: String = "pcs"
) {
    val total: Double get() = unitPrice * quantity
}

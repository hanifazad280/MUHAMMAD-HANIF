package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Entity(tableName = "invoices")
data class Invoice(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val invoiceNumber: String,
    val isQuotation: Boolean = false, // true = Quotation, false = Invoice
    val date: Long = System.currentTimeMillis(),
    val dueDate: Long = System.currentTimeMillis() + (7 * 24 * 60 * 60 * 1000L), // Default 7 days
    val clientId: Int = 0,
    
    // Client snapshot (for historical accuracy)
    val clientName: String = "",
    val clientPhone: String = "",
    val clientEmail: String = "",
    val clientAddress: String = "",
    val clientCompany: String = "",
    
    // List of invoice row details stored as JSON
    val items: List<InvoiceLineItem> = emptyList(),
    
    val taxPercentage: Double = 0.0,
    val discountAmount: Double = 0.0,
    val isPaid: Boolean = false,
    val notes: String = ""
) {
    // Calculated Properties
    val subtotal: Double get() = items.sumOf { it.total }
    val taxAmount: Double get() = subtotal * (taxPercentage / 100.0)
    val grandTotal: Double get() = (subtotal + taxAmount - discountAmount).coerceAtLeast(0.0)
    
    val statusLabel: String
        get() = if (isQuotation) {
            "Quotation"
        } else {
            if (isPaid) "Paid" else "Unpaid"
        }
}

class InvoiceTypeConverters {
    @TypeConverter
    fun fromLineItemsList(value: List<InvoiceLineItem>): String {
        val array = JSONArray()
        for (item in value) {
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("name", item.name)
            obj.put("unitPrice", item.unitPrice)
            obj.put("quantity", item.quantity)
            obj.put("unit", item.unit)
            array.put(obj)
        }
        return array.toString()
    }

    @TypeConverter
    fun toLineItemsList(value: String): List<InvoiceLineItem> {
        if (value.isBlank()) return emptyList()
        val list = mutableListOf<InvoiceLineItem>()
        try {
            val array = JSONArray(value)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    InvoiceLineItem(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        name = obj.getString("name"),
                        unitPrice = obj.getDouble("unitPrice"),
                        quantity = obj.getInt("quantity"),
                        unit = obj.optString("unit", "pcs")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }
}

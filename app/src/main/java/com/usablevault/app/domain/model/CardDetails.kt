package com.usablevault.app.domain.model

import java.io.Serializable

data class CardDetails(
    val cardHolder: String = "",
    val cardNumber: String = "",
    val expiryDate: String = "",
    val cvv: String = "",
    val cardType: String = "Visa"
) : Serializable

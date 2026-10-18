package com.usablevault.app.domain.model

import java.io.Serializable

data class PasskeyDetails(
    val rpId: String = "",
    val userHandle: String = "",
    val aaguid: String = "",
    val credentialId: String = "",
    val createdAt: Long = System.currentTimeMillis()
) : Serializable

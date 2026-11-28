package com.usablevault.app.data.local.db

import com.usablevault.app.domain.model.CardDetails
import com.usablevault.app.domain.model.PasskeyDetails
import com.usablevault.app.domain.model.PasswordStrength
import com.usablevault.app.domain.model.VaultCategory
import com.usablevault.app.domain.model.VaultCredentialType
import com.usablevault.app.domain.model.VaultFolder
import com.usablevault.app.domain.model.VaultItem

private fun escapeJson(value: String): String {
    return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r")
}

private fun unescapeJson(value: String): String {
    return value.replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", "\n").replace("\\r", "\r")
}

private fun extractJsonString(json: String, key: String): String? {
    val pattern = Regex(""""$key"\s*:\s*"((?:[^"\\]|\\.)*)"""")
    val match = pattern.find(json) ?: return null
    return unescapeJson(match.groupValues[1])
}

private fun extractJsonLong(json: String, key: String): Long? {
    val pattern = Regex(""""$key"\s*:\s*(-?\d+)""")
    val match = pattern.find(json) ?: return null
    return match.groupValues[1].toLongOrNull()
}

fun CardDetails.toJson(): String {
    return """{"cardHolder":"${escapeJson(cardHolder)}","cardNumber":"${escapeJson(cardNumber)}","expiryDate":"${escapeJson(expiryDate)}","cvv":"${escapeJson(cvv)}","cardType":"${escapeJson(cardType)}"}"""
}

fun parseCardDetails(jsonStr: String?): CardDetails? {
    if (jsonStr.isNullOrBlank()) return null
    val holder = extractJsonString(jsonStr, "cardHolder") ?: return null
    val number = extractJsonString(jsonStr, "cardNumber") ?: ""
    val expiry = extractJsonString(jsonStr, "expiryDate") ?: ""
    val cvv = extractJsonString(jsonStr, "cvv") ?: ""
    val type = extractJsonString(jsonStr, "cardType") ?: "Visa"
    return CardDetails(
        cardHolder = holder,
        cardNumber = number,
        expiryDate = expiry,
        cvv = cvv,
        cardType = type
    )
}

fun PasskeyDetails.toJson(): String {
    return """{"rpId":"${escapeJson(rpId)}","userHandle":"${escapeJson(userHandle)}","aaguid":"${escapeJson(aaguid)}","credentialId":"${escapeJson(credentialId)}","createdAt":$createdAt}"""
}

fun parsePasskeyDetails(jsonStr: String?): PasskeyDetails? {
    if (jsonStr.isNullOrBlank()) return null
    val rpId = extractJsonString(jsonStr, "rpId") ?: return null
    val userHandle = extractJsonString(jsonStr, "userHandle") ?: ""
    val aaguid = extractJsonString(jsonStr, "aaguid") ?: ""
    val credentialId = extractJsonString(jsonStr, "credentialId") ?: ""
    val createdAt = extractJsonLong(jsonStr, "createdAt") ?: System.currentTimeMillis()
    return PasskeyDetails(
        rpId = rpId,
        userHandle = userHandle,
        aaguid = aaguid,
        credentialId = credentialId,
        createdAt = createdAt
    )
}

fun VaultItem.toEntity(): VaultItemEntity {
    return VaultItemEntity(
        id = id,
        title = title,
        domain = domain,
        username = username,
        encryptedPassword = encryptedPassword,
        category = category.name,
        folder = folder.name,
        strengthRating = strengthRating.name,
        lastRotated = lastRotated,
        isFavorite = isFavorite,
        notes = notes,
        previousPassword = previousPassword,
        cardDetailsJson = cardDetails?.toJson(),
        passkeyDetailsJson = passkeyDetails?.toJson(),
        totpSecret = totpSecret,
        isExposedInBreach = isExposedInBreach,
        isReused = isReused,
        credentialType = credentialType.name,
        hostOrIp = hostOrIp,
        port = port,
        protocol = protocol
    )
}

fun VaultItemEntity.toDomain(): VaultItem {
    return VaultItem(
        id = id,
        title = title,
        domain = domain,
        username = username,
        encryptedPassword = encryptedPassword,
        clearPassword = "",
        category = runCatching { VaultCategory.valueOf(category) }.getOrDefault(VaultCategory.LOGINS),
        folder = runCatching { VaultFolder.valueOf(folder) }.getOrDefault(VaultFolder.PERSONAL),
        strengthRating = runCatching { PasswordStrength.valueOf(strengthRating) }.getOrDefault(PasswordStrength.VERY_WEAK),
        lastRotated = lastRotated,
        isFavorite = isFavorite,
        notes = notes,
        previousPassword = previousPassword,
        cardDetails = parseCardDetails(cardDetailsJson),
        passkeyDetails = parsePasskeyDetails(passkeyDetailsJson),
        totpSecret = totpSecret,
        isExposedInBreach = isExposedInBreach,
        isReused = isReused,
        credentialType = runCatching { VaultCredentialType.valueOf(credentialType) }.getOrDefault(VaultCredentialType.LOGIN),
        hostOrIp = hostOrIp,
        port = port,
        protocol = protocol
    )
}

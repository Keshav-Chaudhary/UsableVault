package com.usablevault.app.domain.model

data class SecurityAuditReport(
    val overallScore: Int = 100,
    val totalCount: Int = 0,
    val strongCount: Int = 0,
    val weakCount: Int = 0,
    val reusedCount: Int = 0,
    val exposedCount: Int = 0,
    val olderCount: Int = 0,
    val weakItems: List<VaultItem> = emptyList(),
    val reusedItems: List<VaultItem> = emptyList(),
    val exposedItems: List<VaultItem> = emptyList(),
    val olderItems: List<VaultItem> = emptyList()
) {
    companion object {
        fun calculate(items: List<VaultItem>): SecurityAuditReport {
            val loginItems = items.filter { it.category == VaultCategory.LOGINS }
            if (loginItems.isEmpty()) {
                return SecurityAuditReport()
            }

            val passwordCounts = loginItems
                .map { it.clearPassword }
                .filter { it.isNotBlank() }
                .groupingBy { it }
                .eachCount()

            val reusedPasswords = passwordCounts.filter { it.value > 1 }.keys

            val weakList = mutableListOf<VaultItem>()
            val reusedList = mutableListOf<VaultItem>()
            val exposedList = mutableListOf<VaultItem>()
            val olderList = mutableListOf<VaultItem>()

            var strongCount = 0
            val ninetyDaysMs = 90L * 24 * 3600 * 1000

            for (item in loginItems) {
                val isWeak = item.strengthRating == PasswordStrength.VERY_WEAK || item.strengthRating == PasswordStrength.WEAK
                val isReused = item.isReused || (item.clearPassword.isNotBlank() && reusedPasswords.contains(item.clearPassword))
                val isExposed = item.isExposedInBreach
                val isOlder = (System.currentTimeMillis() - item.lastRotated) > ninetyDaysMs

                if (isWeak) weakList.add(item.copy(isReused = isReused))
                if (isReused) reusedList.add(item.copy(isReused = true))
                if (isExposed) exposedList.add(item)
                if (isOlder) olderList.add(item)

                if (!isWeak && !isReused && !isExposed) {
                    strongCount++
                }
            }

            val total = loginItems.size
            val weakPenalty = (weakList.size.toDouble() / total) * 35
            val reusedPenalty = (reusedList.size.toDouble() / total) * 35
            val exposedPenalty = (exposedList.size.toDouble() / total) * 30

            val score = (100 - (weakPenalty + reusedPenalty + exposedPenalty)).toInt().coerceIn(0, 100)

            return SecurityAuditReport(
                overallScore = score,
                totalCount = total,
                strongCount = strongCount,
                weakCount = weakList.size,
                reusedCount = reusedList.size,
                exposedCount = exposedList.size,
                olderCount = olderList.size,
                weakItems = weakList,
                reusedItems = reusedList,
                exposedItems = exposedList,
                olderItems = olderList
            )
        }
    }
}

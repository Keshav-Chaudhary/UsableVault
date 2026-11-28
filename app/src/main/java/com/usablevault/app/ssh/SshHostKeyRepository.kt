package com.usablevault.app.ssh

import com.usablevault.app.data.VaultRepositoryImpl
import com.usablevault.app.data.local.db.SshHostKeyEntity
import com.usablevault.app.data.local.db.VaultDao
import java.util.UUID

interface SshHostKeyRepository {
    suspend fun getHostKey(vmId: String, host: String): SshHostKeyInfo?
    suspend fun saveHostKey(hostKeyInfo: SshHostKeyInfo)
    suspend fun deleteHostKey(vmId: String, host: String)
}

class SshHostKeyRepositoryImpl(
    private val daoProvider: () -> VaultDao? = { VaultRepositoryImpl.instance.vaultDao }
) : SshHostKeyRepository {

    private val inMemoryFallback = mutableMapOf<Pair<String, String>, SshHostKeyInfo>()

    override suspend fun getHostKey(vmId: String, host: String): SshHostKeyInfo? {
        val dao = daoProvider()
        if (dao != null) {
            val entity = dao.getHostKey(vmId, host)
            if (entity != null) {
                return SshHostKeyInfo(
                    vmId = entity.vmId,
                    host = entity.host,
                    fingerprintSha256 = entity.fingerprintSha256,
                    keyType = entity.keyType
                )
            }
        }
        return inMemoryFallback[Pair(vmId, host)]
    }

    override suspend fun saveHostKey(hostKeyInfo: SshHostKeyInfo) {
        val dao = daoProvider()
        if (dao != null) {
            val entity = SshHostKeyEntity(
                id = UUID.randomUUID().toString(),
                vmId = hostKeyInfo.vmId,
                host = hostKeyInfo.host,
                fingerprintSha256 = hostKeyInfo.fingerprintSha256,
                keyType = hostKeyInfo.keyType,
                trustedAt = System.currentTimeMillis()
            )
            dao.insertHostKey(entity)
        }
        inMemoryFallback[Pair(hostKeyInfo.vmId, hostKeyInfo.host)] = hostKeyInfo
    }

    override suspend fun deleteHostKey(vmId: String, host: String) {
        val dao = daoProvider()
        if (dao != null) {
            dao.deleteHostKey(vmId, host)
        }
        inMemoryFallback.remove(Pair(vmId, host))
    }
}

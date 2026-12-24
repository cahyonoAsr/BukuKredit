package com.bukukredit.bukukredit.data.local

import android.content.Context
import com.bukukredit.bukukredit.data.model.CreditContract
import com.bukukredit.bukukredit.data.model.CreditStatus
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Local archive for old PAID_OFF contracts so active Firestore collections stay compact
 * within the Firebase Spark 1 GiB storage and 50K/day read limits.
 */
object PaidOffContractArchiver {
    const val DEFAULT_ARCHIVE_AGE_DAYS: Long = 90L
    private const val DAY_MS: Long = 24L * 60L * 60L * 1000L

    data class ArchiveResult(
        val activeContracts: List<CreditContract>,
        val newlyArchivedContracts: List<CreditContract>,
        val totalArchivedCount: Int
    )

    private fun archiveFile(context: Context, workspaceId: String): File {
        val safeId = workspaceId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }
        val dir = File(context.filesDir, "archives/$safeId").apply { mkdirs() }
        return File(dir, "paid_off_contracts.json")
    }

    fun loadArchived(context: Context, workspaceId: String): List<CreditContract> {
        val file = archiveFile(context, workspaceId)
        if (!file.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(file.readText())
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        CreditContract(
                            id = obj.optString("id"),
                            customerId = obj.optString("customerId"),
                            customerName = obj.optString("customerName"),
                            remainingBalance = obj.optLong("remainingBalance", 0L),
                            startDateMillis = obj.optLong("startDateMillis", 0L),
                            nextDueDateMillis = obj.optLong("nextDueDateMillis", 0L),
                            status = obj.optString("status", CreditStatus.PAID_OFF.name)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun isEligibleForArchive(
        credit: CreditContract,
        nowMillis: Long = System.currentTimeMillis(),
        minAgeDays: Long = DEFAULT_ARCHIVE_AGE_DAYS
    ): Boolean {
        val isPaidOff = credit.statusEnum() == CreditStatus.PAID_OFF || credit.remainingBalance <= 0L
        if (!isPaidOff) return false
        val referenceTime = maxOf(credit.nextDueDateMillis, credit.startDateMillis)
        if (referenceTime <= 0L) return false
        return (nowMillis - referenceTime) >= (minAgeDays.coerceAtLeast(1L) * DAY_MS)
    }

    fun archiveOldPaidOff(
        context: Context,
        workspaceId: String,
        contracts: List<CreditContract>,
        nowMillis: Long = System.currentTimeMillis(),
        minAgeDays: Long = DEFAULT_ARCHIVE_AGE_DAYS
    ): ArchiveResult {
        val (toArchive, active) = contracts.partition {
            isEligibleForArchive(it, nowMillis, minAgeDays)
        }
        if (toArchive.isEmpty()) {
            return ArchiveResult(
                activeContracts = contracts,
                newlyArchivedContracts = emptyList(),
                totalArchivedCount = loadArchived(context, workspaceId).size
            )
        }

        val existing = loadArchived(context, workspaceId)
        val mergedById = LinkedHashMap<String, CreditContract>()
        existing.forEach { if (it.id.isNotBlank()) mergedById[it.id] = it }
        toArchive.forEach { if (it.id.isNotBlank()) mergedById[it.id] = it }

        val array = JSONArray()
        mergedById.values.forEach { c ->
            array.put(
                JSONObject()
                    .put("id", c.id)
                    .put("customerId", c.customerId)
                    .put("customerName", c.customerName)
                    .put("remainingBalance", c.remainingBalance)
                    .put("startDateMillis", c.startDateMillis)
                    .put("nextDueDateMillis", c.nextDueDateMillis)
                    .put("status", c.status)
            )
        }
        archiveFile(context, workspaceId).writeText(array.toString())

        return ArchiveResult(
            activeContracts = active,
            newlyArchivedContracts = toArchive,
            totalArchivedCount = mergedById.size
        )
    }
}

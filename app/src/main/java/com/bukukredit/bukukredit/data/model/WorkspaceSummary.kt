package com.bukukredit.bukukredit.data.model

/**
 * Compact per-workspace summary stored as a single document (`users/{uid}/storeConfig/summary`)
 * so dashboards can read aggregate totals in 1 Firestore read instead of scanning entire collections.
 */
data class WorkspaceSummary(
    val workspaceId: String = "",
    val totalCustomers: Int = 0,
    val activeContracts: Int = 0,
    val paidOffContracts: Int = 0,
    val overdueContracts: Int = 0,
    val totalReceivable: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "workspaceId" to workspaceId,
        "totalCustomers" to totalCustomers,
        "activeContracts" to activeContracts,
        "paidOffContracts" to paidOffContracts,
        "overdueContracts" to overdueContracts,
        "totalReceivable" to totalReceivable,
        "updatedAtMillis" to updatedAtMillis
    )

    companion object {
        fun compute(
            workspaceId: String,
            customers: List<Customer>,
            credits: List<CreditContract>,
            nowMillis: Long = System.currentTimeMillis()
        ): WorkspaceSummary {
            var activeCount = 0
            var paidOffCount = 0
            var overdueCount = 0
            var totalReceivable = 0L

            for (credit in credits) {
                val isPaidOff = credit.statusEnum() == CreditStatus.PAID_OFF || credit.remainingBalance <= 0L
                if (isPaidOff) {
                    paidOffCount++
                } else {
                    activeCount++
                    totalReceivable += credit.remainingBalance.coerceAtLeast(0L)
                    if (credit.nextDueDateMillis in 1 until nowMillis) {
                        overdueCount++
                    }
                }
            }

            return WorkspaceSummary(
                workspaceId = workspaceId,
                totalCustomers = customers.size,
                activeContracts = activeCount,
                paidOffContracts = paidOffCount,
                overdueContracts = overdueCount,
                totalReceivable = totalReceivable,
                updatedAtMillis = nowMillis
            )
        }
    }
}

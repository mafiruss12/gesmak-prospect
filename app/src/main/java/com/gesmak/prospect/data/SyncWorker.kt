package com.gesmak.prospect.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import org.json.JSONObject

class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val store = SessionStore(applicationContext)
        val session = store.loadSession() ?: return Result.success()
        val pending = store.loadPending()
        if (pending.isEmpty()) return Result.success()

        val auth = SupabaseAuth()
        var token = session.accessToken
        val refreshed = auth.refreshSession(session.refreshToken)
        if (refreshed.ok && refreshed.session != null) {
            token = refreshed.session.accessToken
            store.saveSession(refreshed.session)
        }

        val api = SupabaseProspectApi()
        val remaining = mutableListOf<PendingSyncAction>()
        for (item in pending) {
            val ok = runCatching {
                val obj = JSONObject(item.payloadJson)
                when (item.kind) {
                    "upsert_lead" -> api.upsertLead(token, SessionStore.jsonToLead(obj))
                    "add_visit" -> api.createVisit(token, SessionStore.jsonToVisit(obj))
                    "submit_payment" -> api.submitPayment(token, SessionStore.jsonToPayment(obj))
                    "add_ticket" -> api.createTicket(token, SessionStore.jsonToTicket(obj))
                    else -> Unit
                }
            }.isSuccess
            if (!ok) {
                remaining.add(item.copy(attempts = item.attempts + 1))
            }
        }
        store.savePending(remaining)
        if (remaining.isEmpty()) {
            store.saveLastSync(System.currentTimeMillis())
            return Result.success()
        }
        return Result.retry()
    }
}

package com.gesmak.prospect.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.prospectDataStore by preferencesDataStore("gesmak_prospect_store")

class SessionStore(private val context: Context) {
    private val keyAccess = stringPreferencesKey("access_token")
    private val keyRefresh = stringPreferencesKey("refresh_token")
    private val keyEmail = stringPreferencesKey("email")
    private val keyUserId = stringPreferencesKey("user_id")
    private val keyAgent = stringPreferencesKey("agent_json")
    private val keyLeads = stringPreferencesKey("leads_json")
    private val keyVisits = stringPreferencesKey("visits_json")
    private val keyPayments = stringPreferencesKey("payments_json")
    private val keyCommissions = stringPreferencesKey("commissions_json")
    private val keyTickets = stringPreferencesKey("tickets_json")
    private val keyAllAgents = stringPreferencesKey("all_agents_json")
    private val keyPending = stringPreferencesKey("pending_sync_json")
    private val keyLastSync = longPreferencesKey("last_sync_ms")

    suspend fun saveSession(s: SessionData?) {
        context.prospectDataStore.edit { p ->
            if (s == null) {
                p.remove(keyAccess)
                p.remove(keyRefresh)
                p.remove(keyEmail)
                p.remove(keyUserId)
                p.remove(keyAgent)
            } else {
                p[keyAccess] = s.accessToken
                p[keyRefresh] = s.refreshToken
                p[keyEmail] = s.email
                p[keyUserId] = s.userId
            }
        }
    }

    suspend fun loadSession(): SessionData? {
        return context.prospectDataStore.data.map { p ->
            val a = p[keyAccess].orEmpty()
            val uid = p[keyUserId].orEmpty()
            if (a.isBlank() || uid.isBlank()) null
            else SessionData(
                accessToken = a,
                refreshToken = p[keyRefresh].orEmpty(),
                email = p[keyEmail].orEmpty(),
                userId = uid,
            )
        }.first()
    }

    suspend fun saveLastSync(ms: Long) {
        context.prospectDataStore.edit { it[keyLastSync] = ms }
    }

    suspend fun loadLastSync(): Long =
        context.prospectDataStore.data.map { it[keyLastSync] ?: 0L }.first()

    suspend fun saveAgent(agent: ProspectAgent?) {
        context.prospectDataStore.edit { p ->
            if (agent == null) p.remove(keyAgent)
            else p[keyAgent] = agentToJson(agent).toString()
        }
    }

    suspend fun loadAgent(): ProspectAgent? {
        val raw = context.prospectDataStore.data.map { it[keyAgent].orEmpty() }.first()
        if (raw.isBlank()) return null
        return runCatching { jsonToAgent(JSONObject(raw)) }.getOrNull()
    }

    suspend fun saveAllData(
        leads: List<ProspectLead>,
        visits: List<ProspectVisit>,
        payments: List<ProspectPayment>,
        commissions: List<ProspectCommission>,
        tickets: List<ProspectTicket>,
        agents: List<ProspectAgent>,
    ) {
        context.prospectDataStore.edit { p ->
            p[keyLeads] = JSONArray().apply { leads.forEach { put(leadToJson(it)) } }.toString()
            p[keyVisits] = JSONArray().apply { visits.forEach { put(visitToJson(it)) } }.toString()
            p[keyPayments] = JSONArray().apply { payments.forEach { put(paymentToJson(it)) } }.toString()
            p[keyCommissions] = JSONArray().apply { commissions.forEach { put(commissionToJson(it)) } }.toString()
            p[keyTickets] = JSONArray().apply { tickets.forEach { put(ticketToJson(it)) } }.toString()
            p[keyAllAgents] = JSONArray().apply { agents.forEach { put(agentToJson(it)) } }.toString()
        }
    }

    suspend fun loadLeads(): List<ProspectLead> = loadList(keyLeads) { jsonToLead(it) }
    suspend fun loadVisits(): List<ProspectVisit> = loadList(keyVisits) { jsonToVisit(it) }
    suspend fun loadPayments(): List<ProspectPayment> = loadList(keyPayments) { jsonToPayment(it) }
    suspend fun loadCommissions(): List<ProspectCommission> = loadList(keyCommissions) { jsonToCommission(it) }
    suspend fun loadTickets(): List<ProspectTicket> = loadList(keyTickets) { jsonToTicket(it) }
    suspend fun loadAllAgents(): List<ProspectAgent> = loadList(keyAllAgents) { jsonToAgent(it) }

    suspend fun enqueuePending(action: PendingSyncAction) {
        val current = loadPending().toMutableList()
        current.removeAll { it.localId == action.localId && it.kind == action.kind }
        current.add(action)
        savePending(current)
    }

    suspend fun savePending(items: List<PendingSyncAction>) {
        context.prospectDataStore.edit { p ->
            val arr = JSONArray()
            items.forEach {
                arr.put(
                    JSONObject()
                        .put("local_id", it.localId)
                        .put("kind", it.kind)
                        .put("payload_json", it.payloadJson)
                        .put("created_at_ms", it.createdAtMs)
                        .put("attempts", it.attempts)
                        .put("last_error", it.lastError ?: ""),
                )
            }
            p[keyPending] = arr.toString()
        }
    }

    suspend fun loadPending(): List<PendingSyncAction> {
        val raw = context.prospectDataStore.data.map { it[keyPending].orEmpty() }.first()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PendingSyncAction(
                    localId = o.optString("local_id"),
                    kind = o.optString("kind"),
                    payloadJson = o.optString("payload_json"),
                    createdAtMs = o.optLong("created_at_ms"),
                    attempts = o.optInt("attempts"),
                    lastError = o.optString("last_error").takeIf { it.isNotBlank() },
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun <T> loadList(key: androidx.datastore.preferences.core.Preferences.Key<String>, mapper: (JSONObject) -> T): List<T> {
        val raw = context.prospectDataStore.data.map { it[key].orEmpty() }.first()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { mapper(arr.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }

    companion object {
        fun agentToJson(a: ProspectAgent) = JSONObject()
            .put("id", a.id)
            .put("user_id", a.userId)
            .put("full_name", a.fullName)
            .put("phone", a.phone)
            .put("whatsapp", a.whatsapp)
            .put("wave_phone", a.wavePhone)
            .put("zone_commune", a.zoneCommune)
            .put("role", a.role)
            .put("status", a.status)
            .put("monthly_target", a.monthlyTarget)
            .put("contract_accepted_at", a.contractAcceptedAt)

        fun jsonToAgent(o: JSONObject) = ProspectAgent(
            id = o.optString("id"),
            userId = o.optString("user_id"),
            fullName = o.optString("full_name"),
            phone = o.optString("phone"),
            whatsapp = o.optString("whatsapp"),
            wavePhone = o.optString("wave_phone"),
            zoneCommune = o.optString("zone_commune", "Abidjan"),
            role = o.optString("role", "commercial"),
            status = o.optString("status", "active"),
            monthlyTarget = o.optInt("monthly_target", 10),
            contractAcceptedAt = o.optString("contract_accepted_at").takeIf { it.isNotBlank() && it != "null" },
        )

        fun leadToJson(l: ProspectLead) = JSONObject()
            .put("id", l.id)
            .put("agent_id", l.agentId)
            .put("created_by_agent_id", l.createdByAgentId)
            .put("establishment_name", l.establishmentName)
            .put("manager_name", l.managerName)
            .put("phone", l.phone)
            .put("normalized_phone", l.normalizedPhone)
            .put("whatsapp", l.whatsapp)
            .put("commune", l.commune)
            .put("quartier", l.quartier)
            .put("landmark", l.landmark)
            .put("latitude", l.latitude)
            .put("longitude", l.longitude)
            .put("photo_url", l.photoUrl)
            .put("business_types", JSONArray(l.businessTypes))
            .put("services_count", l.servicesCount)
            .put("current_tool", l.currentTool)
            .put("estimated_tables", l.estimatedTables)
            .put("estimated_rooms", l.estimatedRooms)
            .put("interest_level", l.interestLevel)
            .put("status", l.status)
            .put("trial_option", l.trialOption)
            .put("trial_starts_at", l.trialStartsAt)
            .put("trial_ends_at", l.trialEndsAt)
            .put("initial_fee_fcfa", l.initialFeeFcfa)
            .put("monthly_fee_fcfa", l.monthlyFeeFcfa)
            .put("commission_fcfa", l.commissionFcfa)
            .put("loyalty_bonus_m3_fcfa", l.loyaltyBonusM3Fcfa)
            .put("contract_signed_at", l.contractSignedAt)
            .put("contract_signature_b64", l.contractSignatureB64)
            .put("checklist_json", l.checklistJson)
            .put("linked_establishment_id", l.linkedEstablishmentId)
            .put("last_action_at", l.lastActionAt)
            .put("expires_at", l.expiresAt)
            .put("notes", l.notes)
            .put("created_at", l.createdAt)
            .put("is_offline_pending", l.isOfflinePending)

        fun jsonToLead(o: JSONObject): ProspectLead {
            val types = mutableListOf<String>()
            val arr = o.optJSONArray("business_types")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotBlank()) types.add(v)
                }
            }
            if (types.isEmpty()) types.add("maquis")
            val chk = o.opt("checklist_json")?.toString()?.takeIf { it != "null" } ?: "{}"
            return ProspectLead(
                id = o.optString("id"),
                agentId = o.optString("agent_id"),
                createdByAgentId = o.optString("created_by_agent_id"),
                establishmentName = o.optString("establishment_name"),
                managerName = o.optString("manager_name"),
                phone = o.optString("phone"),
                normalizedPhone = o.optString("normalized_phone"),
                whatsapp = o.optString("whatsapp"),
                commune = o.optString("commune", "Abidjan"),
                quartier = o.optString("quartier"),
                landmark = o.optString("landmark"),
                latitude = if (o.isNull("latitude")) null else o.optDouble("latitude"),
                longitude = if (o.isNull("longitude")) null else o.optDouble("longitude"),
                photoUrl = o.optString("photo_url").takeIf { it.isNotBlank() && it != "null" },
                businessTypes = types,
                servicesCount = o.optInt("services_count", types.size),
                currentTool = o.optString("current_tool", "cahier"),
                estimatedTables = o.optInt("estimated_tables", 0),
                estimatedRooms = o.optInt("estimated_rooms", 0),
                interestLevel = o.optString("interest_level", "tiede"),
                status = o.optString("status", "a_visiter"),
                trialOption = o.optString("trial_option", "A"),
                trialStartsAt = o.optString("trial_starts_at").takeIf { it.isNotBlank() && it != "null" },
                trialEndsAt = o.optString("trial_ends_at").takeIf { it.isNotBlank() && it != "null" },
                initialFeeFcfa = o.optInt("initial_fee_fcfa", 25000),
                monthlyFeeFcfa = o.optInt("monthly_fee_fcfa", 10000),
                commissionFcfa = o.optInt("commission_fcfa", 5000),
                loyaltyBonusM3Fcfa = o.optInt("loyalty_bonus_m3_fcfa", 2000),
                contractSignedAt = o.optString("contract_signed_at").takeIf { it.isNotBlank() && it != "null" },
                contractSignatureB64 = o.optString("contract_signature_b64").takeIf { it.isNotBlank() && it != "null" },
                checklistJson = chk,
                linkedEstablishmentId = o.optString("linked_establishment_id").takeIf { it.isNotBlank() && it != "null" },
                lastActionAt = o.optString("last_action_at").takeIf { it.isNotBlank() && it != "null" },
                expiresAt = o.optString("expires_at").takeIf { it.isNotBlank() && it != "null" },
                notes = o.optString("notes"),
                createdAt = o.optString("created_at").takeIf { it.isNotBlank() && it != "null" },
                isOfflinePending = o.optBoolean("is_offline_pending", false),
            )
        }

        fun visitToJson(v: ProspectVisit) = JSONObject()
            .put("id", v.id)
            .put("lead_id", v.leadId)
            .put("agent_id", v.agentId)
            .put("visit_type", v.visitType)
            .put("outcome", v.outcome)
            .put("notes", v.notes)
            .put("latitude", v.latitude)
            .put("longitude", v.longitude)
            .put("participants_count", v.participantsCount)
            .put("checklist_done", v.checklistDone)
            .put("visited_at", v.visitedAt)

        fun jsonToVisit(o: JSONObject) = ProspectVisit(
            id = o.optString("id"),
            leadId = o.optString("lead_id"),
            agentId = o.optString("agent_id"),
            visitType = o.optString("visit_type", "prospection"),
            outcome = o.optString("outcome", "realisee"),
            notes = o.optString("notes"),
            latitude = if (o.isNull("latitude")) null else o.optDouble("latitude"),
            longitude = if (o.isNull("longitude")) null else o.optDouble("longitude"),
            participantsCount = o.optInt("participants_count", 1),
            checklistDone = o.optBoolean("checklist_done", false),
            visitedAt = o.optString("visited_at").takeIf { it.isNotBlank() && it != "null" },
        )

        fun paymentToJson(p: ProspectPayment) = JSONObject()
            .put("id", p.id)
            .put("lead_id", p.leadId)
            .put("agent_id", p.agentId)
            .put("payment_kind", p.paymentKind)
            .put("amount_fcfa", p.amountFcfa)
            .put("wave_reference", p.waveReference)
            .put("proof_url", p.proofUrl)
            .put("proof_note", p.proofNote)
            .put("status", p.status)
            .put("submitted_at", p.submittedAt)
            .put("decided_at", p.decidedAt)

        fun jsonToPayment(o: JSONObject) = ProspectPayment(
            id = o.optString("id"),
            leadId = o.optString("lead_id"),
            agentId = o.optString("agent_id"),
            paymentKind = o.optString("payment_kind", "activation"),
            amountFcfa = o.optInt("amount_fcfa", 0),
            waveReference = o.optString("wave_reference"),
            proofUrl = o.optString("proof_url").takeIf { it.isNotBlank() && it != "null" },
            proofNote = o.optString("proof_note").takeIf { it.isNotBlank() && it != "null" },
            status = o.optString("status", "pending"),
            submittedAt = o.optString("submitted_at").takeIf { it.isNotBlank() && it != "null" },
            decidedAt = o.optString("decided_at").takeIf { it.isNotBlank() && it != "null" },
        )

        fun commissionToJson(c: ProspectCommission) = JSONObject()
            .put("id", c.id)
            .put("lead_id", c.leadId)
            .put("agent_id", c.agentId)
            .put("payment_id", c.paymentId)
            .put("kind", c.kind)
            .put("amount_fcfa", c.amountFcfa)
            .put("status", c.status)
            .put("wave_payout_ref", c.wavePayoutRef)
            .put("paid_at", c.paidAt)
            .put("created_at", c.createdAt)

        fun jsonToCommission(o: JSONObject) = ProspectCommission(
            id = o.optString("id"),
            leadId = o.optString("lead_id"),
            agentId = o.optString("agent_id"),
            paymentId = o.optString("payment_id").takeIf { it.isNotBlank() && it != "null" },
            kind = o.optString("kind", "activation"),
            amountFcfa = o.optInt("amount_fcfa", 0),
            status = o.optString("status", "pending_validation"),
            wavePayoutRef = o.optString("wave_payout_ref").takeIf { it.isNotBlank() && it != "null" },
            paidAt = o.optString("paid_at").takeIf { it.isNotBlank() && it != "null" },
            createdAt = o.optString("created_at").takeIf { it.isNotBlank() && it != "null" },
        )

        fun ticketToJson(t: ProspectTicket) = JSONObject()
            .put("id", t.id)
            .put("lead_id", t.leadId)
            .put("agent_id", t.agentId)
            .put("category", t.category)
            .put("priority", t.priority)
            .put("title", t.title)
            .put("description", t.description)
            .put("status", t.status)
            .put("created_at", t.createdAt)

        fun jsonToTicket(o: JSONObject) = ProspectTicket(
            id = o.optString("id"),
            leadId = o.optString("lead_id"),
            agentId = o.optString("agent_id"),
            category = o.optString("category", "support"),
            priority = o.optString("priority", "normale"),
            title = o.optString("title"),
            description = o.optString("description"),
            status = o.optString("status", "open"),
            createdAt = o.optString("created_at").takeIf { it.isNotBlank() && it != "null" },
        )
    }
}

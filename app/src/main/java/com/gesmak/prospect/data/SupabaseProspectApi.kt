package com.gesmak.prospect.data

import com.gesmak.prospect.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class SupabaseProspectApi(
    private val baseUrl: String = BuildConfig.SUPABASE_URL,
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .build()

    private fun restUrl(path: String) = "${baseUrl.trimEnd('/')}/rest/v1/$path"
    private fun rpcUrl(fn: String) = "${baseUrl.trimEnd('/')}/rest/v1/rpc/$fn"

    private fun reqBuilder(url: String, token: String): Request.Builder =
        Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $token")

    fun ensureOrFetchAgent(
        token: String,
        userId: String,
        defaultName: String,
        defaultPhone: String,
    ): ProspectAgent? {
        val list = getArray(token, "prospect_agents?user_id=eq.$userId&select=*&limit=1")
        if (list.length() > 0) {
            return SessionStore.jsonToAgent(list.getJSONObject(0))
        }
        // Vérifier si l'utilisateur est super_admin/admin dans GESMAK members
        val isGesmakAdmin = runCatching {
            val m = getArray(token, "members?user_id=eq.$userId&role=in.(super_admin,admin)&select=id&limit=1")
            m.length() > 0
        }.getOrDefault(false)

        val role = if (isGesmakAdmin) "admin" else "commercial"
        val body = JSONObject()
            .put("user_id", userId)
            .put("full_name", defaultName.ifBlank { "Conseiller GESMAK" })
            .put("phone", defaultPhone.ifBlank { "0000000000" })
            .put("whatsapp", defaultPhone)
            .put("wave_phone", defaultPhone)
            .put("role", role)
            .put("status", "active")
        val req = reqBuilder(restUrl("prospect_agents"), token)
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=representation")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Création profil impossible (${resp.code})")
            val arr = JSONArray(resp.body?.string().orEmpty())
            return if (arr.length() > 0) SessionStore.jsonToAgent(arr.getJSONObject(0)) else null
        }
    }

    fun updateAgentProfile(token: String, agent: ProspectAgent): ProspectAgent {
        val body = JSONObject()
            .put("full_name", agent.fullName)
            .put("phone", agent.phone)
            .put("whatsapp", agent.whatsapp)
            .put("wave_phone", agent.wavePhone)
            .put("zone_commune", agent.zoneCommune)
            .put("contract_accepted_at", agent.contractAcceptedAt)
        val req = reqBuilder(restUrl("prospect_agents?id=eq.${agent.id}"), token)
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=representation")
            .patch(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error(extractErr(resp.body?.string().orEmpty(), resp.code))
            val arr = JSONArray(resp.body?.string().orEmpty())
            return if (arr.length() > 0) SessionStore.jsonToAgent(arr.getJSONObject(0)) else agent
        }
    }

    fun fetchAllAgents(token: String): List<ProspectAgent> {
        val arr = getArray(token, "prospect_agents?select=*&order=full_name.asc")
        return (0 until arr.length()).map { SessionStore.jsonToAgent(arr.getJSONObject(it)) }
    }

    fun fetchLeads(token: String): List<ProspectLead> {
        val arr = getArray(token, "prospect_leads?select=*&order=updated_at.desc&limit=300")
        return (0 until arr.length()).map { SessionStore.jsonToLead(arr.getJSONObject(it)) }
    }

    fun fetchVisits(token: String): List<ProspectVisit> {
        val arr = getArray(token, "prospect_visits?select=*&order=visited_at.desc&limit=300")
        return (0 until arr.length()).map { SessionStore.jsonToVisit(arr.getJSONObject(it)) }
    }

    fun fetchPayments(token: String): List<ProspectPayment> {
        val arr = getArray(token, "prospect_payments?select=*&order=submitted_at.desc&limit=300")
        return (0 until arr.length()).map { SessionStore.jsonToPayment(arr.getJSONObject(it)) }
    }

    fun fetchCommissions(token: String): List<ProspectCommission> {
        val arr = getArray(token, "prospect_commissions?select=*&order=created_at.desc&limit=300")
        return (0 until arr.length()).map { SessionStore.jsonToCommission(arr.getJSONObject(it)) }
    }

    fun fetchTickets(token: String): List<ProspectTicket> {
        val arr = getArray(token, "prospect_tickets?select=*&order=created_at.desc&limit=200")
        return (0 until arr.length()).map { SessionStore.jsonToTicket(arr.getJSONObject(it)) }
    }

    fun upsertLead(token: String, lead: ProspectLead): ProspectLead {
        val body = JSONObject()
            .put("agent_id", lead.agentId)
            .put("created_by_agent_id", lead.createdByAgentId.ifBlank { lead.agentId })
            .put("establishment_name", lead.establishmentName)
            .put("manager_name", lead.managerName)
            .put("phone", lead.phone)
            .put("normalized_phone", lead.normalizedPhone.ifBlank { PythonBridge.normalizeCiPhone(lead.phone) })
            .put("whatsapp", lead.whatsapp.ifBlank { lead.phone })
            .put("commune", lead.commune)
            .put("quartier", lead.quartier)
            .put("landmark", lead.landmark)
            .put("latitude", lead.latitude)
            .put("longitude", lead.longitude)
            .put("photo_url", lead.photoUrl)
            .put("business_types", JSONArray(lead.businessTypes))
            .put("services_count", lead.servicesCount)
            .put("current_tool", lead.currentTool)
            .put("estimated_tables", lead.estimatedTables)
            .put("estimated_rooms", lead.estimatedRooms)
            .put("interest_level", lead.interestLevel)
            .put("status", lead.status)
            .put("trial_option", lead.trialOption)
            .put("initial_fee_fcfa", lead.initialFeeFcfa)
            .put("monthly_fee_fcfa", lead.monthlyFeeFcfa)
            .put("commission_fcfa", lead.commissionFcfa)
            .put("loyalty_bonus_m3_fcfa", lead.loyaltyBonusM3Fcfa)
            .put("contract_signed_at", lead.contractSignedAt)
            .put("contract_signature_b64", lead.contractSignatureB64)
            .put("checklist_json", runCatching { JSONObject(lead.checklistJson) }.getOrElse { JSONObject() })
            .put("notes", lead.notes)
            .put("last_action_at", java.time.Instant.now().toString())

        val isExistingRemote = lead.id.isNotBlank() && !lead.id.startsWith("local-")
        val url = if (isExistingRemote) restUrl("prospect_leads?id=eq.${lead.id}") else restUrl("prospect_leads")
        val builder = reqBuilder(url, token)
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=representation")
        val req = if (isExistingRemote) {
            builder.patch(body.toString().toRequestBody("application/json".toMediaType())).build()
        } else {
            builder.post(body.toString().toRequestBody("application/json".toMediaType())).build()
        }
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error(extractErr(raw, resp.code))
            val arr = JSONArray(raw)
            return if (arr.length() > 0) SessionStore.jsonToLead(arr.getJSONObject(0)) else lead
        }
    }

    fun createVisit(token: String, visit: ProspectVisit): ProspectVisit {
        val body = JSONObject()
            .put("lead_id", visit.leadId)
            .put("agent_id", visit.agentId)
            .put("visit_type", visit.visitType)
            .put("outcome", visit.outcome)
            .put("notes", visit.notes)
            .put("latitude", visit.latitude)
            .put("longitude", visit.longitude)
            .put("participants_count", visit.participantsCount)
            .put("checklist_done", visit.checklistDone)
        val req = reqBuilder(restUrl("prospect_visits"), token)
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=representation")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error(extractErr(raw, resp.code))
            val arr = JSONArray(raw)
            return if (arr.length() > 0) SessionStore.jsonToVisit(arr.getJSONObject(0)) else visit
        }
    }

    fun submitPayment(token: String, pay: ProspectPayment): ProspectPayment {
        val body = JSONObject()
            .put("lead_id", pay.leadId)
            .put("agent_id", pay.agentId)
            .put("payment_kind", pay.paymentKind)
            .put("amount_fcfa", pay.amountFcfa)
            .put("wave_reference", pay.waveReference)
            .put("proof_url", pay.proofUrl)
            .put("proof_note", pay.proofNote)
            .put("status", "pending")
        val req = reqBuilder(restUrl("prospect_payments"), token)
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=representation")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error(extractErr(raw, resp.code))
            val arr = JSONArray(raw)
            return if (arr.length() > 0) SessionStore.jsonToPayment(arr.getJSONObject(0)) else pay
        }
    }

    fun createTicket(token: String, t: ProspectTicket): ProspectTicket {
        val body = JSONObject()
            .put("lead_id", t.leadId)
            .put("agent_id", t.agentId)
            .put("category", t.category)
            .put("priority", t.priority)
            .put("title", t.title)
            .put("description", t.description)
            .put("status", "open")
        val req = reqBuilder(restUrl("prospect_tickets"), token)
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=representation")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error(extractErr(raw, resp.code))
            val arr = JSONArray(raw)
            return if (arr.length() > 0) SessionStore.jsonToTicket(arr.getJSONObject(0)) else t
        }
    }

    fun uploadImageBytes(token: String, bytes: ByteArray, prefix: String = "prospect"): String {
        val path = "$prefix/${System.currentTimeMillis()}-${(100..999).random()}.jpg"
        val url = "${baseUrl.trimEnd('/')}/storage/v1/object/public-vitrine/$path"
        val req = reqBuilder(url, token)
            .addHeader("Content-Type", "image/jpeg")
            .addHeader("x-upsert", "true")
            .post(bytes.toRequestBody("image/jpeg".toMediaType()))
            .build()
        return try {
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    "${baseUrl.trimEnd('/')}/storage/v1/object/public/public-vitrine/$path"
                } else {
                    "data:image/jpeg;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                }
            }
        } catch (_: Exception) {
            "data:image/jpeg;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        }
    }

    // RPC Direction
    fun activateTrial14Days(token: String, leadId: String) {
        callRpc(token, "activate_prospect_trial", JSONObject().put("p_lead_id", leadId))
    }

    fun approvePaymentAndActivate(token: String, paymentId: String, note: String = "") {
        callRpc(
            token,
            "approve_prospect_payment_and_activate",
            JSONObject().put("p_payment_id", paymentId).put("p_note", note.ifBlank { JSONObject.NULL }),
        )
    }

    fun rejectPayment(token: String, paymentId: String, note: String) {
        val body = JSONObject()
            .put("status", "rejected")
            .put("proof_note", note)
            .put("decided_at", java.time.Instant.now().toString())
        val req = reqBuilder(restUrl("prospect_payments?id=eq.$paymentId"), token)
            .addHeader("Content-Type", "application/json")
            .patch(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error(extractErr(resp.body?.string().orEmpty(), resp.code))
        }
    }

    fun payCommission(token: String, commissionId: String, waveRef: String) {
        callRpc(
            token,
            "pay_prospect_commission",
            JSONObject().put("p_commission_id", commissionId).put("p_wave_payout_ref", waveRef),
        )
    }

    fun reassignLead(token: String, leadId: String, newAgentId: String, reason: String) {
        callRpc(
            token,
            "reassign_prospect_lead",
            JSONObject().put("p_lead_id", leadId).put("p_new_agent_id", newAgentId).put("p_reason", reason),
        )
    }

    fun releaseExpiredLeads(token: String): Int {
        val raw = callRpc(token, "release_expired_prospects", JSONObject())
        return raw.trim().toIntOrNull() ?: 0
    }

    private fun callRpc(token: String, fn: String, body: JSONObject): String {
        val req = reqBuilder(rpcUrl(fn), token)
            .addHeader("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error(extractErr(raw, resp.code))
            return raw
        }
    }

    private fun getArray(token: String, query: String): JSONArray {
        val req = reqBuilder(restUrl(query), token).get().build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error(extractErr(raw, resp.code))
            return JSONArray(raw.ifBlank { "[]" })
        }
    }

    private fun extractErr(raw: String, code: Int): String {
        return try {
            val o = JSONObject(raw)
            o.optString("message").ifBlank { o.optString("details") }.ifBlank { "Erreur ($code)" }
        } catch (_: Exception) {
            "Erreur serveur ($code)"
        }
    }
}

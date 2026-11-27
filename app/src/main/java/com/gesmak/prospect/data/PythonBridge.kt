package com.gesmak.prospect.data

import com.chaquo.python.PyObject
import com.chaquo.python.Python
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pont typé Kotlin <-> Python (Chaquopy).
 * Exécute les calculs officiels KEVIN TECH PRO, l'anti-doublon et les exports dans le moteur Python embarqué.
 */
object PythonBridge {
    private fun module(): PyObject = Python.getInstance().getModule("gesmak_prospect_engine")

    fun calculateOffer(
        services: List<String>,
        trialOption: String = "A",
        months: Int = 1,
    ): OfferCalculation {
        val arr = JSONArray(services)
        val raw = module().callAttr("calculate_offer", arr.toString(), trialOption, months).toString()
        val o = JSONObject(raw)
        val sList = mutableListOf<String>()
        val sArr = o.optJSONArray("services")
        if (sArr != null) {
            for (i in 0 until sArr.length()) sList.add(sArr.optString(i))
        }
        val lList = mutableListOf<String>()
        val lArr = o.optJSONArray("services_labels")
        if (lArr != null) {
            for (i in 0 until lArr.length()) lList.add(lArr.optString(i))
        }
        return OfferCalculation(
            services = sList,
            servicesLabels = lList,
            servicesCount = o.optInt("services_count", 1),
            tierCode = o.optString("tier_code", "essentiel_1"),
            tierLabel = o.optString("tier_label", "Essentiel (1 service)"),
            planTier = o.optString("plan_tier", "starter"),
            trialDays = o.optInt("trial_days", 14),
            trialOption = o.optString("trial_option", trialOption),
            initialFeeFcfa = o.optInt("initial_fee_fcfa", 25000),
            monthlyFeeFcfa = o.optInt("monthly_fee_fcfa", 10000),
            depositTodayFcfa = o.optInt("deposit_today_fcfa", 0),
            balanceInitialAfterTrialFcfa = o.optInt("balance_initial_after_trial_fcfa", 25000),
            totalDueAtActivationFcfa = o.optInt("total_due_at_activation_fcfa", 35000),
            commissionActivationFcfa = o.optInt("commission_activation_fcfa", 5000),
            loyaltyBonusM3Fcfa = o.optInt("loyalty_bonus_m3_fcfa", 2000),
            totalPotentialCommissionFcfa = o.optInt("total_potential_commission_fcfa", 7000),
        )
    }

    fun calculateRoi(
        avgDailyRevenueFcfa: Int,
        leakagePct: Double,
        monthlyFeeFcfa: Int,
    ): RoiCalculation {
        val raw = module().callAttr(
            "calculate_roi_savings",
            avgDailyRevenueFcfa,
            leakagePct,
            monthlyFeeFcfa,
        ).toString()
        val o = JSONObject(raw)
        return RoiCalculation(
            monthlyRevenueFcfa = o.optInt("monthly_revenue_fcfa", 0),
            leakagePct = o.optDouble("leakage_pct", leakagePct),
            estimatedMonthlyLossFcfa = o.optInt("estimated_monthly_loss_fcfa", 0),
            monthlyFeeFcfa = o.optInt("monthly_fee_fcfa", monthlyFeeFcfa),
            estimatedNetGainFcfa = o.optInt("estimated_net_gain_fcfa", 0),
            paybackDays = o.optDouble("payback_days", 1.0),
            roiMultiplier = o.optDouble("roi_multiplier", 1.0),
        )
    }

    fun normalizeCiPhone(phone: String): String =
        module().callAttr("normalize_ci_phone", phone).toString()

    fun checkDuplicateLocal(
        candidate: ProspectLead,
        existing: List<ProspectLead>,
    ): DuplicateCheckResult {
        val newObj = JSONObject()
            .put("id", candidate.id)
            .put("establishment_name", candidate.establishmentName)
            .put("phone", candidate.phone)
            .put("latitude", candidate.latitude)
            .put("longitude", candidate.longitude)

        val arr = JSONArray()
        for (e in existing) {
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("establishment_name", e.establishmentName)
                    .put("manager_name", e.managerName)
                    .put("phone", e.phone)
                    .put("normalized_phone", e.normalizedPhone)
                    .put("latitude", e.latitude)
                    .put("longitude", e.longitude)
                    .put("status", e.status),
            )
        }

        val raw = module().callAttr("check_duplicate_local", newObj.toString(), arr.toString()).toString()
        val o = JSONObject(raw)
        val matches = mutableListOf<DuplicateMatch>()
        val mArr = o.optJSONArray("matches")
        if (mArr != null) {
            for (i in 0 until mArr.length()) {
                val m = mArr.getJSONObject(i)
                val reasons = mutableListOf<String>()
                val rArr = m.optJSONArray("reasons")
                if (rArr != null) {
                    for (j in 0 until rArr.length()) reasons.add(rArr.optString(j))
                }
                matches.add(
                    DuplicateMatch(
                        id = m.optString("id"),
                        establishmentName = m.optString("establishment_name"),
                        managerName = m.optString("manager_name"),
                        phone = m.optString("phone"),
                        status = m.optString("status"),
                        reasons = reasons,
                    ),
                )
            }
        }
        return DuplicateCheckResult(
            normalizedPhone = o.optString("normalized_phone"),
            hasDuplicate = o.optBoolean("has_duplicate", false),
            matches = matches,
        )
    }

    fun generateContractText(
        lead: ProspectLead,
        offer: OfferCalculation,
        agent: ProspectAgent?,
    ): String {
        val p = JSONObject()
            .put("establishment_name", lead.establishmentName)
            .put("manager_name", lead.managerName)
            .put("phone", lead.phone)
            .put("commune", lead.commune)
            .put("quartier", lead.quartier)
            .put("trial_option", lead.trialOption)
            .put("business_types", JSONArray(lead.businessTypes))
        val o = JSONObject()
            .put("services_labels", JSONArray(offer.servicesLabels))
            .put("tier_label", offer.tierLabel)
            .put("initial_fee_fcfa", offer.initialFeeFcfa)
            .put("monthly_fee_fcfa", offer.monthlyFeeFcfa)
            .put("trial_option", offer.trialOption)
            .put("total_due_at_activation_fcfa", offer.totalDueAtActivationFcfa)
        val c = JSONObject()
            .put("full_name", agent?.fullName ?: "Conseiller KEVIN TECH PRO")
        return module().callAttr("generate_client_contract_text", p.toString(), o.toString(), c.toString()).toString()
    }

    fun generateContractHtml(
        lead: ProspectLead,
        offer: OfferCalculation,
        agent: ProspectAgent?,
        signatureB64: String,
    ): String {
        val p = JSONObject()
            .put("establishment_name", lead.establishmentName)
            .put("manager_name", lead.managerName)
            .put("phone", lead.phone)
            .put("commune", lead.commune)
            .put("quartier", lead.quartier)
            .put("trial_option", lead.trialOption)
            .put("business_types", JSONArray(lead.businessTypes))
        val o = JSONObject()
            .put("services_labels", JSONArray(offer.servicesLabels))
            .put("tier_label", offer.tierLabel)
            .put("initial_fee_fcfa", offer.initialFeeFcfa)
            .put("monthly_fee_fcfa", offer.monthlyFeeFcfa)
            .put("trial_option", offer.trialOption)
            .put("total_due_at_activation_fcfa", offer.totalDueAtActivationFcfa)
        val c = JSONObject()
            .put("full_name", agent?.fullName ?: "Conseiller KEVIN TECH PRO")
        return module().callAttr(
            "generate_client_contract_html",
            p.toString(),
            o.toString(),
            c.toString(),
            signatureB64,
        ).toString()
    }

    fun generateCommissionsCsv(
        commissions: List<ProspectCommission>,
        leads: List<ProspectLead>,
        agents: List<ProspectAgent>,
    ): String {
        val cArr = JSONArray()
        for (c in commissions) {
            cArr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("lead_id", c.leadId)
                    .put("agent_id", c.agentId)
                    .put("kind", c.kind)
                    .put("amount_fcfa", c.amountFcfa)
                    .put("status", c.status)
                    .put("wave_payout_ref", c.wavePayoutRef ?: "")
                    .put("created_at", c.createdAt ?: ""),
            )
        }
        val lArr = JSONArray()
        for (l in leads) {
            lArr.put(JSONObject().put("id", l.id).put("establishment_name", l.establishmentName))
        }
        val aArr = JSONArray()
        for (a in agents) {
            aArr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("full_name", a.fullName)
                    .put("phone", a.phone)
                    .put("wave_phone", a.wavePhone),
            )
        }
        return module().callAttr(
            "generate_commissions_csv",
            cArr.toString(),
            lArr.toString(),
            aArr.toString(),
        ).toString()
    }
}

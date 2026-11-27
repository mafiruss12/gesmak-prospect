package com.gesmak.prospect.data

import java.text.NumberFormat
import java.util.Locale

data class SessionData(
    val accessToken: String,
    val refreshToken: String,
    val email: String,
    val userId: String,
)

data class ServiceOption(
    val id: String,
    val label: String,
    val shortDesc: String,
)

val GESMAK_SERVICES = listOf(
    ServiceOption("maquis", "Maquis", "Tables, boissons, grillades & caisse"),
    ServiceOption("bar", "Bar / Lounge", "Comptoir, bouteilles & happy hours"),
    ServiceOption("restaurant", "Restaurant", "Cuisine, plats, menu du jour & QR"),
    ServiceOption("hotel", "Hôtel / Chambres", "Chambres, tarifs, photos & check-in"),
    ServiceOption("piscine", "Piscine", "Entrées, forfaits & consommations"),
    ServiceOption("spa", "Spa / Bien-être", "Soins, rendez-vous & cabines"),
    ServiceOption("jeux", "Jeux & Divertissement", "Billard, consoles, sessions & tarifs"),
    ServiceOption("boutique", "Boutique / Supérette", "Rayons, stock & encaissement rapide"),
    ServiceOption("depot", "Dépôt / Grossiste", "Casiers, gros, livraisons & clients"),
    ServiceOption("location", "Location événementiel", "Bâches, chaises, sono & cautions"),
)

data class LeadStatusInfo(
    val code: String,
    val label: String,
)

val LEAD_STATUSES = listOf(
    LeadStatusInfo("a_visiter", "À visiter"),
    LeadStatusInfo("demo_faite", "Démo faite"),
    LeadStatusInfo("essai_actif", "Essai 14j actif"),
    LeadStatusInfo("attente_paiement", "Paiement en vérif"),
    LeadStatusInfo("client_actif", "Client actif"),
    LeadStatusInfo("a_relancer", "À relancer"),
    LeadStatusInfo("expire", "Expiré (>14j)"),
)

fun leadStatusLabel(code: String): String =
    LEAD_STATUSES.firstOrNull { it.code == code }?.label ?: code

object KtpConstants {
    const val COMPANY = "KEVIN TECH PRO"
    const val FOUNDER = "AKOH Ago Armand Kevin"
    const val SLOGAN = "Votre informatique sous contrôle"
    const val PHONE_1 = "0502012011"
    const val PHONE_2 = "0711163661"
    const val SUPPORT_DISPLAY = "05 02 01 20 11 / 07 11 16 36 61"
    const val OFFICIAL_WAVE_LABEL = "KEVIN TECH PRO — Wave Officiel : 05 02 01 20 11 / 07 11 16 36 61"
}

data class ProspectAgent(
    val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val wavePhone: String = "",
    val zoneCommune: String = "Abidjan",
    val role: String = "commercial", // commercial, supervisor, admin
    val status: String = "active",
    val monthlyTarget: Int = 10,
    val contractAcceptedAt: String? = null,
) {
    val isAdmin: Boolean get() = role == "admin"
    val isSupervisorOrAdmin: Boolean get() = role == "admin" || role == "supervisor"
}

data class ProspectLead(
    val id: String = "",
    val agentId: String = "",
    val createdByAgentId: String = "",
    val establishmentName: String = "",
    val managerName: String = "",
    val phone: String = "",
    val normalizedPhone: String = "",
    val whatsapp: String = "",
    val commune: String = "Abidjan",
    val quartier: String = "",
    val landmark: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val photoUrl: String? = null,
    val businessTypes: List<String> = listOf("maquis"),
    val servicesCount: Int = 1,
    val currentTool: String = "cahier",
    val estimatedTables: Int = 0,
    val estimatedRooms: Int = 0,
    val interestLevel: String = "tiede", // chaud, tiede, froid
    val status: String = "a_visiter",
    val trialOption: String = "A", // A or B
    val trialStartsAt: String? = null,
    val trialEndsAt: String? = null,
    val initialFeeFcfa: Int = 25000,
    val monthlyFeeFcfa: Int = 10000,
    val commissionFcfa: Int = 5000,
    val loyaltyBonusM3Fcfa: Int = 2000,
    val contractSignedAt: String? = null,
    val contractSignatureB64: String? = null,
    val checklistJson: String = "{}",
    val linkedEstablishmentId: String? = null,
    val lastActionAt: String? = null,
    val expiresAt: String? = null,
    val notes: String = "",
    val createdAt: String? = null,
    val isOfflinePending: Boolean = false,
)

data class ProspectVisit(
    val id: String = "",
    val leadId: String = "",
    val agentId: String = "",
    val visitType: String = "prospection", // prospection, demo, installation, formation, suivi, relance
    val outcome: String = "realisee",
    val notes: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val participantsCount: Int = 1,
    val checklistDone: Boolean = false,
    val visitedAt: String? = null,
)

data class ProspectPayment(
    val id: String = "",
    val leadId: String = "",
    val agentId: String = "",
    val paymentKind: String = "activation", // acompte_essai_b, activation, renouvellement, upsell
    val amountFcfa: Int = 0,
    val waveReference: String = "",
    val proofUrl: String? = null,
    val proofNote: String? = null,
    val status: String = "pending", // pending, approved, rejected
    val submittedAt: String? = null,
    val decidedAt: String? = null,
)

data class ProspectCommission(
    val id: String = "",
    val leadId: String = "",
    val agentId: String = "",
    val paymentId: String? = null,
    val kind: String = "activation", // activation, bonus_m3, upsell
    val amountFcfa: Int = 0,
    val status: String = "pending_validation", // pending_validation, validated_to_pay, paid, cancelled
    val wavePayoutRef: String? = null,
    val paidAt: String? = null,
    val createdAt: String? = null,
)

data class ProspectTicket(
    val id: String = "",
    val leadId: String = "",
    val agentId: String = "",
    val category: String = "support", // support, upsell_service, formation, materiel, renouvellement
    val priority: String = "normale",
    val title: String = "",
    val description: String = "",
    val status: String = "open",
    val createdAt: String? = null,
)

data class PendingSyncAction(
    val localId: String,
    val kind: String, // upsert_lead, add_visit, submit_payment, add_ticket
    val payloadJson: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val attempts: Int = 0,
    val lastError: String? = null,
)

data class OfferCalculation(
    val services: List<String>,
    val servicesLabels: List<String>,
    val servicesCount: Int,
    val tierCode: String,
    val tierLabel: String,
    val planTier: String,
    val trialDays: Int,
    val trialOption: String,
    val initialFeeFcfa: Int,
    val monthlyFeeFcfa: Int,
    val depositTodayFcfa: Int,
    val balanceInitialAfterTrialFcfa: Int,
    val totalDueAtActivationFcfa: Int,
    val commissionActivationFcfa: Int,
    val loyaltyBonusM3Fcfa: Int,
    val totalPotentialCommissionFcfa: Int,
)

data class RoiCalculation(
    val monthlyRevenueFcfa: Int,
    val leakagePct: Double,
    val estimatedMonthlyLossFcfa: Int,
    val monthlyFeeFcfa: Int,
    val estimatedNetGainFcfa: Int,
    val paybackDays: Double,
    val roiMultiplier: Double,
)

data class DuplicateCheckResult(
    val normalizedPhone: String,
    val hasDuplicate: Boolean,
    val matches: List<DuplicateMatch>,
)

data class DuplicateMatch(
    val id: String,
    val establishmentName: String,
    val managerName: String,
    val phone: String,
    val status: String,
    val reasons: List<String>,
)

fun formatFcfa(amount: Int): String {
    val nf = NumberFormat.getIntegerInstance(Locale.FRANCE)
    return "${nf.format(amount)} F CFA"
}

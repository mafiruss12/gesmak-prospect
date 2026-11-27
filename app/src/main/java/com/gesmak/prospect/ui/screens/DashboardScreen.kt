package com.gesmak.prospect.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gesmak.prospect.data.ContractPrinter
import com.gesmak.prospect.data.KtpConstants
import com.gesmak.prospect.data.ProspectAgent
import com.gesmak.prospect.data.ProspectCommission
import com.gesmak.prospect.data.ProspectLead
import com.gesmak.prospect.data.ProspectPayment
import com.gesmak.prospect.data.formatFcfa
import com.gesmak.prospect.data.leadStatusLabel
import com.gesmak.prospect.ui.theme.AmberGold
import com.gesmak.prospect.ui.theme.BgDeep
import com.gesmak.prospect.ui.theme.BorderSubtle
import com.gesmak.prospect.ui.theme.CoralRed
import com.gesmak.prospect.ui.theme.Emerald
import com.gesmak.prospect.ui.theme.KpiTile
import com.gesmak.prospect.ui.theme.SectionTitle
import com.gesmak.prospect.ui.theme.SkyBlue
import com.gesmak.prospect.ui.theme.StatusPill
import com.gesmak.prospect.ui.theme.SurfaceCard
import com.gesmak.prospect.ui.theme.SurfaceElevated
import com.gesmak.prospect.ui.theme.TextMuted
import com.gesmak.prospect.ui.theme.TextPrimary
import com.gesmak.prospect.ui.theme.statusColor
import java.time.Instant
import java.time.temporal.ChronoUnit

@Composable
fun DashboardScreen(
    agent: ProspectAgent?,
    leads: List<ProspectLead>,
    payments: List<ProspectPayment>,
    commissions: List<ProspectCommission>,
    pendingSyncCount: Int,
    isSyncing: Boolean,
    onSyncNow: () -> Unit,
    onNewProspect: () -> Unit,
    onOpenDemo: () -> Unit,
    onOpenSimulator: () -> Unit,
    onOpenProspects: (statusFilter: String?) -> Unit,
    onOpenLead: (ProspectLead) -> Unit,
    onOpenDirection: () -> Unit,
) {
    val ctx = LocalContext.current
    val myLeads = if (agent?.isSupervisorOrAdmin == true) leads else leads.filter { it.agentId == agent?.id }
    val activeClients = myLeads.filter { it.status == "client_actif" }
    val activeTrials = myLeads.filter { it.status == "essai_actif" }
    val toFollowUp = myLeads.filter { it.status == "a_visiter" || it.status == "a_relancer" || it.status == "demo_faite" }

    val expiringSoon = activeTrials.filter { l ->
        val end = runCatching { Instant.parse(l.trialEndsAt) }.getOrNull() ?: return@filter false
        val days = ChronoUnit.DAYS.between(Instant.now(), end)
        days <= 3
    }

    val myComms = if (agent?.isSupervisorOrAdmin == true) commissions else commissions.filter { it.agentId == agent?.id }
    val commToReceive = myComms.filter { it.status == "validated_to_pay" }.sumOf { it.amountFcfa }
    val commPaid = myComms.filter { it.status == "paid" }.sumOf { it.amountFcfa }
    val pendingPayments = payments.filter { it.status == "pending" }
    val mrrTotal = activeClients.sumOf { it.monthlyFeeFcfa }

    val target = (agent?.monthlyTarget ?: 10).coerceAtLeast(1)
    val progress = (activeClients.size.toFloat() / target.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Bonjour, ${agent?.fullName?.ifBlank { "Conseiller" } ?: "Conseiller"}",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(
                                    label = when (agent?.role) {
                                        "admin" -> "Direction KTP"
                                        "supervisor" -> "Superviseur"
                                        else -> "Commercial Terrain"
                                    },
                                    color = if (agent?.isAdmin == true) AmberGold else Emerald,
                                )
                                StatusPill(
                                    label = if (pendingSyncCount == 0) "Synchronisé" else "$pendingSyncCount en attente",
                                    color = if (pendingSyncCount == 0) Emerald else AmberGold,
                                )
                            }
                        }
                        IconButton(onClick = onSyncNow, enabled = !isSyncing) {
                            Icon(
                                if (pendingSyncCount == 0) Icons.Default.CloudDone else Icons.Default.Refresh,
                                contentDescription = "Synchroniser",
                                tint = if (pendingSyncCount == 0) Emerald else AmberGold,
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Objectif mensuel d'activations", color = TextMuted, fontSize = 12.sp)
                        Text("${activeClients.size} / $target clients", color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Emerald,
                        trackColor = SurfaceElevated,
                    )
                }
            }
        }

        if (agent?.isSupervisorOrAdmin == true) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberGold.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AmberGold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable { onOpenDirection() },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = AmberGold, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Cockpit Direction KEVIN TECH PRO", color = AmberGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    "${pendingPayments.size} paiement(s) Wave à vérifier • MRR : ${formatFcfa(mrrTotal)}/mois",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                        Text("Ouvrir", color = AmberGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile(
                    title = "Commissions à recevoir",
                    value = formatFcfa(commToReceive),
                    subtitle = "Validées par Direction",
                    accent = Emerald,
                    modifier = Modifier.weight(1f),
                )
                KpiTile(
                    title = "Déjà encaissées",
                    value = formatFcfa(commPaid),
                    subtitle = "Via Wave officiel",
                    accent = SkyBlue,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile(
                    title = "Essais 14j en cours",
                    value = "${activeTrials.size}",
                    subtitle = "${expiringSoon.size} expire(nt) sous 3j",
                    accent = if (expiringSoon.isNotEmpty()) AmberGold else SkyBlue,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenProspects("essai_actif") },
                )
                KpiTile(
                    title = "Portefeuille total",
                    value = "${myLeads.size}",
                    subtitle = "${toFollowUp.size} à visiter/relancer",
                    accent = TextPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenProspects(null) },
                )
            }
        }

        item {
            SectionTitle("Actions terrain rapides")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionCard("Nouveau Prospect", "GPS + Photo + Anti-doublon", Icons.Default.Add, Emerald, Modifier.weight(1f), onNewProspect)
                QuickActionCard("Simulateur Offre", "Calcul Python & ROI", Icons.Default.Calculate, AmberGold, Modifier.weight(1f), onOpenSimulator)
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickActionCard("Mode Démo Client", "Présentation sans commissions", Icons.Default.Star, SkyBlue, Modifier.weight(1f), onOpenDemo)
                QuickActionCard("Tournée & Relances", "${toFollowUp.size} établissement(s)", Icons.Default.Directions, Emerald, Modifier.weight(1f)) {
                    onOpenProspects("a_visiter")
                }
            }
        }

        if (expiringSoon.isNotEmpty()) {
            item {
                SectionTitle("Alertes Fin d'Essai (J-3)")
            }
            items(expiringSoon) { lead ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberGold.copy(alpha = 0.1f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AmberGold.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable { onOpenLead(lead) },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = AmberGold)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(lead.establishmentName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    "${lead.commune} • Solde : ${formatFcfa(lead.initialFeeFcfa + lead.monthlyFeeFcfa)}",
                                    color = TextMuted,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                        Button(
                            onClick = {
                                ContractPrinter.openWhatsApp(
                                    ctx,
                                    lead.whatsapp.ifBlank { lead.phone },
                                    "Bonjour ${lead.managerName}, votre essai GESMAK pour ${lead.establishmentName} arrive à échéance. Pour continuer sans coupure, réglez sur le Wave officiel KEVIN TECH PRO (${KtpConstants.SUPPORT_DISPLAY}).",
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("Relancer", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            SectionTitle("Derniers dossiers", "Voir tout") { onOpenProspects(null) }
        }
        items(myLeads.take(5)) { lead ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                    .clickable { onOpenLead(lead) },
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lead.establishmentName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${lead.managerName} • ${lead.commune} • ${lead.servicesCount} service(s)", color = TextMuted, fontSize = 12.sp)
                    }
                    StatusPill(leadStatusLabel(lead.status), statusColor(lead.status))
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
        modifier = modifier
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(subtitle, color = TextMuted, fontSize = 11.sp)
        }
    }
}

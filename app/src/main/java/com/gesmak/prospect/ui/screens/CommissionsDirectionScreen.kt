package com.gesmak.prospect.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gesmak.prospect.data.ContractPrinter
import com.gesmak.prospect.data.ProspectAgent
import com.gesmak.prospect.data.ProspectCommission
import com.gesmak.prospect.data.ProspectLead
import com.gesmak.prospect.data.ProspectPayment
import com.gesmak.prospect.data.PythonBridge
import com.gesmak.prospect.data.formatFcfa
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
import com.gesmak.prospect.ui.theme.TextMuted
import com.gesmak.prospect.ui.theme.TextPrimary
import com.gesmak.prospect.ui.theme.statusColor

@Composable
fun CommissionsDirectionScreen(
    agent: ProspectAgent?,
    allAgents: List<ProspectAgent>,
    leads: List<ProspectLead>,
    payments: List<ProspectPayment>,
    commissions: List<ProspectCommission>,
    initialTab: Int = 0,
    onApprovePayment: (paymentId: String, note: String) -> Unit,
    onRejectPayment: (paymentId: String, note: String) -> Unit,
    onActivateTrial14d: (leadId: String) -> Unit,
    onPayCommission: (commissionId: String, waveRef: String) -> Unit,
    onReassignLead: (leadId: String, newAgentId: String, reason: String) -> Unit,
    onReleaseExpired: () -> Unit,
) {
    val ctx = LocalContext.current
    val isDir = agent?.isSupervisorOrAdmin == true
    var tab by remember(initialTab, isDir) { mutableIntStateOf(if (isDir) initialTab else 0) }

    var payDialogComm by remember { mutableStateOf<ProspectCommission?>(null) }
    var wavePayoutRef by remember { mutableStateOf("") }
    var reassignLead by remember { mutableStateOf<ProspectLead?>(null) }
    var selectedTargetAgent by remember { mutableStateOf<ProspectAgent?>(null) }
    var reassignReason by remember { mutableStateOf("Réattribution Direction") }
    var showAgentMenu by remember { mutableStateOf(false) }

    val myComms = if (isDir) commissions else commissions.filter { it.agentId == agent?.id }
    val myLeads = if (isDir) leads else leads.filter { it.agentId == agent?.id }
    val toPaySum = myComms.filter { it.status == "validated_to_pay" }.sumOf { it.amountFcfa }
    val paidSum = myComms.filter { it.status == "paid" }.sumOf { it.amountFcfa }
    val potentialInTrial = myLeads.filter { it.status == "essai_actif" || it.status == "attente_paiement" }.sumOf { it.commissionFcfa }
    val bonusM3InPlay = myLeads.filter { it.status == "client_actif" }.sumOf { it.loyaltyBonusM3Fcfa }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep),
    ) {
        if (isDir) {
            TabRow(selectedTabIndex = tab, containerColor = SurfaceCard, contentColor = Emerald) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Mes Gains & Bonus") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Cockpit Direction") })
            }
        }

        if (tab == 0 || !isDir) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        KpiTile("À percevoir", formatFcfa(toPaySum), "Validées Direction", Emerald, Modifier.weight(1f))
                        KpiTile("Déjà encaissées", formatFcfa(paidSum), "Versées par Wave", SkyBlue, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        KpiTile("Potentiel en essai", formatFcfa(potentialInTrial), "Souscription attendue", AmberGold, Modifier.weight(1f))
                        KpiTile("Bonus Fidélité M3", formatFcfa(bonusM3InPlay), "Clients maintenus M3", Emerald, Modifier.weight(1f))
                    }
                }
                item {
                    SectionTitle("Historique des commissions")
                }
                if (myComms.isEmpty()) {
                    item {
                        Text("Aucune commission enregistrée pour le moment.", color = TextMuted, fontSize = 13.sp)
                    }
                } else {
                    items(myComms, key = { it.id }) { c ->
                        val l = leads.firstOrNull { it.id == c.leadId }
                        val ag = allAgents.firstOrNull { it.id == c.agentId }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceCard,
                            modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(12.dp)),
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(l?.establishmentName ?: "Client GESMAK", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("${c.kind.uppercase()} • ${ag?.fullName ?: ""}", color = TextMuted, fontSize = 11.sp)
                                    Text(formatFcfa(c.amountFcfa), color = Emerald, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    if (!c.wavePayoutRef.isNullOrBlank()) {
                                        Text("Réf Wave versée : ${c.wavePayoutRef}", color = SkyBlue, fontSize = 11.sp)
                                    }
                                }
                                StatusPill(c.status, statusColor(c.status))
                            }
                        }
                    }
                }
            }
        } else {
            // COCKPIT DIRECTION
            val pendingPays = payments.filter { it.status == "pending" }
            val readyForTrial = leads.filter { it.status == "demo_faite" && !it.contractSignedAt.isNullOrBlank() }
            val commsToPay = commissions.filter { it.status == "validated_to_pay" }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val csv = PythonBridge.generateCommissionsCsv(commissions, leads, allAgents)
                                ContractPrinter.shareCsvFile(ctx, csv)
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = Emerald)
                            Spacer(Modifier.width(4.dp))
                            Text("Export CSV (Python)", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = onReleaseExpired, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = AmberGold)
                            Spacer(Modifier.width(4.dp))
                            Text("Libérer >14j", fontSize = 12.sp)
                        }
                    }
                }

                item { SectionTitle("Paiements Wave à valider (${pendingPays.size})") }
                if (pendingPays.isEmpty()) {
                    item { Text("Aucun paiement en attente.", color = TextMuted, fontSize = 12.sp) }
                } else {
                    items(pendingPays, key = { it.id }) { p ->
                        val l = leads.firstOrNull { it.id == p.leadId }
                        val ag = allAgents.firstOrNull { it.id == p.agentId }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceCard,
                            modifier = Modifier.fillMaxWidth().border(1.dp, AmberGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${l?.establishmentName ?: "Client"} • ${formatFcfa(p.amountFcfa)}", color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text("Type : ${p.paymentKind} • Réf Wave : ${p.waveReference} • Par ${ag?.fullName ?: "-"}", color = TextMuted, fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onApprovePayment(p.id, "Validé Direction") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Valider & Activer", fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { onRejectPayment(p.id, "Référence non reçue sur Wave") },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = null, tint = CoralRed)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Rejeter", color = CoralRed, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                item { SectionTitle("Essais 14j signés prêts à ouvrir (${readyForTrial.size})") }
                items(readyForTrial, key = { it.id }) { l ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(12.dp)),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(l.establishmentName, color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text("${l.businessTypes.joinToString(", ")} • Option ${l.trialOption}", color = SkyBlue, fontSize = 12.sp)
                            }
                            Button(
                                onClick = { onActivateTrial14d(l.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = SkyBlue),
                            ) {
                                Text("Ouvrir Essai 14j", color = BgDeep, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }

                item { SectionTitle("Commissions validées à payer (${commsToPay.size})") }
                items(commsToPay, key = { it.id }) { c ->
                    val ag = allAgents.firstOrNull { it.id == c.agentId }
                    val l = leads.firstOrNull { it.id == c.leadId }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(12.dp)),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ag?.fullName ?: "Commercial"} — ${formatFcfa(c.amountFcfa)}", color = Emerald, fontWeight = FontWeight.Bold)
                                Text("${l?.establishmentName ?: ""} • Wave : ${ag?.wavePhone?.ifBlank { ag.phone } ?: "-"}", color = TextMuted, fontSize = 12.sp)
                            }
                            Button(
                                onClick = { payDialogComm = c; wavePayoutRef = "" },
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                            ) {
                                Text("Payer", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item { SectionTitle("Réattribution de dossiers") }
                items(leads.take(10), key = { "re-${it.id}" }) { l ->
                    val owner = allAgents.firstOrNull { it.id == l.agentId }
                    Surface(shape = RoundedCornerShape(10.dp), color = SurfaceCard, modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(l.establishmentName, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text("Commercial : ${owner?.fullName ?: "Libre"}", color = TextMuted, fontSize = 11.sp)
                            }
                            TextButton(onClick = { reassignLead = l; selectedTargetAgent = allAgents.firstOrNull() }) {
                                Text("Réattribuer", color = AmberGold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (payDialogComm != null) {
        AlertDialog(
            onDismissRequest = { payDialogComm = null },
            title = { Text("Marquer commission payée") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Montant : ${formatFcfa(payDialogComm!!.amountFcfa)}")
                    OutlinedTextField(
                        value = wavePayoutRef,
                        onValueChange = { wavePayoutRef = it },
                        label = { Text("Référence Wave du versement *") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPayCommission(payDialogComm!!.id, wavePayoutRef.trim())
                        payDialogComm = null
                    },
                    enabled = wavePayoutRef.isNotBlank(),
                ) { Text("Confirmer paiement") }
            },
            dismissButton = { TextButton(onClick = { payDialogComm = null }) { Text("Annuler") } },
        )
    }

    if (reassignLead != null) {
        AlertDialog(
            onDismissRequest = { reassignLead = null },
            title = { Text("Réattribuer ${reassignLead!!.establishmentName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showAgentMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(selectedTargetAgent?.fullName ?: "Choisir un commercial")
                    }
                    DropdownMenu(expanded = showAgentMenu, onDismissRequest = { showAgentMenu = false }) {
                        allAgents.forEach { ag ->
                            DropdownMenuItem(
                                text = { Text("${ag.fullName} (${ag.zoneCommune})") },
                                onClick = { selectedTargetAgent = ag; showAgentMenu = false },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reassignReason,
                        onValueChange = { reassignReason = it },
                        label = { Text("Motif (journal d'audit)") },
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = selectedTargetAgent
                        if (target != null) {
                            onReassignLead(reassignLead!!.id, target.id, reassignReason.trim())
                            reassignLead = null
                        }
                    },
                    enabled = selectedTargetAgent != null,
                ) { Text("Confirmer") }
            },
            dismissButton = { TextButton(onClick = { reassignLead = null }) { Text("Annuler") } },
        )
    }
}

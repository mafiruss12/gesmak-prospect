package com.gesmak.prospect.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gesmak.prospect.data.GESMAK_SERVICES
import com.gesmak.prospect.data.PythonBridge
import com.gesmak.prospect.data.formatFcfa
import com.gesmak.prospect.ui.theme.AmberGold
import com.gesmak.prospect.ui.theme.BgDeep
import com.gesmak.prospect.ui.theme.BorderSubtle
import com.gesmak.prospect.ui.theme.Emerald
import com.gesmak.prospect.ui.theme.SkyBlue
import com.gesmak.prospect.ui.theme.SurfaceCard
import com.gesmak.prospect.ui.theme.SurfaceElevated
import com.gesmak.prospect.ui.theme.TextMuted
import com.gesmak.prospect.ui.theme.TextPrimary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DemoSimulatorScreen(
    initialTab: Int = 0,
    onCreateLeadFromSimulation: (services: List<String>, trialOption: String) -> Unit,
) {
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val selectedServices = remember { mutableStateListOf("maquis") }
    var trialOption by remember { mutableStateOf("A") }
    var showPrivateCommission by remember { mutableStateOf(false) }
    var dailyRevInput by remember { mutableStateOf("120000") }
    var leakagePctInput by remember { mutableStateOf("5") }

    val offer = remember(selectedServices.toList(), trialOption) {
        PythonBridge.calculateOffer(selectedServices.toList(), trialOption, 1)
    }
    val roi = remember(dailyRevInput, leakagePctInput, offer.monthlyFeeFcfa) {
        PythonBridge.calculateRoi(
            dailyRevInput.toIntOrNull() ?: 120000,
            leakagePctInput.toDoubleOrNull() ?: 5.0,
            offer.monthlyFeeFcfa,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep),
    ) {
        TabRow(selectedTabIndex = tab, containerColor = SurfaceCard, contentColor = Emerald) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Mode Démo Client") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Simulateur & ROI") })
        }

        if (tab == 0) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Emerald.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("GESMAK — Votre informatique sous contrôle", color = Emerald, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            Text(
                                "Mode présentation propre (vos commissions restent masquées). Montrez cet écran directement au gérant :",
                                color = TextMuted,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }

                val pitchCards = listOf(
                    "1. Commandes ultra-rapides (3 à 5 secondes)" to "Prise de commande instantanée à la caisse ou par QR Code sur table. Plus d'oublis ni de bons perdus.",
                    "2. Catalogue QR Complet (Boissons, Plats, Chambres)" to "Vos clients scannent le QR Code : boissons fraîches, menu du jour, promos week-end ou réservation de chambres avec photos et tarifs.",
                    "3. Reçus Officiels Imprimables & Client" to "Impression thermique 80 mm / A4 et reçu numérique directement sur le téléphone du client après commande.",
                    "4. Contrôle Anti-Vol & Bénéfices Nets" to "Suivi strict des stocks, arrivages, dépenses et rapports financiers consolidés en temps réel depuis votre téléphone, même à distance.",
                    "5. Fonctionne Même Sans Internet" to "Votre caisse mobile continue d'enregistrer vos ventes hors-ligne et synchronise automatiquement dès que le réseau revient.",
                    "6. Essai 14 Jours Sans Risque + Support Local" to "Démarrez avec 14 jours d'essai, formation du personnel et assistance WhatsApp dédiée (KEVIN TECH PRO).",
                )
                items(pitchCards.size) { idx ->
                    val (t, d) = pitchCards[idx]
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp)),
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Emerald)
                            Spacer(Modifier.width(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(t, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(d, color = TextMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = { tab = 1 },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Calculer son tarif personnalisé →", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text("1. Cochez les activités exploitées :", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        GESMAK_SERVICES.forEach { svc ->
                            val selected = selectedServices.contains(svc.id)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected && selectedServices.size > 1) selectedServices.remove(svc.id)
                                    else if (!selected) selectedServices.add(svc.id)
                                },
                                label = { Text(svc.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Emerald.copy(alpha = 0.25f),
                                    selectedLabelColor = Emerald,
                                ),
                            )
                        }
                    }
                }

                item {
                    Text("2. Option de démarrage Essai 14 jours :", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OptionBox(
                            title = "Option A (0 F)",
                            desc = "Essai guidé à distance",
                            selected = trialOption == "A",
                            modifier = Modifier.weight(1f),
                        ) { trialOption = "A" }
                        OptionBox(
                            title = "Option B (10 000 F)",
                            desc = "Installation & formation Jour 1 (100% déduit)",
                            selected = trialOption == "B",
                            modifier = Modifier.weight(1f),
                        ) { trialOption = "B" }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Emerald.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Offre calculée (Moteur Python)", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                IconButton(onClick = { showPrivateCommission = !showPrivateCommission }) {
                                    Icon(
                                        if (showPrivateCommission) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Afficher commission",
                                        tint = AmberGold,
                                    )
                                }
                            }
                            Text("Formule : ${offer.tierLabel}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Frais initiaux (1 fois) : ${formatFcfa(offer.initialFeeFcfa)}", color = TextPrimary, fontSize = 13.sp)
                            Text("Abonnement mensuel : ${formatFcfa(offer.monthlyFeeFcfa)} / mois", color = SkyBlue, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            if (offer.depositTodayFcfa > 0) {
                                Text("Acompte technique aujourd'hui : ${formatFcfa(offer.depositTodayFcfa)} (déduit à 100%)", color = AmberGold, fontSize = 12.sp)
                            }
                            Text(
                                "Solde à J+14 (Initiaux restants + Mois 1) : ${formatFcfa(offer.totalDueAtActivationFcfa)}",
                                color = Emerald,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            )
                            if (showPrivateCommission) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(AmberGold.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                                        .padding(10.dp),
                                ) {
                                    Text(
                                        "PRIVÉ COMMERCIAL — Commission activation : ${formatFcfa(offer.commissionActivationFcfa)} + Bonus Mois 3 : ${formatFcfa(offer.loyaltyBonusM3Fcfa)} (Total potentiel : ${formatFcfa(offer.totalPotentialCommissionFcfa)})",
                                        color = AmberGold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("3. Argumentaire Rentabilité (Pertes évitées)", color = SkyBlue, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = dailyRevInput,
                                    onValueChange = { dailyRevInput = it.filter { c -> c.isDigit() } },
                                    label = { Text("Recette / jour (F)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = leakagePctInput,
                                    onValueChange = { leakagePctInput = it },
                                    label = { Text("Oublis/pertes (%)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Text(
                                "Pertes estimées sur cahier : ${formatFcfa(roi.estimatedMonthlyLossFcfa)} / mois",
                                color = AmberGold,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                            )
                            Text(
                                "Gain net après abonnement GESMAK : +${formatFcfa(roi.estimatedNetGainFcfa)} / mois (rentabilisé en ${roi.paybackDays} jours !)",
                                color = Emerald,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = { onCreateLeadFromSimulation(selectedServices.toList(), trialOption) },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Enregistrer ce prospect avec cette offre", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionBox(
    title: String,
    desc: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Emerald.copy(alpha = 0.16f) else SurfaceElevated,
        modifier = modifier
            .border(1.dp, if (selected) Emerald else BorderSubtle, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = if (selected) Emerald else TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(desc, color = TextMuted, fontSize = 11.sp)
        }
    }
}

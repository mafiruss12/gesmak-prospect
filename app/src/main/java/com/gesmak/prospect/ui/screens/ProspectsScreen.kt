package com.gesmak.prospect.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Paint
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.rememberAsyncImagePainter
import com.gesmak.prospect.data.ContractPrinter
import com.gesmak.prospect.data.GESMAK_SERVICES
import com.gesmak.prospect.data.KtpConstants
import com.gesmak.prospect.data.LEAD_STATUSES
import com.gesmak.prospect.data.ProspectAgent
import com.gesmak.prospect.data.ProspectLead
import com.gesmak.prospect.data.ProspectPayment
import com.gesmak.prospect.data.ProspectTicket
import com.gesmak.prospect.data.ProspectVisit
import com.gesmak.prospect.data.PythonBridge
import com.gesmak.prospect.data.formatFcfa
import com.gesmak.prospect.data.leadStatusLabel
import com.gesmak.prospect.ui.theme.AmberGold
import com.gesmak.prospect.ui.theme.BgDeep
import com.gesmak.prospect.ui.theme.BorderSubtle
import com.gesmak.prospect.ui.theme.CoralRed
import com.gesmak.prospect.ui.theme.Emerald
import com.gesmak.prospect.ui.theme.SkyBlue
import com.gesmak.prospect.ui.theme.StatusPill
import com.gesmak.prospect.ui.theme.SurfaceCard
import com.gesmak.prospect.ui.theme.SurfaceElevated
import com.gesmak.prospect.ui.theme.TextMuted
import com.gesmak.prospect.ui.theme.TextPrimary
import com.gesmak.prospect.ui.theme.statusColor
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.time.Instant

@Composable
fun ProspectsScreen(
    agent: ProspectAgent?,
    leads: List<ProspectLead>,
    visits: List<ProspectVisit>,
    payments: List<ProspectPayment>,
    tickets: List<ProspectTicket>,
    initialStatusFilter: String?,
    selectedLead: ProspectLead?,
    showCreateForm: Boolean,
    prefillServices: List<String>,
    prefillTrialOption: String,
    onSelectLead: (ProspectLead?) -> Unit,
    onSetCreateForm: (Boolean) -> Unit,
    onSaveLead: (lead: ProspectLead, photoBytes: ByteArray?) -> Unit,
    onAddVisit: (visit: ProspectVisit) -> Unit,
    onSubmitPayment: (payment: ProspectPayment, proofBytes: ByteArray?) -> Unit,
    onAddTicket: (ticket: ProspectTicket) -> Unit,
) {
    var statusFilter by remember(initialStatusFilter) { mutableStateOf(initialStatusFilter) }
    var search by remember { mutableStateOf("") }

    if (showCreateForm) {
        CreateEditLeadScreen(
            agent = agent,
            existingLeads = leads,
            initialServices = prefillServices,
            initialTrialOption = prefillTrialOption,
            onCancel = { onSetCreateForm(false) },
            onSave = { lead, photoBytes ->
                onSaveLead(lead, photoBytes)
                onSetCreateForm(false)
            },
        )
        return
    }

    if (selectedLead != null) {
        val current = leads.firstOrNull { it.id == selectedLead.id } ?: selectedLead
        LeadDetail360Screen(
            agent = agent,
            lead = current,
            visits = visits.filter { it.leadId == current.id },
            payments = payments.filter { it.leadId == current.id },
            tickets = tickets.filter { it.leadId == current.id },
            onBack = { onSelectLead(null) },
            onUpdateLead = { updated -> onSaveLead(updated, null) },
            onAddVisit = onAddVisit,
            onSubmitPayment = onSubmitPayment,
            onAddTicket = onAddTicket,
        )
        return
    }

    val visibleLeads = remember(leads, agent, statusFilter, search) {
        val base = if (agent?.isSupervisorOrAdmin == true) leads else leads.filter { it.agentId == agent?.id || it.status == "expire" }
        base.filter { l ->
            val matchStatus = statusFilter.isNullOrBlank() || l.status == statusFilter
            val q = search.trim().lowercase()
            val matchQ = q.isBlank() ||
                l.establishmentName.lowercase().contains(q) ||
                l.managerName.lowercase().contains(q) ||
                l.commune.lowercase().contains(q) ||
                l.phone.contains(q)
            matchStatus && matchQ
        }
    }

    Scaffold(
        containerColor = BgDeep,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onSetCreateForm(true) },
                containerColor = Emerald,
                contentColor = BgDeep,
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nouveau prospect")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Rechercher établissement, gérant, commune, tél...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("Tous (${leads.size})", fontSize = 12.sp) },
                )
                LEAD_STATUSES.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st.code,
                        onClick = { statusFilter = if (statusFilter == st.code) null else st.code },
                        label = { Text(st.label, fontSize = 12.sp) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            if (visibleLeads.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Aucun prospect dans cette catégorie.", color = TextMuted)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp),
                ) {
                    items(visibleLeads, key = { it.id }) { lead ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                                .clickable { onSelectLead(lead) },
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        lead.establishmentName,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                    StatusPill(leadStatusLabel(lead.status), statusColor(lead.status))
                                }
                                Text(
                                    "${lead.managerName} • ${lead.phone} • ${lead.commune} ${lead.quartier}".trim(),
                                    color = TextMuted,
                                    fontSize = 12.sp,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "${lead.servicesCount} service(s) • ${formatFcfa(lead.monthlyFeeFcfa)}/mois • Opt ${lead.trialOption}",
                                        color = SkyBlue,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (lead.isOfflinePending) {
                                        StatusPill("Hors-ligne", AmberGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateEditLeadScreen(
    agent: ProspectAgent?,
    existingLeads: List<ProspectLead>,
    initialServices: List<String>,
    initialTrialOption: String,
    onCancel: () -> Unit,
    onSave: (ProspectLead, ByteArray?) -> Unit,
) {
    val ctx = LocalContext.current
    var estName by remember { mutableStateOf("") }
    var managerName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var whatsapp by remember { mutableStateOf("") }
    var commune by remember { mutableStateOf(agent?.zoneCommune ?: "Abidjan") }
    var quartier by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }
    var currentTool by remember { mutableStateOf("cahier") }
    var interestLevel by remember { mutableStateOf("chaud") }
    var notes by remember { mutableStateOf("") }
    var trialOption by remember { mutableStateOf(initialTrialOption.ifBlank { "A" }) }
    val selectedServices = remember {
        mutableStateListOf<String>().apply {
            addAll(initialServices.ifEmpty { listOf("maquis") })
        }
    }
    var lat by remember { mutableStateOf<Double?>(null) }
    var lon by remember { mutableStateOf<Double?>(null) }
    var gpsStatus by remember { mutableStateOf("GPS non capturé") }
    var photoBytes by remember { mutableStateOf<ByteArray?>(null) }

    val locPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted[Manifest.permission.ACCESS_FINE_LOCATION] == true || granted[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            val loc = tryGetBestLocation(ctx)
            if (loc != null) {
                lat = loc.latitude
                lon = loc.longitude
                gpsStatus = "GPS capturé (${String.format("%.5f, %.5f", loc.latitude, loc.longitude)})"
            } else {
                gpsStatus = "Signal GPS indisponible (activez la localisation)"
            }
        }
    }

    val camLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            val stream = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 78, stream)
            photoBytes = stream.toByteArray()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                ctx.contentResolver.openInputStream(uri)?.use { photoBytes = it.readBytes() }
            }
        }
    }

    val offer = remember(selectedServices.toList(), trialOption) {
        PythonBridge.calculateOffer(selectedServices.toList(), trialOption, 1)
    }

    val dupCheck = remember(estName, phone, lat, lon, existingLeads) {
        if (phone.length < 6 && estName.length < 3) null
        else PythonBridge.checkDuplicateLocal(
            ProspectLead(establishmentName = estName, phone = phone, latitude = lat, longitude = lon),
            existingLeads,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Retour", tint = TextPrimary)
            }
            Text("Nouveau Prospect Terrain", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        if (dupCheck?.hasDuplicate == true) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CoralRed.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, CoralRed, RoundedCornerShape(12.dp)),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = CoralRed)
                        Spacer(Modifier.width(6.dp))
                        Text("ALERTE ANTI-DOUBLON (Python)", color = CoralRed, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    dupCheck.matches.forEach { m ->
                        Text(
                            "• ${m.establishmentName} (${m.phone}) — ${m.reasons.joinToString(", ")}",
                            color = TextPrimary,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        OutlinedTextField(value = estName, onValueChange = { estName = it }, label = { Text("Nom de l'établissement *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = managerName, onValueChange = { managerName = it }, label = { Text("Nom du gérant / propriétaire *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Téléphone (10 chiffres CI) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp (si différent)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = commune, onValueChange = { commune = it }, label = { Text("Commune / Ville") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = quartier, onValueChange = { quartier = it }, label = { Text("Quartier") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = landmark, onValueChange = { landmark = it }, label = { Text("Repère visuel") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        // GPS + Photo Façade
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    val hasFine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (hasFine) {
                        val loc = tryGetBestLocation(ctx)
                        if (loc != null) {
                            lat = loc.latitude
                            lon = loc.longitude
                            gpsStatus = "GPS OK (${String.format("%.4f, %.4f", loc.latitude, loc.longitude)})"
                        } else {
                            gpsStatus = "Activez la localisation GPS"
                        }
                    } else {
                        locPermLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = Emerald)
                Spacer(Modifier.width(4.dp))
                Text("Capturer GPS", fontSize = 12.sp)
            }
            OutlinedButton(onClick = { camLauncher.launch(null) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = SkyBlue)
                Spacer(Modifier.width(4.dp))
                Text("Photo Façade", fontSize = 12.sp)
            }
            IconButton(onClick = { galleryLauncher.launch("image/*") }) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = "Galerie", tint = TextMuted)
            }
        }
        Text(
            "$gpsStatus • ${if (photoBytes != null) "Photo façade prête (${photoBytes!!.size / 1024} Ko)" else "Aucune photo"}",
            color = TextMuted,
            fontSize = 11.sp,
        )

        Text("Services exploités :", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GESMAK_SERVICES.forEach { svc ->
                val sel = selectedServices.contains(svc.id)
                FilterChip(
                    selected = sel,
                    onClick = {
                        if (sel && selectedServices.size > 1) selectedServices.remove(svc.id)
                        else if (!sel) selectedServices.add(svc.id)
                    },
                    label = { Text(svc.label, fontSize = 12.sp) },
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = trialOption == "A", onClick = { trialOption = "A" }, label = { Text("Option A (0 F)") })
            FilterChip(selected = trialOption == "B", onClick = { trialOption = "B" }, label = { Text("Option B (10 000 F sur site)") })
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("chaud" to "Chaud", "tiede" to "Tiède", "froid" to "Froid").forEach { (k, lbl) ->
                FilterChip(selected = interestLevel == k, onClick = { interestLevel = k }, label = { Text(lbl) })
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Emerald.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("${offer.tierLabel} : ${formatFcfa(offer.initialFeeFcfa)} initiaux + ${formatFcfa(offer.monthlyFeeFcfa)}/mois", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Commission estimée : ${formatFcfa(offer.commissionActivationFcfa)} (+ ${formatFcfa(offer.loyaltyBonusM3Fcfa)} bonus M3)", color = AmberGold, fontSize = 12.sp)
            }
        }

        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Observations terrain") }, minLines = 2, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                val norm = PythonBridge.normalizeCiPhone(phone)
                val lead = ProspectLead(
                    id = "local-${System.currentTimeMillis()}",
                    agentId = agent?.id.orEmpty(),
                    createdByAgentId = agent?.id.orEmpty(),
                    establishmentName = estName.trim(),
                    managerName = managerName.trim(),
                    phone = phone.trim(),
                    normalizedPhone = norm,
                    whatsapp = whatsapp.trim().ifBlank { phone.trim() },
                    commune = commune.trim(),
                    quartier = quartier.trim(),
                    landmark = landmark.trim(),
                    latitude = lat,
                    longitude = lon,
                    businessTypes = offer.services,
                    servicesCount = offer.servicesCount,
                    currentTool = currentTool,
                    interestLevel = interestLevel,
                    status = "a_visiter",
                    trialOption = trialOption,
                    initialFeeFcfa = offer.initialFeeFcfa,
                    monthlyFeeFcfa = offer.monthlyFeeFcfa,
                    commissionFcfa = offer.commissionActivationFcfa,
                    loyaltyBonusM3Fcfa = offer.loyaltyBonusM3Fcfa,
                    notes = notes.trim(),
                    lastActionAt = Instant.now().toString(),
                    isOfflinePending = true,
                )
                onSave(lead, photoBytes)
            },
            enabled = estName.isNotBlank() && managerName.isNotBlank() && phone.isNotBlank() && (dupCheck?.hasDuplicate != true),
            colors = ButtonDefaults.buttonColors(containerColor = Emerald),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(if (dupCheck?.hasDuplicate == true) "Doublon bloqué" else "Enregistrer le prospect", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun LeadDetail360Screen(
    agent: ProspectAgent?,
    lead: ProspectLead,
    visits: List<ProspectVisit>,
    payments: List<ProspectPayment>,
    tickets: List<ProspectTicket>,
    onBack: () -> Unit,
    onUpdateLead: (ProspectLead) -> Unit,
    onAddVisit: (ProspectVisit) -> Unit,
    onSubmitPayment: (ProspectPayment, ByteArray?) -> Unit,
    onAddTicket: (ProspectTicket) -> Unit,
) {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    val offer = remember(lead.businessTypes, lead.trialOption) {
        PythonBridge.calculateOffer(lead.businessTypes, lead.trialOption, 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep),
    ) {
        Surface(color = SurfaceCard) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Retour", tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lead.establishmentName, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("${lead.managerName} • ${lead.commune}", color = TextMuted, fontSize = 12.sp)
                }
                StatusPill(leadStatusLabel(lead.status), statusColor(lead.status))
            }
        }

        TabRow(selectedTabIndex = tab, containerColor = SurfaceCard, contentColor = Emerald) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Infos", fontSize = 11.sp) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Visites/J1", fontSize = 11.sp) })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Contrat", fontSize = 11.sp) })
            Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Wave", fontSize = 11.sp) })
            Tab(selected = tab == 4, onClick = { tab = 4 }, text = { Text("SAV", fontSize = 11.sp) })
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (tab) {
                0 -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${lead.phone}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = Emerald)
                            Spacer(Modifier.width(4.dp))
                            Text("Appeler", fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                ContractPrinter.openWhatsApp(
                                    ctx,
                                    lead.whatsapp.ifBlank { lead.phone },
                                    "Bonjour ${lead.managerName}, c'est ${agent?.fullName ?: "votre conseiller"} de KEVIN TECH PRO (GESMAK) concernant ${lead.establishmentName}.",
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, tint = SkyBlue)
                            Spacer(Modifier.width(4.dp))
                            Text("WhatsApp", fontSize = 12.sp)
                        }
                        if (lead.latitude != null && lead.longitude != null) {
                            OutlinedButton(
                                onClick = {
                                    val gmm = Uri.parse("geo:${lead.latitude},${lead.longitude}?q=${lead.latitude},${lead.longitude}(${Uri.encode(lead.establishmentName)})")
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, gmm).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.Directions, contentDescription = null, tint = AmberGold)
                                Spacer(Modifier.width(4.dp))
                                Text("GPS", fontSize = 12.sp)
                            }
                        }
                    }

                    if (!lead.photoUrl.isNullOrBlank()) {
                        Image(
                            painter = rememberAsyncImagePainter(lead.photoUrl),
                            contentDescription = "Façade",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(12.dp)),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Formule : ${offer.tierLabel}", color = Emerald, fontWeight = FontWeight.Bold)
                            Text("Services : ${offer.servicesLabels.joinToString(", ")}", color = TextPrimary, fontSize = 13.sp)
                            Text("Frais initiaux : ${formatFcfa(lead.initialFeeFcfa)} • Mensualité : ${formatFcfa(lead.monthlyFeeFcfa)}", color = TextMuted, fontSize = 12.sp)
                            Text("Commission activation : ${formatFcfa(lead.commissionFcfa)} • Bonus M3 : ${formatFcfa(lead.loyaltyBonusM3Fcfa)}", color = AmberGold, fontSize = 12.sp)
                            if (lead.notes.isNotBlank()) Text("Notes : ${lead.notes}", color = TextMuted, fontSize = 12.sp)
                        }
                    }

                    Text("Faire avancer le statut :", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("a_visiter", "demo_faite", "attente_paiement", "a_relancer").forEach { code ->
                            FilterChip(
                                selected = lead.status == code,
                                onClick = { onUpdateLead(lead.copy(status = code, lastActionAt = Instant.now().toString())) },
                                label = { Text(leadStatusLabel(code), fontSize = 12.sp) },
                            )
                        }
                    }
                    Text("Note : les statuts 'Essai 14j actif' et 'Client actif' sont activés par la Direction après vérification.", color = TextMuted, fontSize = 11.sp)
                }

                1 -> {
                    // Check-list Installation & Formation Jour 1
                    val chkObj = remember(lead.checklistJson) {
                        runCatching { JSONObject(lead.checklistJson) }.getOrElse { JSONObject() }
                    }
                    val steps = listOf(
                        "compte" to "Compte GESMAK & accès remis au gérant",
                        "catalogue" to "Boissons, plats, menus ou chambres chargés",
                        "qr" to "QR codes tables / chambres générés et testés",
                        "recu" to "Test commande + encaissement + reçu réussi",
                        "formation" to "Personnel formé (caisse & serveurs)",
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(12.dp)),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Check-list Installation & Formation Jour 1", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            steps.forEach { (key, label) ->
                                val checked = chkObj.optBoolean(key, false)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        val next = JSONObject(chkObj.toString()).put(key, !checked)
                                        onUpdateLead(lead.copy(checklistJson = next.toString()))
                                    },
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { v ->
                                            val next = JSONObject(chkObj.toString()).put(key, v)
                                            onUpdateLead(lead.copy(checklistJson = next.toString()))
                                        },
                                    )
                                    Text(label, color = TextPrimary, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Ajouter une visite
                    var visitType by remember { mutableStateOf("prospection") }
                    var visitNotes by remember { mutableStateOf("") }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(12.dp)),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Enregistrer une visite / action terrain", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf("prospection", "demo", "installation", "formation", "suivi", "relance").forEach { vt ->
                                    FilterChip(selected = visitType == vt, onClick = { visitType = vt }, label = { Text(vt, fontSize = 11.sp) })
                                }
                            }
                            OutlinedTextField(value = visitNotes, onValueChange = { visitNotes = it }, label = { Text("Compte-rendu") }, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = {
                                    onAddVisit(
                                        ProspectVisit(
                                            id = "local-v-${System.currentTimeMillis()}",
                                            leadId = lead.id,
                                            agentId = agent?.id.orEmpty(),
                                            visitType = visitType,
                                            outcome = "realisee",
                                            notes = visitNotes.trim(),
                                            visitedAt = Instant.now().toString(),
                                        ),
                                    )
                                    visitNotes = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Enregistrer la visite")
                            }
                        }
                    }

                    visits.forEach { v ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceElevated,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("${v.visitType.uppercase()} • ${v.visitedAt?.take(10) ?: "Aujourd'hui"}", color = SkyBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                if (v.notes.isNotBlank()) Text(v.notes, color = TextPrimary, fontSize = 12.sp)
                            }
                        }
                    }
                }

                2 -> {
                    // Signature tactile + Contrat PDF / WhatsApp
                    val strokes = remember { mutableStateListOf<List<Offset>>() }
                    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCard,
                        modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(12.dp)),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Signature tactile du Gérant (« Lu et approuvé »)", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                                    .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = { offset -> currentStroke = listOf(offset) },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                currentStroke = currentStroke + change.position
                                            },
                                            onDragEnd = {
                                                if (currentStroke.isNotEmpty()) strokes.add(currentStroke)
                                                currentStroke = emptyList()
                                            },
                                        )
                                    },
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val all = strokes + if (currentStroke.isNotEmpty()) listOf(currentStroke) else emptyList()
                                    all.forEach { pts ->
                                        if (pts.size > 1) {
                                            val path = Path().apply {
                                                moveTo(pts.first().x, pts.first().y)
                                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                                            }
                                            drawPath(path, Color(0xFF0F172A), style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { strokes.clear(); currentStroke = emptyList() }) {
                                    Text("Effacer", color = CoralRed)
                                }
                                Button(
                                    onClick = {
                                        val b64 = renderSignatureToBase64(strokes)
                                        onUpdateLead(
                                            lead.copy(
                                                contractSignatureB64 = b64,
                                                contractSignedAt = Instant.now().toString(),
                                            ),
                                        )
                                    },
                                    enabled = strokes.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Valider signature")
                                }
                            }
                            if (!lead.contractSignedAt.isNullOrBlank()) {
                                Text("Contrat signé le ${lead.contractSignedAt.take(10)}", color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val html = PythonBridge.generateContractHtml(
                                    lead,
                                    offer,
                                    agent,
                                    lead.contractSignatureB64.orEmpty(),
                                )
                                ContractPrinter.printContractHtml(ctx, html, "Contrat_${lead.establishmentName}")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SkyBlue),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, tint = BgDeep)
                            Spacer(Modifier.width(4.dp))
                            Text("PDF / Imprimer", color = BgDeep, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                val txt = PythonBridge.generateContractText(lead, offer, agent)
                                ContractPrinter.openWhatsApp(ctx, lead.whatsapp.ifBlank { lead.phone }, txt)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("WhatsApp", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                3 -> {
                    // Paiements Wave officiels
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AmberGold.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth().border(1.dp, AmberGold, RoundedCornerShape(12.dp)),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("RÈGLE PAIEMENT OFFICIEL WAVE", color = AmberGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(KtpConstants.OFFICIAL_WAVE_LABEL, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Le client doit payer lui-même sur ce numéro Wave officiel et jamais en espèces au commercial.", color = TextMuted, fontSize = 11.sp)
                        }
                    }

                    var payKind by remember { mutableStateOf("activation") }
                    var amountInput by remember(payKind, offer) {
                        mutableStateOf(
                            when (payKind) {
                                "acompte_essai_b" -> "10000"
                                "renouvellement" -> offer.monthlyFeeFcfa.toString()
                                else -> offer.totalDueAtActivationFcfa.toString()
                            },
                        )
                    }
                    var waveRef by remember { mutableStateOf("") }
                    var proofNote by remember { mutableStateOf("") }
                    var proofBytes by remember { mutableStateOf<ByteArray?>(null) }

                    val proofLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                        if (uri != null) {
                            runCatching { ctx.contentResolver.openInputStream(uri)?.use { proofBytes = it.readBytes() } }
                        }
                    }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "acompte_essai_b" to "Acompte Opt B (10k)",
                            "activation" to "Activation Initiaux+M1",
                            "renouvellement" to "Renouvellement",
                            "upsell" to "Ajout Service",
                        ).forEach { (k, lbl) ->
                            FilterChip(selected = payKind == k, onClick = { payKind = k }, label = { Text(lbl, fontSize = 11.sp) })
                        }
                    }

                    OutlinedTextField(value = amountInput, onValueChange = { amountInput = it.filter { c -> c.isDigit() } }, label = { Text("Montant payé (F CFA)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = waveRef, onValueChange = { waveRef = it }, label = { Text("ID / Référence transaction Wave *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = proofNote, onValueChange = { proofNote = it }, label = { Text("Note pour la Direction") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    OutlinedButton(onClick = { proofLauncher.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (proofBytes != null) "Capture Wave jointe (${proofBytes!!.size / 1024} Ko)" else "Joindre capture d'écran Wave")
                    }

                    Button(
                        onClick = {
                            onSubmitPayment(
                                ProspectPayment(
                                    id = "local-p-${System.currentTimeMillis()}",
                                    leadId = lead.id,
                                    agentId = agent?.id.orEmpty(),
                                    paymentKind = payKind,
                                    amountFcfa = amountInput.toIntOrNull() ?: 0,
                                    waveReference = waveRef.trim(),
                                    proofNote = proofNote.trim(),
                                    status = "pending",
                                    submittedAt = Instant.now().toString(),
                                ),
                                proofBytes,
                            )
                            waveRef = ""
                            proofNote = ""
                            proofBytes = null
                        },
                        enabled = waveRef.isNotBlank() && (amountInput.toIntOrNull() ?: 0) > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Soumettre à la Direction KEVIN TECH PRO", fontWeight = FontWeight.Bold)
                    }

                    payments.forEach { p ->
                        Surface(shape = RoundedCornerShape(10.dp), color = SurfaceElevated, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("${formatFcfa(p.amountFcfa)} • ${p.paymentKind}", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("Réf Wave : ${p.waveReference}", color = TextMuted, fontSize = 11.sp)
                                }
                                StatusPill(p.status, statusColor(p.status))
                            }
                        }
                    }
                }

                4 -> {
                    var category by remember { mutableStateOf("support") }
                    var title by remember { mutableStateOf("") }
                    var desc by remember { mutableStateOf("") }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("support", "upsell_service", "formation", "materiel", "renouvellement").forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c, fontSize = 11.sp) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Objet du ticket *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Détails") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onAddTicket(
                                ProspectTicket(
                                    id = "local-t-${System.currentTimeMillis()}",
                                    leadId = lead.id,
                                    agentId = agent?.id.orEmpty(),
                                    category = category,
                                    priority = "normale",
                                    title = title.trim(),
                                    description = desc.trim(),
                                    status = "open",
                                    createdAt = Instant.now().toString(),
                                ),
                            )
                            title = ""
                            desc = ""
                        },
                        enabled = title.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Envoyer ticket au support KTP")
                    }

                    tickets.forEach { t ->
                        Surface(shape = RoundedCornerShape(10.dp), color = SurfaceElevated, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("${t.category} • ${t.description}", color = TextMuted, fontSize = 11.sp)
                                }
                                StatusPill(t.status, statusColor(t.status))
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun tryGetBestLocation(ctx: Context): Location? {
    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val gps = runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
    val net = runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
    return when {
        gps != null && net != null -> if (gps.time > net.time) gps else net
        gps != null -> gps
        else -> net
    }
}

private fun renderSignatureToBase64(strokes: List<List<Offset>>): String {
    val bmp = Bitmap.createBitmap(600, 220, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    canvas.drawColor(android.graphics.Color.WHITE)
    val paint = Paint().apply {
        color = android.graphics.Color.BLACK
        strokeWidth = 6f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }
    strokes.forEach { pts ->
        if (pts.size > 1) {
            val path = android.graphics.Path()
            path.moveTo(pts.first().x.coerceIn(0f, 599f), pts.first().y.coerceIn(0f, 219f))
            pts.drop(1).forEach { path.lineTo(it.x.coerceIn(0f, 599f), it.y.coerceIn(0f, 219f)) }
            canvas.drawPath(path, paint)
        }
    }
    val out = ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}

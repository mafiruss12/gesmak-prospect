package com.gesmak.prospect.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.gesmak.prospect.data.PendingSyncAction
import com.gesmak.prospect.data.ProspectAgent
import com.gesmak.prospect.data.ProspectCommission
import com.gesmak.prospect.data.ProspectLead
import com.gesmak.prospect.data.ProspectPayment
import com.gesmak.prospect.data.ProspectTicket
import com.gesmak.prospect.data.ProspectVisit
import com.gesmak.prospect.data.SessionData
import com.gesmak.prospect.data.SessionStore
import com.gesmak.prospect.data.SupabaseAuth
import com.gesmak.prospect.data.SupabaseProspectApi
import com.gesmak.prospect.ui.screens.AuthScreen
import com.gesmak.prospect.ui.screens.CommissionsDirectionScreen
import com.gesmak.prospect.ui.screens.DashboardScreen
import com.gesmak.prospect.ui.screens.DemoSimulatorScreen
import com.gesmak.prospect.ui.screens.ProfileSettingsScreen
import com.gesmak.prospect.ui.screens.ProspectsScreen
import com.gesmak.prospect.ui.theme.BgDeep
import com.gesmak.prospect.ui.theme.ProspectTheme
import com.gesmak.prospect.ui.theme.SurfaceCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

@Composable
fun ProspectApp() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { SessionStore(ctx) }
    val auth = remember { SupabaseAuth() }
    val api = remember { SupabaseProspectApi() }
    val snackbar = remember { SnackbarHostState() }

    var session by remember { mutableStateOf<SessionData?>(null) }
    var initialized by remember { mutableStateOf(false) }
    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    var agent by remember { mutableStateOf<ProspectAgent?>(null) }
    var allAgents by remember { mutableStateOf<List<ProspectAgent>>(emptyList()) }
    var leads by remember { mutableStateOf<List<ProspectLead>>(emptyList()) }
    var visits by remember { mutableStateOf<List<ProspectVisit>>(emptyList()) }
    var payments by remember { mutableStateOf<List<ProspectPayment>>(emptyList()) }
    var commissions by remember { mutableStateOf<List<ProspectCommission>>(emptyList()) }
    var tickets by remember { mutableStateOf<List<ProspectTicket>>(emptyList()) }
    var pendingCount by remember { mutableIntStateOf(0) }
    var lastSyncMs by remember { mutableStateOf(0L) }
    var isSyncing by remember { mutableStateOf(false) }

    var currentTab by remember { mutableIntStateOf(0) }
    var prospectStatusFilter by remember { mutableStateOf<String?>(null) }
    var selectedLead by remember { mutableStateOf<ProspectLead?>(null) }
    var showCreateForm by remember { mutableStateOf(false) }
    var prefillServices by remember { mutableStateOf(listOf("maquis")) }
    var prefillTrialOption by remember { mutableStateOf("A") }
    var demoInitialTab by remember { mutableIntStateOf(0) }
    var commInitialTab by remember { mutableIntStateOf(0) }

    suspend fun syncAndRefresh(activeSession: SessionData) {
        if (isSyncing) return
        isSyncing = true
        try {
            var token = activeSession.accessToken
            val ref = withContext(Dispatchers.IO) { auth.refreshSession(activeSession.refreshToken) }
            if (ref.ok && ref.session != null) {
                token = ref.session.accessToken
                session = ref.session
                store.saveSession(ref.session)
            }

            // 1. Pousser d'abord la file d'attente hors-ligne
            val pending = store.loadPending()
            val remaining = mutableListOf<PendingSyncAction>()
            for (item in pending) {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val obj = org.json.JSONObject(item.payloadJson)
                        when (item.kind) {
                            "upsert_lead" -> api.upsertLead(token, SessionStore.jsonToLead(obj))
                            "add_visit" -> api.createVisit(token, SessionStore.jsonToVisit(obj))
                            "submit_payment" -> api.submitPayment(token, SessionStore.jsonToPayment(obj))
                            "add_ticket" -> api.createTicket(token, SessionStore.jsonToTicket(obj))
                            else -> Unit
                        }
                    }.isSuccess
                }
                if (!ok) remaining.add(item.copy(attempts = item.attempts + 1))
            }
            store.savePending(remaining)
            pendingCount = remaining.size

            // 2. Charger en parallèle depuis Supabase
            withContext(Dispatchers.IO) {
                coroutineScope {
                    val agDef = async {
                        api.ensureOrFetchAgent(
                            token,
                            activeSession.userId,
                            activeSession.email.substringBefore("@"),
                            activeSession.email.substringBefore("@"),
                        )
                    }
                    val allAgDef = async { runCatching { api.fetchAllAgents(token) }.getOrDefault(emptyList()) }
                    val leadsDef = async { api.fetchLeads(token) }
                    val visitsDef = async { api.fetchVisits(token) }
                    val paysDef = async { api.fetchPayments(token) }
                    val commsDef = async { api.fetchCommissions(token) }
                    val tixDef = async { api.fetchTickets(token) }

                    val loadedAgent = agDef.await()
                    val loadedAllAgents = allAgDef.await()
                    val loadedLeads = leadsDef.await()
                    val loadedVisits = visitsDef.await()
                    val loadedPays = paysDef.await()
                    val loadedComms = commsDef.await()
                    val loadedTix = tixDef.await()

                    if (loadedAgent != null) {
                        agent = loadedAgent
                        store.saveAgent(loadedAgent)
                    }
                    allAgents = loadedAllAgents
                    leads = loadedLeads
                    visits = loadedVisits
                    payments = loadedPays
                    commissions = loadedComms
                    tickets = loadedTix
                    store.saveAllData(loadedLeads, loadedVisits, loadedPays, loadedComms, loadedTix, loadedAllAgents)
                    val nowMs = System.currentTimeMillis()
                    lastSyncMs = nowMs
                    store.saveLastSync(nowMs)
                }
            }
        } catch (_: Exception) {
            // Mode hors-ligne conservé silencieusement avec les données locales
        } finally {
            isSyncing = false
        }
    }

    LaunchedEffect(Unit) {
        val savedSession = store.loadSession()
        agent = store.loadAgent()
        allAgents = store.loadAllAgents()
        leads = store.loadLeads()
        visits = store.loadVisits()
        payments = store.loadPayments()
        commissions = store.loadCommissions()
        tickets = store.loadTickets()
        pendingCount = store.loadPending().size
        lastSyncMs = store.loadLastSync()
        session = savedSession
        initialized = true
        if (savedSession != null) {
            syncAndRefresh(savedSession)
        }
    }

    ProspectTheme {
        if (!initialized) {
            Box(modifier = Modifier)
            return@ProspectTheme
        }

        if (session == null) {
            AuthScreen(
                loading = authLoading,
                errorText = authError,
                onSignIn = { login, pass ->
                    scope.launch {
                        authLoading = true
                        authError = null
                        val res = withContext(Dispatchers.IO) { auth.signIn(login, pass) }
                        authLoading = false
                        if (res.ok && res.session != null) {
                            session = res.session
                            store.saveSession(res.session)
                            syncAndRefresh(res.session)
                        } else {
                            authError = res.error ?: "Connexion refusée."
                        }
                    }
                },
                onSignUp = { fullName, phone, commune, pass ->
                    scope.launch {
                        authLoading = true
                        authError = null
                        val res = withContext(Dispatchers.IO) { auth.signUp(phone, pass, fullName) }
                        if (res.ok && res.session != null) {
                            val s = res.session
                            session = s
                            store.saveSession(s)
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    val ag = api.ensureOrFetchAgent(s.accessToken, s.userId, fullName, phone)
                                    if (ag != null) {
                                        api.updateAgentProfile(
                                            s.accessToken,
                                            ag.copy(
                                                fullName = fullName,
                                                phone = phone,
                                                whatsapp = phone,
                                                wavePhone = phone,
                                                zoneCommune = commune,
                                                contractAcceptedAt = Instant.now().toString(),
                                            ),
                                        )
                                    }
                                }
                            }
                            syncAndRefresh(s)
                        } else {
                            authError = res.error ?: "Inscription impossible."
                        }
                        authLoading = false
                    }
                },
            )
            return@ProspectTheme
        }

        Scaffold(
            containerColor = BgDeep,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                NavigationBar(containerColor = SurfaceCard) {
                    NavigationBarItem(
                        selected = currentTab == 0,
                        onClick = { currentTab = 0; selectedLead = null; showCreateForm = false },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("Accueil", fontSize = 10.sp) },
                    )
                    NavigationBarItem(
                        selected = currentTab == 1,
                        onClick = { currentTab = 1 },
                        icon = { Icon(Icons.Default.People, contentDescription = null) },
                        label = { Text("Prospects", fontSize = 10.sp) },
                    )
                    NavigationBarItem(
                        selected = currentTab == 2,
                        onClick = { currentTab = 2; selectedLead = null; showCreateForm = false },
                        icon = { Icon(Icons.Default.Star, contentDescription = null) },
                        label = { Text("Démo/Tarif", fontSize = 10.sp) },
                    )
                    NavigationBarItem(
                        selected = currentTab == 3,
                        onClick = { currentTab = 3; selectedLead = null; showCreateForm = false },
                        icon = { Icon(Icons.Default.Payments, contentDescription = null) },
                        label = { Text(if (agent?.isSupervisorOrAdmin == true) "Direction" else "Gains", fontSize = 10.sp) },
                    )
                    NavigationBarItem(
                        selected = currentTab == 4,
                        onClick = { currentTab = 4; selectedLead = null; showCreateForm = false },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text("Profil", fontSize = 10.sp) },
                    )
                }
            },
        ) { padding ->
            Box(modifier = Modifier.padding(padding)) {
                when (currentTab) {
                    0 -> DashboardScreen(
                        agent = agent,
                        leads = leads,
                        payments = payments,
                        commissions = commissions,
                        pendingSyncCount = pendingCount,
                        isSyncing = isSyncing,
                        onSyncNow = { scope.launch { session?.let { syncAndRefresh(it) } } },
                        onNewProspect = {
                            prefillServices = listOf("maquis")
                            prefillTrialOption = "A"
                            showCreateForm = true
                            currentTab = 1
                        },
                        onOpenDemo = { demoInitialTab = 0; currentTab = 2 },
                        onOpenSimulator = { demoInitialTab = 1; currentTab = 2 },
                        onOpenProspects = { filter ->
                            prospectStatusFilter = filter
                            selectedLead = null
                            showCreateForm = false
                            currentTab = 1
                        },
                        onOpenLead = { l ->
                            selectedLead = l
                            showCreateForm = false
                            currentTab = 1
                        },
                        onOpenDirection = { commInitialTab = 1; currentTab = 3 },
                    )

                    1 -> ProspectsScreen(
                        agent = agent,
                        leads = leads,
                        visits = visits,
                        payments = payments,
                        tickets = tickets,
                        initialStatusFilter = prospectStatusFilter,
                        selectedLead = selectedLead,
                        showCreateForm = showCreateForm,
                        prefillServices = prefillServices,
                        prefillTrialOption = prefillTrialOption,
                        onSelectLead = { selectedLead = it },
                        onSetCreateForm = { showCreateForm = it },
                        onSaveLead = { lead, photoBytes ->
                            scope.launch {
                                val s = session ?: return@launch
                                var toSave = lead
                                val uploaded = withContext(Dispatchers.IO) {
                                    runCatching {
                                        if (photoBytes != null) {
                                            val url = api.uploadImageBytes(s.accessToken, photoBytes, "prospect-facades")
                                            toSave = toSave.copy(photoUrl = url)
                                        }
                                        api.upsertLead(s.accessToken, toSave)
                                    }
                                }
                                uploaded.onSuccess { saved ->
                                    leads = listOf(saved) + leads.filterNot { it.id == saved.id || it.id == lead.id }
                                    selectedLead = if (selectedLead?.id == lead.id) saved else selectedLead
                                    store.saveAllData(leads, visits, payments, commissions, tickets, allAgents)
                                    snackbar.showSnackbar("Prospect synchronisé.")
                                }.onFailure { err ->
                                    val msg = err.message.orEmpty()
                                    if (msg.contains("DOUBLON_PROSPECT")) {
                                        snackbar.showSnackbar(msg)
                                    } else {
                                        leads = listOf(toSave.copy(isOfflinePending = true)) + leads.filterNot { it.id == toSave.id }
                                        store.enqueuePending(PendingSyncAction(toSave.id, "upsert_lead", SessionStore.leadToJson(toSave).toString()))
                                        pendingCount = store.loadPending().size
                                        store.saveAllData(leads, visits, payments, commissions, tickets, allAgents)
                                        snackbar.showSnackbar("Enregistré hors-ligne (synchronisation auto au retour du réseau).")
                                    }
                                }
                            }
                        },
                        onAddVisit = { visit ->
                            scope.launch {
                                val s = session ?: return@launch
                                val res = withContext(Dispatchers.IO) { runCatching { api.createVisit(s.accessToken, visit) } }
                                res.onSuccess { saved ->
                                    visits = listOf(saved) + visits
                                    store.saveAllData(leads, visits, payments, commissions, tickets, allAgents)
                                    snackbar.showSnackbar("Visite enregistrée.")
                                }.onFailure {
                                    visits = listOf(visit) + visits
                                    store.enqueuePending(PendingSyncAction(visit.id, "add_visit", SessionStore.visitToJson(visit).toString()))
                                    pendingCount = store.loadPending().size
                                    snackbar.showSnackbar("Visite enregistrée hors-ligne.")
                                }
                            }
                        },
                        onSubmitPayment = { pay, proofBytes ->
                            scope.launch {
                                val s = session ?: return@launch
                                var toSave = pay
                                val res = withContext(Dispatchers.IO) {
                                    runCatching {
                                        if (proofBytes != null) {
                                            val url = api.uploadImageBytes(s.accessToken, proofBytes, "wave-proofs")
                                            toSave = toSave.copy(proofUrl = url)
                                        }
                                        api.submitPayment(s.accessToken, toSave)
                                    }
                                }
                                res.onSuccess { saved ->
                                    payments = listOf(saved) + payments
                                    store.saveAllData(leads, visits, payments, commissions, tickets, allAgents)
                                    snackbar.showSnackbar("Preuve Wave transmise à la Direction.")
                                }.onFailure {
                                    payments = listOf(toSave) + payments
                                    store.enqueuePending(PendingSyncAction(toSave.id, "submit_payment", SessionStore.paymentToJson(toSave).toString()))
                                    pendingCount = store.loadPending().size
                                    snackbar.showSnackbar("Preuve sauvegardée hors-ligne.")
                                }
                            }
                        },
                        onAddTicket = { t ->
                            scope.launch {
                                val s = session ?: return@launch
                                val res = withContext(Dispatchers.IO) { runCatching { api.createTicket(s.accessToken, t) } }
                                res.onSuccess { saved ->
                                    tickets = listOf(saved) + tickets
                                    snackbar.showSnackbar("Ticket envoyé.")
                                }.onFailure {
                                    tickets = listOf(t) + tickets
                                    store.enqueuePending(PendingSyncAction(t.id, "add_ticket", SessionStore.ticketToJson(t).toString()))
                                    pendingCount = store.loadPending().size
                                    snackbar.showSnackbar("Ticket sauvegardé hors-ligne.")
                                }
                            }
                        },
                    )

                    2 -> DemoSimulatorScreen(
                        initialTab = demoInitialTab,
                        onCreateLeadFromSimulation = { svcs, opt ->
                            prefillServices = svcs
                            prefillTrialOption = opt
                            showCreateForm = true
                            currentTab = 1
                        },
                    )

                    3 -> CommissionsDirectionScreen(
                        agent = agent,
                        allAgents = allAgents,
                        leads = leads,
                        payments = payments,
                        commissions = commissions,
                        initialTab = commInitialTab,
                        onApprovePayment = { payId, note ->
                            scope.launch {
                                val s = session ?: return@launch
                                val res = withContext(Dispatchers.IO) { runCatching { api.approvePaymentAndActivate(s.accessToken, payId, note) } }
                                res.onSuccess {
                                    snackbar.showSnackbar("Paiement validé, compte GESMAK activé & commission créditée !")
                                    syncAndRefresh(s)
                                }.onFailure { snackbar.showSnackbar(it.message ?: "Erreur validation") }
                            }
                        },
                        onRejectPayment = { payId, note ->
                            scope.launch {
                                val s = session ?: return@launch
                                val res = withContext(Dispatchers.IO) { runCatching { api.rejectPayment(s.accessToken, payId, note) } }
                                res.onSuccess {
                                    snackbar.showSnackbar("Paiement rejeté.")
                                    syncAndRefresh(s)
                                }.onFailure { snackbar.showSnackbar(it.message ?: "Erreur") }
                            }
                        },
                        onActivateTrial14d = { leadId ->
                            scope.launch {
                                val s = session ?: return@launch
                                val res = withContext(Dispatchers.IO) { runCatching { api.activateTrial14Days(s.accessToken, leadId) } }
                                res.onSuccess {
                                    snackbar.showSnackbar("Essai 14 jours ouvert sur GESMAK !")
                                    syncAndRefresh(s)
                                }.onFailure { snackbar.showSnackbar(it.message ?: "Erreur ouverture essai") }
                            }
                        },
                        onPayCommission = { commId, waveRef ->
                            scope.launch {
                                val s = session ?: return@launch
                                val res = withContext(Dispatchers.IO) { runCatching { api.payCommission(s.accessToken, commId, waveRef) } }
                                res.onSuccess {
                                    snackbar.showSnackbar("Commission marquée payée !")
                                    syncAndRefresh(s)
                                }.onFailure { snackbar.showSnackbar(it.message ?: "Erreur") }
                            }
                        },
                        onReassignLead = { leadId, newAgentId, reason ->
                            scope.launch {
                                val s = session ?: return@launch
                                val res = withContext(Dispatchers.IO) { runCatching { api.reassignLead(s.accessToken, leadId, newAgentId, reason) } }
                                res.onSuccess {
                                    snackbar.showSnackbar("Prospect réattribué (journalisé).")
                                    syncAndRefresh(s)
                                }.onFailure { snackbar.showSnackbar(it.message ?: "Erreur") }
                            }
                        },
                        onReleaseExpired = {
                            scope.launch {
                                val s = session ?: return@launch
                                val res = withContext(Dispatchers.IO) { runCatching { api.releaseExpiredLeads(s.accessToken) } }
                                res.onSuccess { count ->
                                    snackbar.showSnackbar("$count prospect(s) inactif(s) >14j libéré(s).")
                                    syncAndRefresh(s)
                                }.onFailure { snackbar.showSnackbar(it.message ?: "Erreur") }
                            }
                        },
                    )

                    4 -> ProfileSettingsScreen(
                        agent = agent,
                        pendingSyncCount = pendingCount,
                        lastSyncMs = lastSyncMs,
                        onSaveProfile = { updated ->
                            scope.launch {
                                val s = session ?: return@launch
                                val res = withContext(Dispatchers.IO) { runCatching { api.updateAgentProfile(s.accessToken, updated) } }
                                res.onSuccess {
                                    agent = it
                                    store.saveAgent(it)
                                    snackbar.showSnackbar("Profil mis à jour.")
                                }.onFailure { snackbar.showSnackbar(it.message ?: "Erreur sauvegarde") }
                            }
                        },
                        onSyncNow = { scope.launch { session?.let { syncAndRefresh(it) } } },
                        onSignOut = {
                            scope.launch {
                                store.saveSession(null)
                                session = null
                                agent = null
                            }
                        },
                    )
                }
            }
        }
    }
}

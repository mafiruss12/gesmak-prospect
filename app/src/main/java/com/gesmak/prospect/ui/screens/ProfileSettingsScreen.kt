package com.gesmak.prospect.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gesmak.prospect.BuildConfig
import com.gesmak.prospect.R
import com.gesmak.prospect.data.KtpConstants
import com.gesmak.prospect.data.ProspectAgent
import com.gesmak.prospect.data.RemoteProspectVersion
import com.gesmak.prospect.data.UpdateChecker
import com.gesmak.prospect.ui.theme.AmberGold
import com.gesmak.prospect.ui.theme.BgDeep
import com.gesmak.prospect.ui.theme.BorderSubtle
import com.gesmak.prospect.ui.theme.CoralRed
import com.gesmak.prospect.ui.theme.Emerald
import com.gesmak.prospect.ui.theme.SkyBlue
import com.gesmak.prospect.ui.theme.SurfaceCard
import com.gesmak.prospect.ui.theme.TextMuted
import com.gesmak.prospect.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProfileSettingsScreen(
    agent: ProspectAgent?,
    pendingSyncCount: Int,
    lastSyncMs: Long,
    onSaveProfile: (ProspectAgent) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val updater = remember { UpdateChecker(ctx) }

    var fullName by remember(agent) { mutableStateOf(agent?.fullName.orEmpty()) }
    var phone by remember(agent) { mutableStateOf(agent?.phone.orEmpty()) }
    var wavePhone by remember(agent) { mutableStateOf(agent?.wavePhone.orEmpty()) }
    var zone by remember(agent) { mutableStateOf(agent?.zoneCommune ?: "Abidjan") }

    var checkingUpdate by remember { mutableStateOf(false) }
    var remoteVer by remember { mutableStateOf<RemoteProspectVersion?>(null) }
    var updateMsg by remember { mutableStateOf<String?>(null) }
    var downloadPct by remember { mutableIntStateOf(-1) }

    val lastSyncLabel = remember(lastSyncMs) {
        if (lastSyncMs <= 0L) "Jamais"
        else SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date(lastSyncMs))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(BgDeep),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Mon Profil Commercial", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Nom complet") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Téléphone / WhatsApp") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = wavePhone, onValueChange = { wavePhone = it }, label = { Text("Numéro Wave (pour recevoir vos commissions)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = zone, onValueChange = { zone = it }, label = { Text("Zone / Commune") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (agent != null) {
                                onSaveProfile(
                                    agent.copy(
                                        fullName = fullName.trim(),
                                        phone = phone.trim(),
                                        whatsapp = phone.trim(),
                                        wavePhone = wavePhone.trim(),
                                        zoneCommune = zone.trim(),
                                    ),
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Enregistrer le profil", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Synchronisation & Mode Hors-Ligne", color = SkyBlue, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Opérations en attente d'envoi : $pendingSyncCount", color = if (pendingSyncCount == 0) Emerald else AmberGold, fontSize = 13.sp)
                    Text("Dernière synchronisation : $lastSyncLabel", color = TextMuted, fontSize = 12.sp)
                    OutlinedButton(onClick = onSyncNow, modifier = Modifier.fillMaxWidth()) {
                        Icon(if (pendingSyncCount == 0) Icons.Default.CloudDone else Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Synchroniser maintenant")
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Mise à jour APK In-App (OTA)", color = AmberGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Version installée : ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})", color = TextMuted, fontSize = 12.sp)
                    if (updateMsg != null) {
                        Text(updateMsg!!, color = TextPrimary, fontSize = 12.sp)
                    }
                    if (downloadPct in 0..100) {
                        LinearProgressIndicator(progress = { downloadPct / 100f }, modifier = Modifier.fillMaxWidth(), color = Emerald)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                checkingUpdate = true
                                updateMsg = "Vérification..."
                                scope.launch {
                                    val r = withContext(Dispatchers.IO) { updater.check() }
                                    checkingUpdate = false
                                    remoteVer = r
                                    updateMsg = when {
                                        r == null -> "Impossible de joindre le serveur de mise à jour."
                                        updater.isUpdateAvailable(r) -> "Nouvelle version disponible : ${r.versionName} — ${r.notes}"
                                        else -> "Vous utilisez déjà la dernière version."
                                    }
                                }
                            },
                            enabled = !checkingUpdate,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Vérifier MàJ", fontSize = 12.sp)
                        }
                        if (remoteVer != null && updater.isUpdateAvailable(remoteVer!!)) {
                            Button(
                                onClick = {
                                    if (!updater.canInstallPackages()) {
                                        updater.openInstallSettings()
                                        return@Button
                                    }
                                    scope.launch {
                                        downloadPct = 0
                                        runCatching {
                                            val file = withContext(Dispatchers.IO) {
                                                updater.downloadApk(remoteVer!!.apkUrl) { pct -> downloadPct = pct }
                                            }
                                            updater.installApk(file)
                                        }.onFailure { updateMsg = it.message }
                                        downloadPct = -1
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Installer", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceCard,
                modifier = Modifier.fillMaxWidth().border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.kevin_tech_pro_logo),
                        contentDescription = "KEVIN TECH PRO",
                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("GESMAK PROSPECT", color = TextPrimary, fontWeight = FontWeight.Bold)
                        Text("Créé par ${KtpConstants.FOUNDER} de ${KtpConstants.COMPANY}", color = TextMuted, fontSize = 12.sp)
                        Text("Tél / WhatsApp : ${KtpConstants.SUPPORT_DISPLAY}", color = Emerald, fontSize = 12.sp)
                        Text("Moteur : Kotlin Jetpack Compose + Python Chaquopy", color = SkyBlue, fontSize = 11.sp)
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Default.Logout, contentDescription = null, tint = CoralRed)
                Spacer(Modifier.width(6.dp))
                Text("Se déconnecter", color = CoralRed, fontWeight = FontWeight.Bold)
            }
        }
    }
}

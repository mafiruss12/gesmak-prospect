package com.gesmak.prospect.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gesmak.prospect.R
import com.gesmak.prospect.data.KtpConstants
import com.gesmak.prospect.ui.theme.AmberGold
import com.gesmak.prospect.ui.theme.BgDeep
import com.gesmak.prospect.ui.theme.BorderSubtle
import com.gesmak.prospect.ui.theme.CoralRed
import com.gesmak.prospect.ui.theme.Emerald
import com.gesmak.prospect.ui.theme.SurfaceCard
import com.gesmak.prospect.ui.theme.TextMuted
import com.gesmak.prospect.ui.theme.TextPrimary

@Composable
fun AuthScreen(
    loading: Boolean,
    errorText: String?,
    onSignIn: (login: String, pass: String) -> Unit,
    onSignUp: (fullName: String, phone: String, commune: String, pass: String) -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var commune by remember { mutableStateOf("Abidjan") }
    var showPass by remember { mutableStateOf(false) }
    var acceptedContract by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDeep)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.height(24.dp))
        Image(
            painter = painterResource(R.drawable.logo_circle),
            contentDescription = "GESMAK PROSPECT",
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(20.dp)),
        )
        Spacer(Modifier.height(12.dp))
        Text("GESMAK PROSPECT", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        Text(
            "${KtpConstants.COMPANY} • Force de vente & Direction",
            color = AmberGold,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(20.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                TabRow(selectedTabIndex = tab, containerColor = SurfaceCard, contentColor = Emerald) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Connexion") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Créer un compte") })
                }
                Spacer(Modifier.height(16.dp))

                if (tab == 1) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Nom et prénoms du commercial") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = commune,
                        onValueChange = { commune = it },
                        label = { Text("Zone / Commune de prospection") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                }

                OutlinedTextField(
                    value = login,
                    onValueChange = { login = it },
                    label = { Text("Téléphone (10 chiffres) ou E-mail") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Mot de passe") },
                    singleLine = true,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPass = !showPass }) {
                            Icon(
                                if (showPass) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Afficher",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                if (tab == 1) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { acceptedContract = !acceptedContract },
                    ) {
                        Checkbox(checked = acceptedContract, onCheckedChange = { acceptedContract = it })
                        Text(
                            "J'accepte le Contrat Commercial KEVIN TECH PRO (paiements Wave officiels uniquement, interdiction d'encaisser en espèces).",
                            color = TextMuted,
                            fontSize = 11.sp,
                        )
                    }
                }

                if (!errorText.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CoralRed.copy(alpha = 0.15f))
                            .padding(10.dp),
                    ) {
                        Text(errorText, color = CoralRed, fontSize = 12.sp)
                    }
                }

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (tab == 0) onSignIn(login, password)
                        else onSignUp(fullName, login, commune, password)
                    },
                    enabled = !loading && (tab == 0 || acceptedContract),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = BgDeep, strokeWidth = 2.dp)
                    } else {
                        Text(
                            if (tab == 0) "Se connecter" else "Ouvrir mon compte commercial",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "${KtpConstants.FOUNDER} • ${KtpConstants.SUPPORT_DISPLAY}",
            color = TextMuted,
            fontSize = 11.sp,
        )
    }
}

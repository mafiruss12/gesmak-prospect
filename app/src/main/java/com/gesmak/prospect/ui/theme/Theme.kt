package com.gesmak.prospect.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val BgDeep = Color(0xFF091322)
val SurfaceCard = Color(0xFF111E33)
val SurfaceElevated = Color(0xFF172742)
val Emerald = Color(0xFF10B981)
val EmeraldDark = Color(0xFF065F46)
val AmberGold = Color(0xFFF59E0B)
val CoralRed = Color(0xFFEF4444)
val SkyBlue = Color(0xFF38BDF8)
val VioletSoft = Color(0xFFA78BFA)
val TextPrimary = Color(0xFFF8FAFC)
val TextMuted = Color(0xFF94A3B8)
val BorderSubtle = Color(0xFF233554)

private val DarkScheme = darkColorScheme(
    primary = Emerald,
    onPrimary = Color(0xFF032319),
    secondary = AmberGold,
    onSecondary = Color(0xFF1E1300),
    background = BgDeep,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextMuted,
    error = CoralRed,
)

@Composable
fun ProspectTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        content = content,
    )
}

@Composable
fun StatusPill(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

fun statusColor(code: String): Color = when (code) {
    "client_actif", "approved", "paid", "resolved" -> Emerald
    "essai_actif", "validated_to_pay", "in_progress" -> SkyBlue
    "attente_paiement", "pending", "pending_validation", "demo_faite" -> AmberGold
    "expire", "rejected", "cancelled" -> CoralRed
    "a_relancer" -> VioletSoft
    else -> TextMuted
}

@Composable
fun KpiTile(
    title: String,
    value: String,
    subtitle: String = "",
    accent: Color = Emerald,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = SurfaceCard,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(title, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Text(value, color = accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = TextMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun SectionTitle(title: String, actionText: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        if (!actionText.isNullOrBlank() && onAction != null) {
            androidx.compose.material3.TextButton(onClick = onAction) {
                Text(actionText, color = Emerald, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

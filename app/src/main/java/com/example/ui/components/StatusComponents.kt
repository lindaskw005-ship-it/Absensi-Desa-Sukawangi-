package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AttendanceStatus
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusDinasLuar
import com.example.ui.theme.StatusDinasLuarBg
import com.example.ui.theme.StatusHadir
import com.example.ui.theme.StatusHadirBg
import com.example.ui.theme.StatusIzin
import com.example.ui.theme.StatusIzinBg
import com.example.ui.theme.StatusSakit
import com.example.ui.theme.StatusSakitBg
import com.example.ui.theme.StatusTerlambat
import com.example.ui.theme.StatusTerlambatBg

fun statusColors(status: AttendanceStatus): Pair<Color, Color> = when (status) {
    AttendanceStatus.HADIR -> StatusHadir to StatusHadirBg
    AttendanceStatus.TERLAMBAT -> StatusTerlambat to StatusTerlambatBg
    AttendanceStatus.IZIN -> StatusIzin to StatusIzinBg
    AttendanceStatus.SAKIT -> StatusSakit to StatusSakitBg
    AttendanceStatus.DINAS_LUAR -> StatusDinasLuar to StatusDinasLuarBg
}

@Composable
fun StatusBadge(
    status: AttendanceStatus,
    modifier: Modifier = Modifier
) {
    val (fg, bg) = statusColors(status)
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = status.label,
            color = fg,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun VerificationBadge(verified: Boolean, modifier: Modifier = Modifier) {
    val bg = if (verified) StatusHadirBg else MaterialTheme.colorScheme.surfaceVariant
    val fg = if (verified) StatusHadir else MaterialTheme.colorScheme.onSurfaceVariant
    val icon = if (verified) Icons.Filled.CheckCircle else Icons.Filled.Schedule
    val label = if (verified) "Terverifikasi" else "Menunggu"
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1
            )
        }
    }
}

@Composable
fun GeofenceRadar(
    distanceMeters: Double?,
    radiusMeters: Double,
    inRadius: Boolean,
    modifier: Modifier = Modifier
) {
    val ringColor = when {
        distanceMeters == null -> MaterialTheme.colorScheme.outline
        inRadius -> StatusHadir
        else -> StatusDanger
    }
    val fillTint = when {
        distanceMeters == null -> MaterialTheme.colorScheme.surfaceVariant
        inRadius -> StatusHadirBg.copy(alpha = 0.55f)
        else -> StatusDangerBg.copy(alpha = 0.55f)
    }
    val ratio = if (distanceMeters == null) 0.5f else (distanceMeters / radiusMeters).toFloat().coerceIn(0.1f, 0.92f)

    Box(
        modifier = modifier.size(116.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f - 4.dp.toPx()

            drawCircle(color = fillTint, radius = maxR, center = center)
            drawCircle(
                color = ringColor.copy(alpha = 0.35f),
                radius = maxR,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = ringColor.copy(alpha = 0.25f),
                radius = maxR * 0.66f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = ringColor.copy(alpha = 0.18f),
                radius = maxR * 0.33f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            // Center Kantor Desa dot
            drawCircle(
                color = ringColor,
                radius = 5.dp.toPx(),
                center = center
            )
            // User marker relative to office radius
            if (distanceMeters != null) {
                val userOffset = Offset(center.x + (maxR * ratio * 0.72f), center.y - (maxR * ratio * 0.42f))
                drawCircle(color = Color.White, radius = 8.dp.toPx(), center = userOffset)
                drawCircle(color = ringColor, radius = 5.5.dp.toPx(), center = userOffset)
            }
        }
        Icon(
            imageVector = if (distanceMeters == null || inRadius) Icons.Filled.LocationOn else Icons.Filled.Warning,
            contentDescription = null,
            tint = ringColor,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .size(20.dp)
        )
    }
}

@Composable
fun MetricStatCard(
    label: String,
    value: String,
    accent: Color,
    container: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = container,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMono,
                    fontSize = 22.sp
                ),
                color = accent
            )
        }
    }
}

@Composable
fun InfoChipRow(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

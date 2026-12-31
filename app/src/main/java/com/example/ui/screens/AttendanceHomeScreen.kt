package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.GpsReading
import com.example.data.LocationHelper
import com.example.data.OfficeConfig
import com.example.data.SukawangiRepository
import com.example.data.UserProfile
import com.example.ui.components.GeofenceRadar
import com.example.ui.components.StatusBadge
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusHadir
import com.example.ui.theme.StatusHadirBg
import kotlinx.coroutines.delay

@Composable
fun AttendanceHomeScreen(
    profile: UserProfile,
    officeConfig: OfficeConfig,
    todayRecord: AttendanceRecord?,
    gpsReading: GpsReading?,
    isFetchingGps: Boolean,
    gpsError: String?,
    hasLocationPermission: Boolean,
    isSubmitting: Boolean,
    onRequestLocationPermission: () -> Unit,
    onRefreshGps: () -> Unit,
    onCheckIn: (String?) -> Unit,
    onCheckOut: (String, String?) -> Unit,
    onSubmitLeave: (AttendanceStatus, String, () -> Unit) -> Unit
) {
    var currentTime by remember { mutableStateOf(SukawangiRepository.nowTimeString()) }
    val todayIso = remember { SukawangiRepository.todayDateString() }
    var noteText by remember { mutableStateOf("") }
    var showLeaveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = SukawangiRepository.nowTimeString()
            delay(1000L)
        }
    }

    val distanceMeters = gpsReading?.let {
        LocationHelper.distanceMetersBetween(
            it.latitude, it.longitude,
            officeConfig.latitude, officeConfig.longitude
        )
    }
    val inRadius = distanceMeters != null && distanceMeters <= officeConfig.radiusMeters

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Live Clock & Employee Header Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                shadowElevation = 4.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(EmeraldDark, EmeraldPrimary)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = profile.kategoriEnum.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = SukawangiRepository.formatIndonesianDate(todayIso),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }

                        Text(
                            text = currentTime,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = JetBrainsMono,
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )

                        Text(
                            text = profile.employeeName,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${profile.jabatan} • ${profile.unitKerja}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )

                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = Color(0xFFFFD875),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Jam masuk ${officeConfig.formattedStartTime} • Batas tepat waktu ${officeConfig.formattedLateCutoff}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFFEAB3)
                            )
                        }
                    }
                }
            }
        }

        // 2. GPS Geofence Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = officeConfig.officeName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Radius absen: ${officeConfig.radiusMeters.toInt()} meter",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                if (hasLocationPermission) onRefreshGps()
                                else onRequestLocationPermission()
                            },
                            enabled = !isFetchingGps,
                            modifier = Modifier.testTag("refresh_gps_button")
                        ) {
                            if (isFetchingGps) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.MyLocation,
                                    contentDescription = stringResource(R.string.cd_refresh_location),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        GeofenceRadar(
                            distanceMeters = distanceMeters,
                            radiusMeters = officeConfig.radiusMeters,
                            inRadius = inRadius
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val badgeBg = when {
                                !hasLocationPermission || gpsReading == null -> MaterialTheme.colorScheme.surfaceVariant
                                inRadius -> StatusHadirBg
                                else -> StatusDangerBg
                            }
                            val badgeFg = when {
                                !hasLocationPermission || gpsReading == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                inRadius -> StatusHadir
                                else -> StatusDanger
                            }
                            val statusText = when {
                                !hasLocationPermission -> "Izin GPS Diperlukan"
                                isFetchingGps -> "Mencari Sinyal GPS..."
                                gpsReading == null -> "Belum Ada Lokasi"
                                inRadius -> "Di Dalam Radius Kantor"
                                else -> "Di Luar Radius Kantor"
                            }

                            Surface(color = badgeBg, shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    text = statusText,
                                    color = badgeFg,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            if (distanceMeters != null && gpsReading != null) {
                                Text(
                                    text = "Jarak: ${LocationHelper.formatDistance(distanceMeters)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono)
                                )
                                Text(
                                    text = "Akurasi ±${gpsReading.accuracyMeters.toInt()} m",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format("%.5f, %.5f", gpsReading.latitude, gpsReading.longitude),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (gpsError != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = gpsError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            } else {
                                Text(
                                    text = "Tekan tombol lokasi untuk membaca koordinat GPS perangkat Anda.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (!hasLocationPermission) {
                        OutlinedButton(
                            onClick = onRequestLocationPermission,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("request_location_permission_button")
                        ) {
                            Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Aktifkan Izin Lokasi GPS")
                        }
                    }
                }
            }
        }

        // 3. Action Panel (Check-In / Check-Out / Leave)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Kehadiran Hari Ini",
                        style = MaterialTheme.typography.titleMedium
                    )

                    if (todayRecord == null) {
                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { if (it.length <= 300) noteText = it },
                            label = { Text("Catatan opsional (mis. shift pagi / tugas)") },
                            maxLines = 2,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("attendance_note_input")
                        )

                        Button(
                            onClick = { onCheckIn(noteText) },
                            enabled = !isSubmitting && gpsReading != null,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("check_in_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(stringResource(R.string.btn_check_in), style = MaterialTheme.typography.labelLarge)
                        }

                        if (gpsReading != null && !inRadius) {
                            Text(
                                text = "Catatan: Anda berada di luar radius kantor. Absensi tetap tercatat dengan penanda lokasi untuk ditinjau admin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        OutlinedButton(
                            onClick = { showLeaveDialog = true },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("leave_request_button")
                        ) {
                            Icon(Icons.Filled.EventNote, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.btn_leave_request))
                        }
                    } else {
                        // Already checked in / submitted leave today
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusBadge(todayRecord.statusEnum)
                            VerificationBadge(todayRecord.adminVerified)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        "Jam Masuk",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        todayRecord.checkInTime,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono)
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        "Jam Pulang",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        todayRecord.checkOutTime ?: "--:--:--",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono)
                                    )
                                }
                            }
                        }

                        if (!todayRecord.notes.isNullOrBlank()) {
                            Text(
                                text = "Catatan: ${todayRecord.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val canCheckOut = todayRecord.checkOutTime == null &&
                            todayRecord.statusEnum in listOf(AttendanceStatus.HADIR, AttendanceStatus.TERLAMBAT)

                        if (canCheckOut) {
                            Button(
                                onClick = { onCheckOut(todayRecord.id, todayRecord.notes) },
                                enabled = !isSubmitting && gpsReading != null,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("check_out_button")
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = MaterialTheme.colorScheme.onSecondary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(Modifier.width(8.dp))
                                } else {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(stringResource(R.string.btn_check_out), style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = StatusHadir,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (todayRecord.checkOutTime != null)
                                        "Absensi hari ini sudah lengkap."
                                    else "Pengajuan ${todayRecord.statusEnum.label} telah tercatat hari ini.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StatusHadir
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showLeaveDialog) {
        LeaveRequestDialog(
            isSubmitting = isSubmitting,
            onDismiss = { showLeaveDialog = false },
            onSubmit = { status, reason ->
                onSubmitLeave(status, reason) { showLeaveDialog = false }
            }
        )
    }
}

@Composable
private fun LeaveRequestDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (AttendanceStatus, String) -> Unit
) {
    var selectedStatus by remember { mutableStateOf(AttendanceStatus.IZIN) }
    var reason by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pengajuan Ketidakhadiran / DL") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AttendanceStatus.IZIN,
                        AttendanceStatus.SAKIT,
                        AttendanceStatus.DINAS_LUAR
                    ).forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = st },
                            label = { Text(st.label, maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = {
                        if (it.length <= 300) {
                            reason = it
                            error = null
                        }
                    },
                    label = { Text("Alasan / keterangan lengkap") },
                    minLines = 3,
                    maxLines = 4,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (reason.trim().length < 3) {
                        error = "Minimal 3 karakter."
                    } else {
                        onSubmit(selectedStatus, reason.trim())
                    }
                },
                enabled = !isSubmitting
            ) {
                Text("Kirim")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Batal")
            }
        }
    )
}

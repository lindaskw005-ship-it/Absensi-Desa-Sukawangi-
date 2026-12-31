package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AdminInvite
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.GpsReading
import com.example.data.OfficeConfig
import com.example.data.PRIMARY_ADMIN_EMAIL

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminEditAttendanceDialog(
    record: AttendanceRecord,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (AttendanceStatus, String, Boolean) -> Unit
) {
    var status by remember { mutableStateOf(record.statusEnum) }
    var notes by remember { mutableStateOf(record.notes ?: "") }
    var verified by remember { mutableStateOf(record.adminVerified) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah Status Absensi") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${record.employeeName}\n${record.jabatan}",
                    style = MaterialTheme.typography.bodyMedium
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AttendanceStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = { Text("Catatan Admin") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = verified,
                        onCheckedChange = { verified = it }
                    )
                    Text("Tandai Terverifikasi Admin", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(status, notes, verified) },
                enabled = !isSubmitting
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("Batal") }
        }
    )
}

@Composable
fun OfficeConfigDialog(
    currentConfig: OfficeConfig,
    gpsReading: GpsReading?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (OfficeConfig) -> Unit
) {
    var officeName by remember { mutableStateOf(currentConfig.officeName) }
    var address by remember { mutableStateOf(currentConfig.address) }
    var latText by remember { mutableStateOf(currentConfig.latitude.toString()) }
    var lngText by remember { mutableStateOf(currentConfig.longitude.toString()) }
    var radiusText by remember { mutableStateOf(currentConfig.radiusMeters.toInt().toString()) }
    var startHourText by remember { mutableStateOf(currentConfig.workStartHour.toString()) }
    var startMinText by remember { mutableStateOf(currentConfig.workStartMinute.toString()) }
    var toleranceText by remember { mutableStateOf(currentConfig.lateToleranceMinutes.toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pengaturan Kantor Desa") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = officeName,
                    onValueChange = { if (it.length <= 120) officeName = it },
                    label = { Text("Nama Kantor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { if (it.length <= 240) address = it },
                    label = { Text("Alamat Kantor") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Latitude") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        label = { Text("Longitude") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (gpsReading != null) {
                    OutlinedButton(
                        onClick = {
                            latText = String.format("%.6f", gpsReading.latitude)
                            lngText = String.format("%.6f", gpsReading.longitude)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pakai Koordinat GPS Saat Ini")
                    }
                }
                OutlinedTextField(
                    value = radiusText,
                    onValueChange = { radiusText = it },
                    label = { Text("Radius Geofence (20-5000 meter)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startHourText,
                        onValueChange = { startHourText = it },
                        label = { Text("Jam") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = startMinText,
                        onValueChange = { startMinText = it },
                        label = { Text("Menit") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = toleranceText,
                        onValueChange = { toleranceText = it },
                        label = { Text("Toleransi (m)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1.2f)
                    )
                }
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lat = latText.replace(',', '.').toDoubleOrNull()
                    val lng = lngText.replace(',', '.').toDoubleOrNull()
                    val radius = radiusText.toDoubleOrNull()
                    val hour = startHourText.toIntOrNull()
                    val minute = startMinText.toIntOrNull()
                    val tol = toleranceText.toIntOrNull()
                    when {
                        officeName.trim().length < 2 -> errorMsg = "Nama kantor minimal 2 karakter."
                        address.trim().length < 2 -> errorMsg = "Alamat kantor minimal 2 karakter."
                        lat == null || lat !in -90.0..90.0 -> errorMsg = "Latitude tidak valid."
                        lng == null || lng !in -180.0..180.0 -> errorMsg = "Longitude tidak valid."
                        radius == null || radius !in 20.0..5000.0 -> errorMsg = "Radius harus 20 - 5000 meter."
                        hour == null || hour !in 0..23 -> errorMsg = "Jam harus 0 - 23."
                        minute == null || minute !in 0..59 -> errorMsg = "Menit harus 0 - 59."
                        tol == null || tol !in 0..180 -> errorMsg = "Toleransi harus 0 - 180 menit."
                        else -> onSave(
                            currentConfig.copy(
                                officeName = officeName.trim(),
                                address = address.trim(),
                                latitude = lat,
                                longitude = lng,
                                radiusMeters = radius,
                                workStartHour = hour,
                                workStartMinute = minute,
                                lateToleranceMinutes = tol
                            )
                        )
                    }
                },
                enabled = !isSubmitting
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("Batal") }
        }
    )
}

@Composable
fun AdminInvitesDialog(
    invites: List<AdminInvite>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onAddInvite: (String, String, () -> Unit) -> Unit,
    onRemoveInvite: (String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kelola Admin Cadangan") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Admin utama: $PRIMARY_ADMIN_EMAIL",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMsg = null },
                    label = { Text("Email Google admin baru") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 120) note = it },
                    label = { Text("Keterangan opsional (mis. Sekdes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = {
                        val trimmed = email.trim().lowercase()
                        if (!trimmed.matches(Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$"))) {
                            errorMsg = "Format email tidak valid."
                        } else {
                            onAddInvite(trimmed, note.trim()) {
                                email = ""
                                note = ""
                            }
                        }
                    },
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Tambah Admin Cadangan") }

                HorizontalDivider()

                if (invites.isEmpty()) {
                    Text(
                        "Belum ada admin cadangan ditambahkan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    invites.forEach { invite ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(invite.email, style = MaterialTheme.typography.bodyMedium)
                                if (invite.note.isNotBlank()) {
                                    Text(
                                        invite.note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (invite.email.lowercase() != PRIMARY_ADMIN_EMAIL) {
                                IconButton(onClick = { onRemoveInvite(invite.email) }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Hapus admin",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

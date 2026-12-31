package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdminInvite
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.EmployeeKategori
import com.example.data.EmployeeRoster
import com.example.data.GpsReading
import com.example.data.LocationHelper
import com.example.data.OfficeConfig
import com.example.data.SukawangiRepository
import com.example.data.UiState
import com.example.ui.components.MetricStatCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.VerificationBadge
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusHadir
import com.example.ui.theme.StatusHadirBg
import com.example.ui.theme.StatusIzin
import com.example.ui.theme.StatusIzinBg
import com.example.ui.theme.StatusTerlambat
import com.example.ui.theme.StatusTerlambatBg

@Composable
fun AdminPanelScreen(
    selectedDate: String,
    officeConfig: OfficeConfig,
    gpsReading: GpsReading?,
    attendanceState: UiState<List<AttendanceRecord>>,
    adminInvites: List<AdminInvite>,
    isSubmitting: Boolean,
    onShiftDate: (Int) -> Unit,
    onResetToday: () -> Unit,
    onVerifyToggle: (AttendanceRecord, Boolean) -> Unit,
    onUpdateRecord: (String, AttendanceStatus, String, Boolean, () -> Unit) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onSaveOfficeConfig: (OfficeConfig, () -> Unit) -> Unit,
    onAddAdminInvite: (String, String, () -> Unit) -> Unit,
    onRemoveAdminInvite: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var kategoriFilter by remember { mutableStateOf<EmployeeKategori?>(null) }
    var editingRecord by remember { mutableStateOf<AttendanceRecord?>(null) }
    var showOfficeDialog by remember { mutableStateOf(false) }
    var showInvitesDialog by remember { mutableStateOf(false) }

    val records = (attendanceState as? UiState.Success)?.data ?: emptyList()
    val hadirCount = records.count { it.statusEnum == AttendanceStatus.HADIR }
    val terlambatCount = records.count { it.statusEnum == AttendanceStatus.TERLAMBAT }
    val izinCount = records.count {
        it.statusEnum in listOf(AttendanceStatus.IZIN, AttendanceStatus.SAKIT, AttendanceStatus.DINAS_LUAR)
    }
    val belumAbsenCount = (EmployeeRoster.all.size - records.map { it.employeeId }.toSet().size).coerceAtLeast(0)

    val filteredRecords = remember(records, searchQuery, kategoriFilter) {
        records.filter { rec ->
            val matchCat = kategoriFilter == null || rec.kategoriEnum == kategoriFilter
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isBlank() ||
                rec.employeeName.lowercase().contains(q) ||
                rec.jabatan.lowercase().contains(q) ||
                rec.unitKerja.lowercase().contains(q)
            matchCat && matchQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header + Admin Quick Actions
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = "Monitoring Admin",
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { showInvitesDialog = true },
                            modifier = Modifier.testTag("manage_admin_invites_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonAdd,
                                contentDescription = "Kelola Admin Cadangan",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { showOfficeDialog = true },
                            modifier = Modifier.testTag("office_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Pengaturan Kantor Desa",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Date Selector Bar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onShiftDate(-1) },
                            modifier = Modifier.testTag("admin_prev_date_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.cd_prev_date)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = SukawangiRepository.formatIndonesianDate(selectedDate),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = selectedDate,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selectedDate != SukawangiRepository.todayDateString()) {
                                IconButton(onClick = onResetToday) {
                                    Icon(Icons.Filled.Today, contentDescription = "Hari Ini")
                                }
                            }
                            IconButton(
                                onClick = { onShiftDate(1) },
                                modifier = Modifier.testTag("admin_next_date_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.cd_next_date)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2x2 Summary Metrics
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricStatCard(
                        label = "Hadir",
                        value = hadirCount.toString(),
                        accent = StatusHadir,
                        container = StatusHadirBg,
                        icon = Icons.Filled.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Terlambat",
                        value = terlambatCount.toString(),
                        accent = StatusTerlambat,
                        container = StatusTerlambatBg,
                        icon = Icons.Filled.Schedule,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricStatCard(
                        label = "Izin / Sakit / DL",
                        value = izinCount.toString(),
                        accent = StatusIzin,
                        container = StatusIzinBg,
                        icon = Icons.Filled.EventNote,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatCard(
                        label = "Belum Absen",
                        value = belumAbsenCount.toString(),
                        accent = StatusDanger,
                        container = StatusDangerBg,
                        icon = Icons.Filled.People,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Filter & Search
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari pegawai, jabatan, atau dusun...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = kategoriFilter == null,
                        onClick = { kategoriFilter = null },
                        label = { Text("Semua (${records.size})") }
                    )
                    FilterChip(
                        selected = kategoriFilter == EmployeeKategori.PERANGKAT_DESA,
                        onClick = { kategoriFilter = EmployeeKategori.PERANGKAT_DESA },
                        label = { Text("Perangkat") }
                    )
                    FilterChip(
                        selected = kategoriFilter == EmployeeKategori.DUSUN_RW_RT,
                        onClick = { kategoriFilter = EmployeeKategori.DUSUN_RW_RT },
                        label = { Text("Kadus/RW/RT") }
                    )
                }
            }
        }

        // Attendance List Content
        when (attendanceState) {
            UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(
                        text = attendanceState.message,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
            is UiState.Success -> {
                if (filteredRecords.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Filled.People,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    "Belum ada absensi pada tanggal ini",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "Data kehadiran perangkat desa akan muncul secara real-time di sini.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(filteredRecords, key = { it.id.ifBlank { "${it.date}_${it.employeeId}" } }) { rec ->
                        AdminAttendanceCard(
                            record = rec,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 720.dp),
                            onVerifyToggle = { onVerifyToggle(rec, !rec.adminVerified) },
                            onEdit = { editingRecord = rec },
                            onDelete = { onDeleteRecord(rec.id) }
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    editingRecord?.let { rec ->
        AdminEditAttendanceDialog(
            record = rec,
            isSubmitting = isSubmitting,
            onDismiss = { editingRecord = null },
            onSave = { newStatus, newNotes, verified ->
                onUpdateRecord(rec.id, newStatus, newNotes, verified) {
                    editingRecord = null
                }
            }
        )
    }

    if (showOfficeDialog) {
        OfficeConfigDialog(
            currentConfig = officeConfig,
            gpsReading = gpsReading,
            isSubmitting = isSubmitting,
            onDismiss = { showOfficeDialog = false },
            onSave = { updated ->
                onSaveOfficeConfig(updated) { showOfficeDialog = false }
            }
        )
    }

    if (showInvitesDialog) {
        AdminInvitesDialog(
            invites = adminInvites,
            isSubmitting = isSubmitting,
            onDismiss = { showInvitesDialog = false },
            onAddInvite = onAddAdminInvite,
            onRemoveInvite = onRemoveAdminInvite
        )
    }
}

@Composable
private fun AdminAttendanceCard(
    record: AttendanceRecord,
    modifier: Modifier = Modifier,
    onVerifyToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.employeeName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${record.jabatan} • ${record.unitKerja}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusBadge(record.statusEnum)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Masuk ${record.checkInTime} • Pulang ${record.checkOutTime ?: "--:--"}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono)
                )
                VerificationBadge(record.adminVerified)
            }

            Text(
                text = "GPS: ${if (record.inRadius) "Dalam radius" else "Luar radius"} (${LocationHelper.formatDistance(record.distanceMeters)})",
                style = MaterialTheme.typography.labelSmall,
                color = if (record.inRadius) StatusHadir else StatusDanger
            )

            if (!record.notes.isNullOrBlank()) {
                Text(
                    text = "Catatan: ${record.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onVerifyToggle,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (record.adminVerified) "Batal Verifikasi" else "Verifikasi")
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.cd_edit_record),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.cd_delete_record),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

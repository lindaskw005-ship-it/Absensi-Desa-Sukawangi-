package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Employee
import com.example.data.EmployeeKategori
import com.example.data.EmployeeRoster

@Composable
fun OnboardingProfileScreen(
    currentEmployeeId: String?,
    isSubmitting: Boolean,
    allowBack: Boolean,
    onCancel: () -> Unit,
    onSelectEmployee: (Employee) -> Unit
) {
    if (allowBack) {
        BackHandler { onCancel() }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedKategori by remember { mutableStateOf<EmployeeKategori?>(null) }
    var pickedEmployee by remember {
        mutableStateOf(currentEmployeeId?.let { EmployeeRoster.findById(it) })
    }

    val filteredEmployees = remember(searchQuery, selectedKategori) {
        EmployeeRoster.all.filter { emp ->
            val matchCat = selectedKategori == null || emp.kategori == selectedKategori
            val q = searchQuery.trim().lowercase()
            val matchText = q.isBlank() ||
                emp.name.lowercase().contains(q) ||
                emp.jabatan.lowercase().contains(q) ||
                emp.unitKerja.lowercase().contains(q)
            matchCat && matchText
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Badge,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = if (allowBack) "Ubah Jabatan Pegawai" else "Pilih Identitas Pegawai",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                Text(
                    text = "Hubungkan akun Google Anda dengan posisi resmi di Desa Sukawangi untuk mencatat kehadiran.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(4.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari nama, jabatan, atau dusun/RW...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("employee_search_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedKategori == null,
                        onClick = { selectedKategori = null },
                        label = { Text("Semua") }
                    )
                    FilterChip(
                        selected = selectedKategori == EmployeeKategori.PERANGKAT_DESA,
                        onClick = { selectedKategori = EmployeeKategori.PERANGKAT_DESA },
                        label = { Text("Perangkat Desa") }
                    )
                    FilterChip(
                        selected = selectedKategori == EmployeeKategori.DUSUN_RW_RT,
                        onClick = { selectedKategori = EmployeeKategori.DUSUN_RW_RT },
                        label = { Text("Kadus/RW/RT") }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredEmployees, key = { it.id }) { emp ->
                    val isSelected = pickedEmployee?.id == emp.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pickedEmployee = emp }
                            .testTag("employee_item_${emp.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = emp.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${emp.jabatan} • ${emp.unitKerja}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Terpilih",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (allowBack) {
                        OutlinedButton(
                            onClick = onCancel,
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text("Batal")
                        }
                    }
                    Button(
                        onClick = { pickedEmployee?.let(onSelectEmployee) },
                        enabled = pickedEmployee != null && !isSubmitting,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(if (allowBack) 1.5f else 1f)
                            .height(50.dp)
                            .testTag("confirm_employee_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = "Simpan & Lanjutkan",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

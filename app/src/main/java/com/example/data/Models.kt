package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val PRIMARY_ADMIN_EMAIL = "lindaskw005@gmail.com"
const val OFFICE_CONFIG_DOC_ID = "office_config"

enum class EmployeeKategori(val label: String) {
    PERANGKAT_DESA("Perangkat Desa"),
    DUSUN_RW_RT("Kadus, RW & RT");

    companion object {
        fun fromRaw(raw: String?): EmployeeKategori =
            entries.firstOrNull { it.name == raw } ?: PERANGKAT_DESA
    }
}

enum class AttendanceStatus(val label: String) {
    HADIR("Hadir"),
    TERLAMBAT("Terlambat"),
    IZIN("Izin"),
    SAKIT("Sakit"),
    DINAS_LUAR("Dinas Luar");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: HADIR
    }
}

data class Employee(
    val id: String,
    val name: String,
    val jabatan: String,
    val kategori: EmployeeKategori,
    val unitKerja: String
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val employeeId: String = "",
    val employeeName: String = "",
    val jabatan: String = "",
    val kategori: String = EmployeeKategori.PERANGKAT_DESA.name,
    val unitKerja: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val kategoriEnum: EmployeeKategori
        get() = EmployeeKategori.fromRaw(kategori)
}

@Keep
@IgnoreExtraProperties
data class AdminInvite(
    @DocumentId val id: String = "",
    val email: String = "",
    val addedByUid: String = "",
    val addedByEmail: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OfficeConfig(
    @DocumentId val id: String = "",
    val officeName: String = "Kantor Desa Sukawangi",
    val address: String = "Jl. Raya Sukawangi, Kec. Sukawangi, Kab. Bekasi",
    val latitude: Double = -6.1432,
    val longitude: Double = 107.0751,
    val radiusMeters: Double = 150.0,
    val workStartHour: Int = 8,
    val workStartMinute: Int = 0,
    val lateToleranceMinutes: Int = 15,
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val formattedStartTime: String
        get() = "%02d:%02d".format(workStartHour, workStartMinute)

    val lateCutoffMinutesFromMidnight: Int
        get() = (workStartHour * 60) + workStartMinute + lateToleranceMinutes

    val formattedLateCutoff: String
        get() {
            val total = lateCutoffMinutesFromMidnight.coerceIn(0, 23 * 60 + 59)
            return "%02d:%02d".format(total / 60, total % 60)
        }
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val employeeId: String = "",
    val employeeName: String = "",
    val jabatan: String = "",
    val kategori: String = EmployeeKategori.PERANGKAT_DESA.name,
    val unitKerja: String = "",
    val date: String = "",
    val status: String = AttendanceStatus.HADIR.name,
    val checkInTime: String = "",
    val checkOutTime: String? = null,
    val checkInLat: Double = 0.0,
    val checkInLng: Double = 0.0,
    val checkOutLat: Double? = null,
    val checkOutLng: Double? = null,
    val distanceMeters: Double = 0.0,
    val checkOutDistanceMeters: Double? = null,
    val inRadius: Boolean = false,
    val accuracyMeters: Double? = null,
    val notes: String? = null,
    val selfieBase64: String? = null,
    val adminVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: AttendanceStatus
        get() = AttendanceStatus.fromRaw(status)

    val kategoriEnum: EmployeeKategori
        get() = EmployeeKategori.fromRaw(kategori)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

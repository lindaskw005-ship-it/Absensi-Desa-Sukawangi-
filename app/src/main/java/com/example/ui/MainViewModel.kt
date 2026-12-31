package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminInvite
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.Employee
import com.example.data.GpsReading
import com.example.data.LocationHelper
import com.example.data.OfficeConfig
import com.example.data.SukawangiRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val currentUserId: String,
    private val repository: SukawangiRepository
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isAdminCheckDone = MutableStateFlow(false)
    val isAdminCheckDone: StateFlow<Boolean> = _isAdminCheckDone.asStateFlow()

    private val _selectedAdminDate = MutableStateFlow(SukawangiRepository.todayDateString())
    val selectedAdminDate: StateFlow<String> = _selectedAdminDate.asStateFlow()

    private val _gpsReading = MutableStateFlow<GpsReading?>(null)
    val gpsReading: StateFlow<GpsReading?> = _gpsReading.asStateFlow()

    private val _isFetchingGps = MutableStateFlow(false)
    val isFetchingGps: StateFlow<Boolean> = _isFetchingGps.asStateFlow()

    private val _gpsError = MutableStateFlow<String?>(null)
    val gpsError: StateFlow<String?> = _gpsError.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(firestoreError ?: error, "Gagal memuat profil pegawai.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val officeConfigState: StateFlow<OfficeConfig> =
        repository.observeOfficeConfig()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(OfficeConfig())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = OfficeConfig()
            )

    val myAttendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        repository.observeMyAttendance(currentUserId)
            .map<List<AttendanceRecord>, UiState<List<AttendanceRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(firestoreError ?: error, "Gagal memuat riwayat absensi.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val adminAttendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
        combine(_isAdmin, _selectedAdminDate) { admin, date -> admin to date }
            .flatMapLatest { (admin, date) ->
                if (!admin) {
                    flowOf<UiState<List<AttendanceRecord>>>(UiState.Success(emptyList()))
                } else {
                    repository.observeAttendanceByDate(date)
                        .map<List<AttendanceRecord>, UiState<List<AttendanceRecord>>> { UiState.Success(it) }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            emit(UiState.Error(friendlyFirestoreMessage(firestoreError ?: error, "Gagal memuat data absensi desa.")))
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val adminInvitesState: StateFlow<List<AdminInvite>> =
        _isAdmin.flatMapLatest { admin ->
            if (!admin) flowOf(emptyList())
            else repository.observeAdminInvites()
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            _isAdmin.value = repository.checkIsAdmin()
            _isAdminCheckDone.value = true
        }
    }

    fun setAdminDate(date: String) {
        _selectedAdminDate.value = date
    }

    fun shiftAdminDate(deltaDays: Int) {
        _selectedAdminDate.value = SukawangiRepository.shiftDate(_selectedAdminDate.value, deltaDays)
    }

    fun refreshLocation(context: Context) {
        if (_isFetchingGps.value) return
        viewModelScope.launch {
            _isFetchingGps.value = true
            _gpsError.value = null
            val result = LocationHelper.fetchCurrentLocation(context)
            result.onSuccess { reading ->
                _gpsReading.value = reading
                _gpsError.value = null
            }.onFailure { err ->
                _gpsError.value = err.message ?: "Gagal mendapatkan posisi GPS."
            }
            _isFetchingGps.value = false
        }
    }

    fun saveEmployeeProfile(employee: Employee, existing: UserProfile?, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.saveUserProfile(employee, existing)
            _isSubmitting.value = false
            result.onSuccess {
                _snackbarEvents.emit("Profil ${employee.jabatan} berhasil disimpan.")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.emit(friendlyFirestoreMessage(err, "Gagal menyimpan profil."))
            }
        }
    }

    fun performCheckIn(profile: UserProfile, notes: String?) {
        val gps = _gpsReading.value
        if (gps == null) {
            viewModelScope.launch { _snackbarEvents.emit("Perbarui lokasi GPS terlebih dahulu sebelum absen.") }
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.submitCheckIn(profile, officeConfigState.value, gps, notes)
            _isSubmitting.value = false
            result.onSuccess { status ->
                val label = if (status == AttendanceStatus.TERLAMBAT) "Absen Masuk tercatat (Terlambat)." else "Absen Masuk berhasil (Hadir)."
                _snackbarEvents.emit(label)
            }.onFailure { err ->
                _snackbarEvents.emit(friendlyFirestoreMessage(err, "Gagal mencatat Absen Masuk."))
            }
        }
    }

    fun performCheckOut(recordId: String, notes: String?) {
        val gps = _gpsReading.value
        if (gps == null) {
            viewModelScope.launch { _snackbarEvents.emit("Perbarui lokasi GPS terlebih dahulu sebelum absen pulang.") }
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.submitCheckOut(recordId, officeConfigState.value, gps, notes)
            _isSubmitting.value = false
            result.onSuccess {
                _snackbarEvents.emit("Absen Pulang berhasil dicatat.")
            }.onFailure { err ->
                _snackbarEvents.emit(friendlyFirestoreMessage(err, "Gagal mencatat Absen Pulang."))
            }
        }
    }

    fun submitLeave(profile: UserProfile, status: AttendanceStatus, notes: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.submitLeaveRequest(
                profile = profile,
                officeConfig = officeConfigState.value,
                status = status,
                notes = notes,
                gps = _gpsReading.value
            )
            _isSubmitting.value = false
            result.onSuccess {
                _snackbarEvents.emit("Pengajuan ${status.label} berhasil dikirim.")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.emit(friendlyFirestoreMessage(err, "Gagal mengirim pengajuan."))
            }
        }
    }

    fun adminVerifyRecord(record: AttendanceRecord, verified: Boolean) {
        viewModelScope.launch {
            val result = repository.adminVerifyAndUpdate(
                recordId = record.id,
                newStatus = record.statusEnum,
                newNotes = record.notes,
                verified = verified
            )
            result.onSuccess {
                _snackbarEvents.emit(if (verified) "Absensi diverifikasi." else "Verifikasi dibatalkan.")
            }.onFailure { err ->
                _snackbarEvents.emit(friendlyFirestoreMessage(err, "Gagal memverifikasi absensi."))
            }
        }
    }

    fun adminUpdateRecord(recordId: String, status: AttendanceStatus, notes: String, verified: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.adminVerifyAndUpdate(recordId, status, notes, verified)
            _isSubmitting.value = false
            result.onSuccess {
                _snackbarEvents.emit("Catatan absensi berhasil diperbarui.")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.emit(friendlyFirestoreMessage(err, "Gagal memperbarui catatan."))
            }
        }
    }

    fun adminDeleteRecord(recordId: String) {
        viewModelScope.launch {
            val result = repository.adminDeleteAttendance(recordId)
            result.onSuccess {
                _snackbarEvents.emit("Catatan absensi dihapus.")
            }.onFailure { err ->
                _snackbarEvents.emit(friendlyFirestoreMessage(err, "Gagal menghapus catatan."))
            }
        }
    }

    fun saveOfficeConfig(config: OfficeConfig, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.saveOfficeConfig(config)
            _isSubmitting.value = false
            result.onSuccess {
                _snackbarEvents.emit("Pengaturan lokasi kantor berhasil disimpan.")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.emit(friendlyFirestoreMessage(err, "Gagal menyimpan pengaturan kantor."))
            }
        }
    }

    fun addAdminInvite(email: String, note: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.addAdminInvite(email, note)
            _isSubmitting.value = false
            result.onSuccess {
                _snackbarEvents.emit("Admin cadangan ditambahkan.")
                onDone()
            }.onFailure { err ->
                _snackbarEvents.emit(friendlyFirestoreMessage(err, "Gagal menambahkan admin cadangan."))
            }
        }
    }

    fun removeAdminInvite(email: String) {
        viewModelScope.launch {
            val result = repository.removeAdminInvite(email)
            result.onSuccess {
                _snackbarEvents.emit("Akses admin cadangan dihapus.")
            }.onFailure { err ->
                _snackbarEvents.emit(friendlyFirestoreMessage(err, "Gagal menghapus admin cadangan."))
            }
        }
    }
}

package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class SukawangiRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Silakan masuk dengan Google terlebih dahulu.")

    private fun currentVerifiedEmailLower(): String? {
        val user = auth.currentUser ?: return null
        val email = user.email?.trim()?.lowercase(Locale.ROOT)
        return if (user.isEmailVerified && !email.isNullOrBlank()) email else null
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        val uid = user.uid
        val verifiedEmail = currentVerifiedEmailLower()

        if (verifiedEmail == PRIMARY_ADMIN_EMAIL) return true

        val adminDocPath = "admins/$uid"
        val isListedAdmin = try {
            db.document(adminDocPath).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, adminDocPath)
            false
        }
        if (isListedAdmin) return true

        if (verifiedEmail != null) {
            val invitePath = "admin_invites/$verifiedEmail"
            val isInvited = try {
                db.document(invitePath).get().await().exists()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.GET, invitePath)
                false
            }
            if (isInvited) return true
        }
        return false
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveUserProfile(
        employee: Employee,
        existingProfile: UserProfile?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(
            IllegalStateException("Sesi Google tidak ditemukan.")
        )
        val path = "users/$uid"
        return try {
            require(employee.id.matches(Regex("^[a-z0-9_]+$"))) {
                "ID pegawai tidak valid."
            }
            val user = auth.currentUser!!
            val displayName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: employee.name).take(120)
            val email = user.email?.trim()?.take(180)?.takeIf { it.isNotBlank() }

            val docRef = db.collection("users").document(uid)
            if (existingProfile == null) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    if (email != null) put("email", email)
                    put("displayName", displayName)
                    put("employeeId", employee.id)
                    put("employeeName", employee.name.take(120))
                    put("jabatan", employee.jabatan.take(120))
                    put("kategori", employee.kategori.name)
                    put("unitKerja", employee.unitKerja.take(100))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                // Partial update preserves immutable userId and createdAt
                val updatePayload = buildMap<String, Any> {
                    if (email != null) put("email", email)
                    put("displayName", displayName)
                    put("employeeId", employee.id)
                    put("employeeName", employee.name.take(120))
                    put("jabatan", employee.jabatan.take(120))
                    put("kategori", employee.kategori.name)
                    put("unitKerja", employee.unitKerja.take(100))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeOfficeConfig(): Flow<OfficeConfig> = flow {
        val uid = requireUserId()
        val path = "settings/$OFFICE_CONFIG_DOC_ID"
        emitAll(
            db.collection("settings").document(OFFICE_CONFIG_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) OfficeConfig()
                    else snapshot.toObject(
                        OfficeConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: OfficeConfig()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveOfficeConfig(config: OfficeConfig): Result<Unit> {
        val path = "settings/$OFFICE_CONFIG_DOC_ID"
        return try {
            val uid = requireUserId()
            val officeName = config.officeName.trim()
            val address = config.address.trim()
            require(officeName.length in 2..120) { "Nama kantor harus 2-120 karakter." }
            require(address.length in 2..240) { "Alamat kantor harus 2-240 karakter." }
            require(config.latitude in -90.0..90.0) { "Latitude harus antara -90 dan 90." }
            require(config.longitude in -180.0..180.0) { "Longitude harus antara -180 dan 180." }
            require(config.radiusMeters in 20.0..5000.0) { "Radius harus antara 20 dan 5000 meter." }
            require(config.workStartHour in 0..23) { "Jam masuk tidak valid." }
            require(config.workStartMinute in 0..59) { "Menit masuk tidak valid." }
            require(config.lateToleranceMinutes in 0..180) { "Toleransi terlambat harus 0-180 menit." }

            val payload = mapOf(
                "officeName" to officeName,
                "address" to address,
                "latitude" to config.latitude,
                "longitude" to config.longitude,
                "radiusMeters" to config.radiusMeters,
                "workStartHour" to config.workStartHour,
                "workStartMinute" to config.workStartMinute,
                "lateToleranceMinutes" to config.lateToleranceMinutes,
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("settings").document(OFFICE_CONFIG_DOC_ID).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyAttendance(uid: String): Flow<List<AttendanceRecord>> = flow {
        require(uid.isNotBlank()) { "User ID must not be blank" }
        val path = "attendance"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AttendanceRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareByDescending<AttendanceRecord> { it.date }.thenByDescending { it.checkInTime })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAttendanceByDate(date: String): Flow<List<AttendanceRecord>> = flow {
        val uid = requireUserId()
        val path = "attendance"
        emitAll(
            db.collection(path)
                .whereEqualTo("date", date)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AttendanceRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.employeeName }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitCheckIn(
        profile: UserProfile,
        officeConfig: OfficeConfig,
        gps: GpsReading,
        notes: String?
    ): Result<AttendanceStatus> {
        val date = todayDateString()
        val time = nowTimeString()
        val recordId = "${date}_${profile.employeeId}"
        val path = "attendance/$recordId"

        return try {
            val uid = requireUserId()
            val distance = LocationHelper.distanceMetersBetween(
                gps.latitude, gps.longitude,
                officeConfig.latitude, officeConfig.longitude
            )
            val inRadius = distance <= officeConfig.radiusMeters
            val cal = Calendar.getInstance()
            val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val status = if (nowMinutes > officeConfig.lateCutoffMinutesFromMidnight) {
                AttendanceStatus.TERLAMBAT
            } else {
                AttendanceStatus.HADIR
            }
            val cleanNotes = notes?.trim()?.take(300)?.takeIf { it.isNotBlank() }

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("employeeId", profile.employeeId)
                put("employeeName", profile.employeeName.take(120))
                put("jabatan", profile.jabatan.take(120))
                put("kategori", profile.kategori)
                put("unitKerja", profile.unitKerja.take(100))
                put("date", date)
                put("status", status.name)
                put("checkInTime", time)
                put("checkInLat", gps.latitude)
                put("checkInLng", gps.longitude)
                put("distanceMeters", distance.coerceIn(0.0, 25000000.0))
                put("inRadius", inRadius)
                put("accuracyMeters", gps.accuracyMeters.coerceIn(0.0, 50000.0))
                if (cleanNotes != null) put("notes", cleanNotes)
                put("adminVerified", false)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.document(path).set(payload).await()
            Result.success(status)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitCheckOut(
        recordId: String,
        officeConfig: OfficeConfig,
        gps: GpsReading,
        notes: String?
    ): Result<Unit> {
        val path = "attendance/$recordId"
        return try {
            requireUserId()
            require(recordId.isNotBlank()) { "ID absensi tidak valid." }
            val distance = LocationHelper.distanceMetersBetween(
                gps.latitude, gps.longitude,
                officeConfig.latitude, officeConfig.longitude
            )
            val cleanNotes = notes?.trim()?.take(300)?.takeIf { it.isNotBlank() }
            val payload = buildMap<String, Any> {
                put("checkOutTime", nowTimeString())
                put("checkOutLat", gps.latitude)
                put("checkOutLng", gps.longitude)
                put("checkOutDistanceMeters", distance.coerceIn(0.0, 25000000.0))
                if (cleanNotes != null) put("notes", cleanNotes)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.document(path).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitLeaveRequest(
        profile: UserProfile,
        officeConfig: OfficeConfig,
        status: AttendanceStatus,
        notes: String,
        gps: GpsReading?
    ): Result<Unit> {
        val date = todayDateString()
        val time = nowTimeString()
        val recordId = "${date}_${profile.employeeId}"
        val path = "attendance/$recordId"
        return try {
            val uid = requireUserId()
            require(status in listOf(AttendanceStatus.IZIN, AttendanceStatus.SAKIT, AttendanceStatus.DINAS_LUAR)) {
                "Status pengajuan tidak valid."
            }
            val cleanNotes = notes.trim().take(300)
            require(cleanNotes.length >= 3) { "Tuliskan keterangan minimal 3 karakter." }

            val lat = gps?.latitude ?: officeConfig.latitude
            val lng = gps?.longitude ?: officeConfig.longitude
            val distance = if (gps != null) {
                LocationHelper.distanceMetersBetween(
                    gps.latitude, gps.longitude,
                    officeConfig.latitude, officeConfig.longitude
                )
            } else 0.0

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("employeeId", profile.employeeId)
                put("employeeName", profile.employeeName.take(120))
                put("jabatan", profile.jabatan.take(120))
                put("kategori", profile.kategori)
                put("unitKerja", profile.unitKerja.take(100))
                put("date", date)
                put("status", status.name)
                put("checkInTime", time)
                put("checkInLat", lat)
                put("checkInLng", lng)
                put("distanceMeters", distance.coerceIn(0.0, 25000000.0))
                put("inRadius", distance <= officeConfig.radiusMeters)
                if (gps != null) put("accuracyMeters", gps.accuracyMeters.coerceIn(0.0, 50000.0))
                put("notes", cleanNotes)
                put("adminVerified", false)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminVerifyAndUpdate(
        recordId: String,
        newStatus: AttendanceStatus,
        newNotes: String?,
        verified: Boolean
    ): Result<Unit> {
        val path = "attendance/$recordId"
        return try {
            requireUserId()
            val cleanNotes = newNotes?.trim()?.take(300) ?: ""
            val payload = mapOf(
                "status" to newStatus.name,
                "notes" to cleanNotes,
                "adminVerified" to verified,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteAttendance(recordId: String): Result<Unit> {
        val path = "attendance/$recordId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAdminInvites(): Flow<List<AdminInvite>> = flow {
        val uid = requireUserId()
        val path = "admin_invites"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdminInvite::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.email }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addAdminInvite(emailInput: String, noteInput: String): Result<Unit> {
        val emailLower = emailInput.trim().lowercase(Locale.ROOT)
        val path = "admin_invites/$emailLower"
        return try {
            val uid = requireUserId()
            val adminEmail = auth.currentUser?.email ?: PRIMARY_ADMIN_EMAIL
            require(emailLower.matches(Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$"))) {
                "Format email tidak valid."
            }
            val cleanNote = noteInput.trim().take(120).takeIf { it.isNotBlank() }
            val payload = buildMap<String, Any> {
                put("email", emailLower)
                put("addedByUid", uid)
                put("addedByEmail", adminEmail.take(180))
                if (cleanNote != null) put("note", cleanNote)
                put("createdAt", FieldValue.serverTimestamp())
            }
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeAdminInvite(email: String): Result<Unit> {
        val emailLower = email.trim().lowercase(Locale.ROOT)
        val path = "admin_invites/$emailLower"
        return try {
            requireUserId()
            require(emailLower != PRIMARY_ADMIN_EMAIL) {
                "Admin utama tidak dapat dihapus."
            }
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        fun todayDateString(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun nowTimeString(): String =
            SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())

        fun shiftDate(isoDate: String, deltaDays: Int): String {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = try {
                parser.parse(isoDate) ?: Date()
            } catch (_: Exception) {
                Date()
            }
            val cal = Calendar.getInstance().apply {
                time = date
                add(Calendar.DAY_OF_MONTH, deltaDays)
            }
            return parser.format(cal.time)
        }

        fun formatIndonesianDate(isoDate: String): String {
            return try {
                val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoDate) ?: return isoDate
                SimpleDateFormat("EEEE, d MMM yyyy", Locale.forLanguageTag("id-ID")).format(parsed)
            } catch (_: Exception) {
                isoDate
            }
        }
    }
}

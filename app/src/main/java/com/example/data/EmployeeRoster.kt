package com.example.data

/**
 * Daftar struktur Perangkat Desa, Kepala Dusun, RW, dan RT Desa Sukawangi.
 * Semua employeeId mematuhi regex firestore.rules: ^[a-z0-9_]+$
 */
object EmployeeRoster {
    val all: List<Employee> = listOf(
        // --- Perangkat Desa ---
        Employee("pd_01", "H. ROYADI SOPIYAN S.E. M.M", "Kepala Desa", EmployeeKategori.PERANGKAT_DESA, "Pimpinan & Operator"),
        Employee("pd_02", "Sekretaris Desa Sukawangi", "Sekretaris Desa", EmployeeKategori.PERANGKAT_DESA, "Sekretariat Desa"),
        Employee("pd_03", "Kaur Keuangan Desa", "Kaur Keuangan", EmployeeKategori.PERANGKAT_DESA, "Sekretariat Desa"),
        Employee("pd_04", "Kaur Tata Usaha & Umum", "Kaur TU & Umum", EmployeeKategori.PERANGKAT_DESA, "Sekretariat Desa"),
        Employee("pd_05", "Kaur Perencanaan", "Kaur Perencanaan", EmployeeKategori.PERANGKAT_DESA, "Sekretariat Desa"),
        Employee("pd_06", "Kasi Pemerintahan", "Kasi Pemerintahan", EmployeeKategori.PERANGKAT_DESA, "Pelaksana Teknis"),
        Employee("pd_07", "Kasi Kesejahteraan", "Kasi Kesejahteraan", EmployeeKategori.PERANGKAT_DESA, "Pelaksana Teknis"),
        Employee("pd_08", "Kasi Pelayanan", "Kasi Pelayanan", EmployeeKategori.PERANGKAT_DESA, "Pelaksana Teknis"),
        Employee("pd_09", "Operator Sistem Desa", "Operator Desa", EmployeeKategori.PERANGKAT_DESA, "Pimpinan & Operator"),
        Employee("pd_10", "Staf Administrasi Desa", "Staf Pelayanan", EmployeeKategori.PERANGKAT_DESA, "Pelaksana Teknis"),

        // --- Kepala Dusun, RW & RT ---
        Employee("kd_01", "Kepala Dusun I", "Kepala Dusun I", EmployeeKategori.DUSUN_RW_RT, "Dusun I"),
        Employee("kd_02", "Kepala Dusun II", "Kepala Dusun II", EmployeeKategori.DUSUN_RW_RT, "Dusun II"),
        Employee("kd_03", "Kepala Dusun III", "Kepala Dusun III", EmployeeKategori.DUSUN_RW_RT, "Dusun III"),
        Employee("rw_01", "Ketua RW 001", "Ketua RW 001", EmployeeKategori.DUSUN_RW_RT, "Dusun I / RW 001"),
        Employee("rw_02", "Ketua RW 002", "Ketua RW 002", EmployeeKategori.DUSUN_RW_RT, "Dusun I / RW 002"),
        Employee("rw_03", "Ketua RW 003", "Ketua RW 003", EmployeeKategori.DUSUN_RW_RT, "Dusun II / RW 003"),
        Employee("rw_04", "Ketua RW 004", "Ketua RW 004", EmployeeKategori.DUSUN_RW_RT, "Dusun II / RW 004"),
        Employee("rw_05", "Ketua RW 005", "Ketua RW 005", EmployeeKategori.DUSUN_RW_RT, "Dusun III / RW 005"),
        Employee("rt_01_01", "Ketua RT 001 / RW 001", "Ketua RT", EmployeeKategori.DUSUN_RW_RT, "Dusun I / RW 001"),
        Employee("rt_02_01", "Ketua RT 002 / RW 001", "Ketua RT", EmployeeKategori.DUSUN_RW_RT, "Dusun I / RW 001"),
        Employee("rt_01_02", "Ketua RT 001 / RW 002", "Ketua RT", EmployeeKategori.DUSUN_RW_RT, "Dusun I / RW 002"),
        Employee("rt_02_02", "Ketua RT 002 / RW 002", "Ketua RT", EmployeeKategori.DUSUN_RW_RT, "Dusun I / RW 002"),
        Employee("rt_01_03", "Ketua RT 001 / RW 003", "Ketua RT", EmployeeKategori.DUSUN_RW_RT, "Dusun II / RW 003"),
        Employee("rt_02_03", "Ketua RT 002 / RW 003", "Ketua RT", EmployeeKategori.DUSUN_RW_RT, "Dusun II / RW 003"),
        Employee("rt_01_04", "Ketua RT 001 / RW 004", "Ketua RT", EmployeeKategori.DUSUN_RW_RT, "Dusun II / RW 004"),
        Employee("rt_02_04", "Ketua RT 002 / RW 004", "Ketua RT", EmployeeKategori.DUSUN_RW_RT, "Dusun II / RW 004"),
        Employee("rt_01_05", "Ketua RT 001 / RW 005", "Ketua RT", EmployeeKategori.DUSUN_RW_RT, "Dusun III / RW 005"),
        Employee("rt_02_05", "Ketua RT 002 / RW 005", "Ketua RT", EmployeeKategori.DUSUN_RW_RT, "Dusun III / RW 005"),
    )

    fun findById(id: String): Employee? = all.firstOrNull { it.id == id }
}

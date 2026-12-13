package com.example.patungankos

data class Tagihan(
    var id: String = "",
    val namaItem: String = "",
    val totalHarga: Int = 0,
    val jumlahPenghuni: Int = 1,
    val patunganPerOrang: Int = 0,
    val penalang: String = "",
    val statusAnggota: Map<String, String> = emptyMap(),
    val statusLunas: Boolean = false,
    val waktuInput: Long = 0L
)
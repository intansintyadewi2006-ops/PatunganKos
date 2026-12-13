package com.example.patungankos

data class Anggota(
    val id: String = "",
    val nama: String = "",
    val password: String = "",
    val role: String = "anggota",
    val tanggalGabung: Long = 0L
)
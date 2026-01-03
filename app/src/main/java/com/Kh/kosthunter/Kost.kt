package com.Kh.kosthunter

data class Kost(
    var nama: String? = null,
    var alamat: String? = null,
    var harga: Int? = null,
    var noHp: String? = null,
    var foto: String? = null, // Kita isi dengan teks gambar (Base64)
    var jenis: String? = "Campur", // Putra, Putri, Campur
    var durasi: String? = "Bulanan" // Bulanan, Tahunan
)
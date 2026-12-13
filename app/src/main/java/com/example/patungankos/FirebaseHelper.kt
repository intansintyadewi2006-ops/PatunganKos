package com.example.patungankos

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

object FirebaseHelper {

    private val db = FirebaseFirestore.getInstance()
    private val tagihanRef = db.collection("tagihan")
    private val anggotaRef = db.collection("anggota")

    // ==================== BAGIAN ANGGOTA & LOGIN ====================

    // 1. Verifikasi Login Nama & Password
    fun login(
        nama: String,
        password: String,
        onSuccess: (Anggota) -> Unit,
        onFailure: (String) -> Unit
    ) {
        anggotaRef
            .whereEqualTo("nama", nama)
            .whereEqualTo("password", password)
            .limit(1)
            .get()
            .addOnSuccessListener { snap ->
                val d = snap.documents.firstOrNull()
                val a = d?.toObject(Anggota::class.java)?.copy(id = d.id)
                if (a == null) {
                    onFailure("Nama atau password salah")
                } else {
                    onSuccess(a)
                }
            }
            .addOnFailureListener {
                onFailure(it.message ?: "Gagal terhubung ke server")
            }
    }

    // 2. Listener Real-Time Daftar Anggota
    fun listenAnggota(
        onChange: (List<Anggota>) -> Unit,
        onError: (String) -> Unit
    ): ListenerRegistration =
        anggotaRef.orderBy("tanggalGabung").addSnapshotListener { snap, e ->
            if (e != null) {
                onError(e.message ?: "Gagal memuat anggota")
                return@addSnapshotListener
            }
            onChange(
                snap?.documents?.mapNotNull { d ->
                    d.toObject(Anggota::class.java)?.copy(id = d.id)
                } ?: emptyList()
            )
        }

    // 3. Tambah Anggota Baru (Cek duplikat nama terlebih dahulu)
    fun tambahAnggota(nama: String, password: String, onDone: (Boolean, String) -> Unit) {
        anggotaRef.whereEqualTo("nama", nama).limit(1).get()
            .addOnSuccessListener { s ->
                if (!s.isEmpty) {
                    onDone(false, "Nama sudah dipakai")
                    return@addOnSuccessListener
                }
                anggotaRef.add(
                    hashMapOf(
                        "nama" to nama,
                        "password" to password,
                        "role" to "anggota",
                        "tanggalGabung" to System.currentTimeMillis()
                    )
                )
                    .addOnSuccessListener { onDone(true, "Anggota ditambahkan") }
                    .addOnFailureListener { onDone(false, it.message ?: "Gagal menambah") }
            }
            .addOnFailureListener {
                onDone(false, it.message ?: "Gagal memeriksa nama")
            }
    }

    // 4. Hapus Anggota
    fun hapusAnggota(id: String, onDone: (Boolean) -> Unit) {
        anggotaRef.document(id).delete()
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    // ==================== BAGIAN TAGIHAN (CRUD & TRANSAKSI) ====================

    // 5. CREATE TAGIHAN (Versi 3 tahap: penalang otomatis LUNAS, lainnya BELUM_BAYAR)
    fun tambahTagihan(
        namaItem: String,
        totalHarga: Long,
        penalang: String,
        peserta: List<String>,
        onDone: (Boolean) -> Unit
    ) {
        if (peserta.isEmpty()) {
            onDone(false)
            return
        }
        val status = peserta.associateWith { if (it == penalang) "LUNAS" else "BELUM_BAYAR" }
        tagihanRef.add(
            hashMapOf(
                "namaItem" to namaItem,
                "totalHarga" to totalHarga,
                "jumlahPenghuni" to peserta.size,
                "patunganPerOrang" to totalHarga / peserta.size,
                "penalang" to penalang,
                "statusAnggota" to status,
                "statusLunas" to status.values.all { it == "LUNAS" },
                "waktuInput" to System.currentTimeMillis()
            )
        )
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    // Overload kompatibilitas Tahap 1 jika dipanggil dengan objek Tagihan
    fun tambahTagihan(
        tagihan: Tagihan,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        tagihanRef.add(tagihan)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onFailure(exception) }
    }

    // 6. READ REAL-TIME TAGIHAN (Dipertahankan dari Tahap 1)
    fun listenTagihanRealtime(
        onDataChanged: (List<Tagihan>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration =
        tagihanRef
            .orderBy("waktuInput", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    onError(error)
                    return@addSnapshotListener
                }

                val daftarTagihan = mutableListOf<Tagihan>()
                if (snapshots != null) {
                    for (doc in snapshots.documents) {
                        val item = doc.toObject(Tagihan::class.java)
                        if (item != null) {
                            item.id = doc.id
                            daftarTagihan.add(item)
                        }
                    }
                }
                onDataChanged(daftarTagihan)
            }

    // 7. UPDATE STATUS 3 TAHAP DENGAN TRANSACTION (Aman untuk klik bersamaan)
    fun ubahStatus(idTagihan: String, nama: String, statusBaru: String, onDone: (Boolean) -> Unit) {
        val ref = tagihanRef.document(idTagihan)
        db.runTransaction { tr ->
            @Suppress("UNCHECKED_CAST")
            val map = (tr.get(ref).get("statusAnggota") as? Map<String, String> ?: emptyMap()).toMutableMap()
            map[nama] = statusBaru
            tr.update(
                ref,
                mapOf(
                    "statusAnggota" to map,
                    "statusLunas" to map.values.all { it == "LUNAS" }
                )
            )
            null
        }
            .addOnSuccessListener { onDone(true) }
            .addOnFailureListener { onDone(false) }
    }

    // Dipertahankan dari Tahap 1 untuk kompatibilitas
    fun ubahStatusLunas(
        documentId: String,
        statusBaru: Boolean,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        tagihanCollectionUpdate(documentId, statusBaru, onSuccess, onFailure)
    }

    private fun tagihanCollectionUpdate(
        documentId: String,
        statusBaru: Boolean,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        tagihanRef.document(documentId)
            .update("statusLunas", statusBaru)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onFailure(exception) }
    }

    // 8. DELETE TAGIHAN (Dipertahankan dari Tahap 1)
    fun hapusTagihan(
        documentId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        tagihanRef.document(documentId)
            .delete()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onFailure(exception) }
    }
}
package com.example.patungankos

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class FirebaseHelper {

    private val db = FirebaseFirestore.getInstance()
    private val tagihanCollection = db.collection("tagihan")

    // 1. CREATE: Menambah catatan pengeluaran baru ke Firestore
    fun tambahTagihan(
        tagihan: Tagihan,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        tagihanCollection.add(tagihan)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onFailure(exception) }
    }

    // 2. READ (REAL-TIME): Mendengarkan perubahan data secara langsung di semua HP
    fun listenTagihanRealtime(
        onDataChanged: (List<Tagihan>) -> Unit,
        onError: (Exception) -> Unit
    ) {
        tagihanCollection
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
                            item.id = doc.id // Simpan Document ID untuk update/hapus
                            daftarTagihan.add(item)
                        }
                    }
                }
                onDataChanged(daftarTagihan)
            }
    }

    // 3. UPDATE: Mengubah status Lunas / Belum Lunas
    fun ubahStatusLunas(
        documentId: String,
        statusBaru: Boolean,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        tagihanCollection.document(documentId)
            .update("statusLunas", statusBaru)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onFailure(exception) }
    }

    // 4. DELETE: Menghapus catatan tagihan yang salah input
    fun hapusTagihan(
        documentId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        tagihanCollection.document(documentId)
            .delete()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onFailure(exception) }
    }
}
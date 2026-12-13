package com.example.patungankos

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.ListenerRegistration

class AnggotaActivity : AppCompatActivity() {
    private var listener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_anggota)

        findViewById<ImageButton>(R.id.btnBackAnggota).setOnClickListener {
            finish()
        }

        val namaAktif = getSharedPreferences("sesi", MODE_PRIVATE).getString("nama", "") ?: ""

        val adapter = AnggotaAdapter(namaAktif) { a ->
            AlertDialog.Builder(this)
                .setMessage("Hapus ${a.nama}?")
                .setPositiveButton("Hapus") { _, _ ->
                    FirebaseHelper.hapusAnggota(a.id) { ok ->
                        if (!ok) {
                            Toast.makeText(this, "Gagal menghapus", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        findViewById<RecyclerView>(R.id.rvAnggota).apply {
            layoutManager = LinearLayoutManager(this@AnggotaActivity)
            this.adapter = adapter
        }

        listener = FirebaseHelper.listenAnggota(
            onChange = { adapter.submit(it) },
            onError = { Toast.makeText(this, it, Toast.LENGTH_SHORT).show() }
        )

        val etNama = findViewById<EditText>(R.id.etNamaAnggotaBaru)
        val etPass = findViewById<EditText>(R.id.etPasswordAnggotaBaru)

        findViewById<Button>(R.id.btnTambahAnggota).setOnClickListener {
            val n = etNama.text.toString().trim()
            val p = etPass.text.toString()

            if (n.isEmpty() || p.isEmpty()) {
                Toast.makeText(this, "Nama dan password wajib diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            FirebaseHelper.tambahAnggota(n, p) { ok, pesan ->
                Toast.makeText(this, pesan, Toast.LENGTH_SHORT).show()
                if (ok) {
                    etNama.text.clear()
                    etPass.text.clear()
                }
            }
        }
    }

    override fun onDestroy() {
        listener?.remove()
        super.onDestroy()
    }
}
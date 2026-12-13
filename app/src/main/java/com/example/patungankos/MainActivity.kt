package com.example.patungankos

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.firestore.FirebaseFirestore
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    data class TagihanItem(
        val id: String,
        val judul: String,
        val totalHarga: Long,
        val jumlahOrang: Int,
        val perOrang: Long,
        val penalang: String,
        val statusLunas: Boolean
    )

    private lateinit var db: FirebaseFirestore
    private lateinit var tvAvatarInitial: TextView
    private lateinit var tvTanggalHeader: TextView
    private lateinit var tvGreetingNama: TextView
    private lateinit var tvTotalTagihan: TextView
    private lateinit var tvJumlahBelumLunas: TextView
    private lateinit var tvPenalangAktif: TextView
    private lateinit var lblFilterTagihan: TextView
    private lateinit var rvTagihan: RecyclerView

    private val daftarTagihan = mutableListOf(
        TagihanItem("", "", 0L, 1, 0L, "", false)
    ).apply { clear() }

    private lateinit var adapter: SimpleTagihanAdapter
    private var jumlahPenghuniAktif = 1
    private var namaUserAktif = "Intan"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        db = FirebaseFirestore.getInstance()

        tvAvatarInitial = findViewById(R.id.tvAvatarInitial)
        tvTanggalHeader = findViewById(R.id.tvTanggalHeader)
        tvGreetingNama = findViewById(R.id.tvGreetingNama)
        tvTotalTagihan = findViewById(R.id.tvTotalTagihan)
        tvJumlahBelumLunas = findViewById(R.id.tvJumlahBelumLunas)
        tvPenalangAktif = findViewById(R.id.tvPenalangAktif)
        lblFilterTagihan = findViewById(R.id.lblFilterTagihan)
        rvTagihan = findViewById(R.id.rvTagihan)

        val btnKelolaAnggota: ImageButton = findViewById(R.id.btnKelolaAnggota)
        val btnLogout: ImageButton = findViewById(R.id.btnLogout)
        val fabTambahTagihan: FloatingActionButton = findViewById(R.id.fabTambahTagihan)

        namaUserAktif = ambilNamaUserLogin()
        tvGreetingNama.text = "Halo, $namaUserAktif"
        tvAvatarInitial.text = namaUserAktif.take(1).uppercase()

        val formatTanggal = SimpleDateFormat("EEEE, d MMM", Locale("id", "ID"))
        tvTanggalHeader.text = formatTanggal.format(Date())

        adapter = SimpleTagihanAdapter { item ->
            ubahStatusLunas(item)
        }
        rvTagihan.layoutManager = LinearLayoutManager(this)
        rvTagihan.adapter = adapter

        pantauJumlahAnggota()
        pantauDaftarTagihan()

        btnKelolaAnggota.setOnClickListener {
            startActivity(Intent(this, AnggotaActivity::class.java))
        }

        btnLogout.setOnClickListener {
            hapusSesiLogin()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        fabTambahTagihan.setOnClickListener {
            tampilkanDialogTambahTagihan()
        }
    }

    private fun ambilNamaUserLogin(): String {
        val dariIntent = intent.getStringExtra("NAMA_USER")
            ?: intent.getStringExtra("nama")

        val dariPref = getSharedPreferences("sesi", MODE_PRIVATE)
            .getString("nama", null)

        val rawNama = (dariIntent ?: dariPref ?: "Intan").trim()
        return rawNama.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
    }

    private fun hapusSesiLogin() {
        getSharedPreferences("sesi", MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    private fun pantauJumlahAnggota() {
        db.collection("anggota").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                jumlahPenghuniAktif = maxOf(snapshot.size(), 1)
                lblFilterTagihan.text = "Real-time • ${snapshot.size()} org"
            }
        }
    }

    private fun pantauDaftarTagihan() {
        db.collection("tagihan").addSnapshotListener { snapshot, error ->
            if (error != null) {
                Toast.makeText(this, "Gagal memuat tagihan: ${error.message}", Toast.LENGTH_SHORT).show()
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener

            daftarTagihan.clear()
            var totalNominal = 0L
            var belumLunasCount = 0
            val penalangList = mutableListOf("").apply { clear() }

            for (doc in snapshot.documents) {
                val judul = doc.getString("namaTagihan") ?: doc.getString("judul") ?: "Tagihan"
                val totalHarga = doc.getLong("totalHarga") ?: doc.getLong("nominal") ?: 0L
                val jumlahOrang = (doc.getLong("jumlahPenghuni") ?: doc.getLong("jumlahAnggota") ?: jumlahPenghuniAktif.toLong()).toInt()
                val perOrang = doc.getLong("nominalPerOrang") ?: if (jumlahOrang != 0) totalHarga / jumlahOrang else totalHarga
                val penalang = doc.getString("penalang") ?: "-"
                val statusLunas = doc.getBoolean("statusLunas") ?: false

                totalNominal += totalHarga
                if (!statusLunas) belumLunasCount++
                if (penalang.isNotBlank() && penalang != "-" && !penalangList.contains(penalang)) {
                    penalangList.add(penalang)
                }

                daftarTagihan.add(
                    TagihanItem(
                        id = doc.id,
                        judul = judul,
                        totalHarga = totalHarga,
                        jumlahOrang = jumlahOrang,
                        perOrang = perOrang,
                        penalang = penalang,
                        statusLunas = statusLunas
                    )
                )
            }

            adapter.notifyDataSetChanged()

            val formatRupiah = NumberFormat.getNumberInstance(Locale("id", "ID"))
            tvTotalTagihan.text = "Rp ${formatRupiah.format(totalNominal)}"
            tvJumlahBelumLunas.text = "$belumLunasCount Item"
            tvPenalangAktif.text = if (penalangList.isEmpty()) "-" else penalangList.joinToString(" & ")
        }
    }

    private fun tampilkanDialogTambahTagihan() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 32, 56, 16)
        }

        val etJudul = EditText(this).apply {
            hint = "Nama kebutuhan (misal: Galon Air)"
        }
        val etNominal = EditText(this).apply {
            hint = "Total nominal Rp (misal: 20000)"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        val etPenalang = EditText(this).apply {
            hint = "Nama penalang"
            setText(namaUserAktif)
        }
        val etJumlahOrang = EditText(this).apply {
            hint = "Dibagi berapa penghuni"
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(jumlahPenghuniAktif.toString())
        }

        layout.addView(etJudul)
        layout.addView(etNominal)
        layout.addView(etPenalang)
        layout.addView(etJumlahOrang)

        AlertDialog.Builder(this)
            .setTitle("Tambah Tagihan Kos")
            .setView(layout)
            .setPositiveButton("Simpan") { _, _ ->
                val judul = etJudul.text.toString().trim()
                val total = etNominal.text.toString().toLongOrNull() ?: 0L
                val penalang = etPenalang.text.toString().trim().ifEmpty { namaUserAktif }
                val jmlOrang = (etJumlahOrang.text.toString().toIntOrNull() ?: jumlahPenghuniAktif).coerceAtLeast(1)

                if (judul.isEmpty() || total <= 0L) {
                    Toast.makeText(this, "Isi nama tagihan dan nominal dengan benar", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val perOrang = total / jmlOrang
                val dataTagihan = hashMapOf(
                    "namaTagihan" to judul,
                    "judul" to judul,
                    "totalHarga" to total,
                    "nominal" to total,
                    "jumlahPenghuni" to jmlOrang,
                    "nominalPerOrang" to perOrang,
                    "penalang" to penalang,
                    "statusLunas" to false,
                    "tanggal" to System.currentTimeMillis()
                )

                db.collection("tagihan").add(dataTagihan)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Tagihan berhasil disimpan", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Gagal menyimpan: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun ubahStatusLunas(item: TagihanItem) {
        val statusBaru = !item.statusLunas
        db.collection("tagihan").document(item.id)
            .update("statusLunas", statusBaru)
            .addOnSuccessListener {
                val label = if (statusBaru) "Lunas" else "Belum Lunas"
                Toast.makeText(this, "Status diubah menjadi $label", Toast.LENGTH_SHORT).show()
            }
    }

    private inner class SimpleTagihanAdapter(
        private val onItemClick: (TagihanItem) -> Unit
    ) : RecyclerView.Adapter<SimpleTagihanAdapter.ViewHolder>() {

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val text1: TextView = view.findViewById(android.R.id.text1)
            val text2: TextView = view.findViewById(android.R.id.text2)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = daftarTagihan[position]
            val formatRupiah = NumberFormat.getNumberInstance(Locale("id", "ID"))

            val statusTeks = if (item.statusLunas) "✅ LUNAS" else "⏳ BELUM LUNAS"
            holder.text1.text = "${item.judul}  •  $statusTeks"
            holder.text2.text = "Total Rp ${formatRupiah.format(item.totalHarga)} (Rp ${formatRupiah.format(item.perOrang)}/org × ${item.jumlahOrang}) • Penalang: ${item.penalang}"

            holder.itemView.setOnClickListener { onItemClick(item) }
        }

        override fun getItemCount(): Int = daftarTagihan.size
    }
}
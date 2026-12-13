package com.example.patungankos

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AnggotaAdapter(
    private val namaAktif: String,
    private val onHapus: (Anggota) -> Unit
) : RecyclerView.Adapter<AnggotaAdapter.VH>() {

    private val data = mutableListOf<Anggota>()

    @SuppressLint("NotifyDataSetChanged")
    fun submit(list: List<Anggota>) {
        data.clear()
        data.addAll(list)
        notifyDataSetChanged()
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val tvNama: TextView = v.findViewById(R.id.tvNamaAnggota)
        val tvRole: TextView = v.findViewById(R.id.tvRoleAnggota)
        val btnHapus: View = v.findViewById(R.id.btnHapusAnggota)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_anggota, parent, false))

    override fun getItemCount(): Int = data.size

    override fun onBindViewHolder(h: VH, position: Int) {
        val a = data[position]
        h.tvNama.text = a.nama
        h.tvRole.text = a.role
        h.btnHapus.visibility = if (a.nama == namaAktif) View.GONE else View.VISIBLE
        h.btnHapus.setOnClickListener { onHapus(a) }
    }
}
package com.example.patungankos

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("sesi", MODE_PRIVATE)
        if (prefs.getString("nama", null) != null) {
            bukaMain()
            return
        }

        setContentView(R.layout.activity_login)

        val etNama = findViewById<EditText>(R.id.etNamaLogin)
        val etPass = findViewById<EditText>(R.id.etPasswordLogin)
        val btn = findViewById<Button>(R.id.btnLogin)

        btn.setOnClickListener {
            val nama = etNama.text.toString().trim()
            val pass = etPass.text.toString()

            if (nama.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Nama dan password wajib diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btn.isEnabled = false
            FirebaseHelper.login(
                nama = nama,
                password = pass,
                onSuccess = { a ->
                    prefs.edit()
                        .putString("nama", a.nama)
                        .putString("role", a.role)
                        .apply()
                    bukaMain()
                },
                onFailure = { pesan ->
                    btn.isEnabled = true
                    Toast.makeText(this, pesan, Toast.LENGTH_LONG).show()
                }
            )
        }
    }

    private fun bukaMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
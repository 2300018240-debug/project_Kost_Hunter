package com.Kh.kosthunter

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class StartActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_start)

        val btnUser = findViewById<Button>(R.id.btnMasukUser)
        val btnAdmin = findViewById<Button>(R.id.btnMasukAdmin)

        // 1. Masuk sebagai User (Pencari Kost)
        btnUser.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.putExtra("IS_ADMIN", false) // Mode User
            startActivity(intent)
        }

        // 2. Masuk sebagai Admin (Pemilik)
        btnAdmin.setOnClickListener {
            showAdminLoginDialog()
        }
    }

    private fun showAdminLoginDialog() {
        val inputPass = EditText(this)
        inputPass.hint = "Password"
        inputPass.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD

        AlertDialog.Builder(this)
            .setTitle("Login Pemilik")
            .setMessage("Masukkan Password Admin (admin123)")
            .setView(inputPass)
            .setPositiveButton("Masuk") { _, _ ->
                val pass = inputPass.text.toString()
                if (pass == "admin123") { // Password sederhana
                    val intent = Intent(this, MainActivity::class.java)
                    intent.putExtra("IS_ADMIN", true) // Mode Admin
                    startActivity(intent)
                } else {
                    Toast.makeText(this, "Password Salah!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
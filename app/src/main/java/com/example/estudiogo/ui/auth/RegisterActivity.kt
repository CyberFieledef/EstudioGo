package com.example.estudiogo.ui.auth

import android.app.Activity
import android.content.Intent
import android.database.sqlite.SQLiteConstraintException
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.example.estudiogo.R
import com.example.estudiogo.data.SessionManager
import com.example.estudiogo.data.dao.EstudioGoDao
import com.example.estudiogo.data.db.EstudioGoDbHelper
import com.example.estudiogo.data.model.Usuario
import com.example.estudiogo.ui.panel.HomeActivity

class RegisterActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.login_2)

        val dao = EstudioGoDao(EstudioGoDbHelper(this))
        val session = SessionManager(this)

        val etNombre = findViewById<EditText>(R.id.editTextText)
        val etApellidos = findViewById<EditText>(R.id.editTextText2)
        val etEmail = findViewById<EditText>(R.id.editTextTextEmailAddress2)
        val etPassword = findViewById<EditText>(R.id.editTextNumberPassword2)
        val btnRegistrar = findViewById<Button>(R.id.button3)
        val tvVolver = findViewById<TextView>(R.id.tvVolverLogin)

        btnRegistrar.setOnClickListener {
            val nombre = etNombre.text.toString().trim()
            val apellidos = etApellidos.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val pass = etPassword.text.toString()

            if (nombre.isEmpty() || apellidos.isEmpty() || email.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val username = email.substringBefore("@").ifEmpty { nombre.lowercase() }
            try {
                val userId = dao.insertarUsuario(
                    Usuario(
                        nombre = nombre,
                        apellidos = apellidos,
                        username = username,
                        email = email,
                        passwordHash = SessionManager.hashPassword(pass)
                    )
                )
                session.guardarSesion(userId, nombre, email)
                val intent = Intent(this, HomeActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
            } catch (_: SQLiteConstraintException) {
                Toast.makeText(this, "El correo o usuario ya está registrado", Toast.LENGTH_SHORT).show()
            }
        }

        tvVolver.setOnClickListener { finish() }
    }
}

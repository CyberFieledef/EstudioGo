package com.example.estudiogo.ui.auth

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import com.example.estudiogo.R
import com.example.estudiogo.data.dao.EstudioGoDao
import com.example.estudiogo.data.db.EstudioGoDbHelper

class RecoverPasswordActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.login_3)

        val dao = EstudioGoDao(EstudioGoDbHelper(this))
        val etCorreo = findViewById<EditText>(R.id.editTextTextEmailAddress3)
        val btnCancelar = findViewById<Button>(R.id.button4)
        val btnRestablecer = findViewById<Button>(R.id.button5)

        btnCancelar.setOnClickListener { finish() }

        btnRestablecer.setOnClickListener {
            val correo = etCorreo.text.toString().trim()
            if (correo.isEmpty()) {
                Toast.makeText(this, "Ingresa tu correo registrado", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val usuario = dao.obtenerUsuarioPorUsernameOEmail(correo)
            if (usuario != null) {
                Toast.makeText(
                    this,
                    "Correo verificado para ${usuario.nombre}. Revisa tu bandeja.",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            } else {
                Toast.makeText(this, "No existe una cuenta con ese correo", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

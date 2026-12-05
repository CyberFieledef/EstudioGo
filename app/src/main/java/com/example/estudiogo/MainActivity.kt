package com.example.estudiogo

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.example.estudiogo.data.SessionManager
import com.example.estudiogo.data.dao.EstudioGoDao
import com.example.estudiogo.data.db.EstudioGoDbHelper
import com.example.estudiogo.data.model.Usuario
import com.example.estudiogo.ui.auth.RecoverPasswordActivity
import com.example.estudiogo.ui.auth.RegisterActivity
import com.example.estudiogo.ui.panel.HomeActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException

class MainActivity : Activity() {

    companion object {
        private const val REQ_GOOGLE_SIGN_IN = 9001
    }

    private lateinit var dao: EstudioGoDao
    private lateinit var session: SessionManager
    private lateinit var googleSignInClient: GoogleSignInClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        session = SessionManager(this)
        if (session.haySesionActiva()) {
            irAInicio()
            return
        }

        setContentView(R.layout.login_1)
        dao = EstudioGoDao(EstudioGoDbHelper(this))

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        val etUsuario = findViewById<EditText>(R.id.editTextTextEmailAddress)
        val etPassword = findViewById<EditText>(R.id.editTextNumberPassword)
        val btnLogin = findViewById<Button>(R.id.button2)
        val btnGoogle = findViewById<Button>(R.id.button)
        val tvOlvidaste = findViewById<TextView>(R.id.textView3)
        val tvRegistrate = findViewById<TextView>(R.id.textView5)

        btnLogin.setOnClickListener {
            val identificador = etUsuario.text.toString().trim()
            val pass = etPassword.text.toString()

            if (identificador.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Ingresa tu correo/usuario y contraseña", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val usuario = dao.obtenerUsuarioPorUsernameOEmail(identificador)
            val hash = SessionManager.hashPassword(pass)
            if (usuario != null && usuario.passwordHash == hash) {
                session.guardarSesion(usuario.id, usuario.nombre, usuario.email)
                irAInicio()
            } else {
                Toast.makeText(this, "Credenciales incorrectas", Toast.LENGTH_SHORT).show()
            }
        }

        btnGoogle.setOnClickListener {
            // Cerrar sesión previa de Google para que siempre muestre el selector real de cuentas del teléfono
            googleSignInClient.signOut().addOnCompleteListener {
                @Suppress("DEPRECATION")
                startActivityForResult(googleSignInClient.signInIntent, REQ_GOOGLE_SIGN_IN)
            }
        }

        tvOlvidaste.setOnClickListener {
            startActivity(Intent(this, RecoverPasswordActivity::class.java))
        }

        tvRegistrate.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_GOOGLE_SIGN_IN) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            try {
                val account = task.getResult(ApiException::class.java)
                val email = account.email
                val nombre = account.displayName ?: email?.substringBefore("@") ?: "Usuario"
                if (!email.isNullOrBlank()) {
                    iniciarConCuentaGoogle(nombre, email)
                } else {
                    Toast.makeText(this, "No se pudo obtener el correo de Google", Toast.LENGTH_SHORT).show()
                }
            } catch (e: ApiException) {
                Log.e("MainActivity", "Google Sign-In falló: code=${e.statusCode}", e)
                if (e.statusCode != 12501) { // 12501 = usuario canceló
                    Toast.makeText(this, "Error de Google Sign-In (${e.statusCode})", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun iniciarConCuentaGoogle(nombre: String, email: String) {
        val existente = dao.obtenerUsuarioPorUsernameOEmail(email)
        val userId = existente?.id ?: dao.insertarUsuario(
            Usuario(
                nombre = nombre,
                apellidos = "Google",
                username = email.substringBefore("@") + "_" + System.currentTimeMillis() % 1000,
                email = email,
                passwordHash = SessionManager.hashPassword("google")
            )
        )
        SessionManager.sembrarCuadernoInicialSiVacio(dao, userId)
        SessionManager.sembrarCuadernoInicialSiVacio(dao, userId)
        session.guardarSesion(userId, existente?.nombre ?: nombre, email)
        irAInicio()
    }

    private fun irAInicio() {
        startActivity(Intent(this, HomeActivity::class.java))
        finish()
    }
}

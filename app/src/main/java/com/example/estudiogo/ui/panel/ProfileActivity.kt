package com.example.estudiogo.ui.panel

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import com.example.estudiogo.R
import com.example.estudiogo.data.SessionManager
import com.example.estudiogo.data.dao.EstudioGoDao
import com.example.estudiogo.data.db.EstudioGoDbHelper

class ProfileActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.panel_6)

        val session = SessionManager(this)
        val dao = EstudioGoDao(EstudioGoDbHelper(this))
        val userId = session.obtenerUsuarioId()

        val cuadernos = if (userId > 0L) dao.listarCuadernosPorUsuario(userId) else emptyList()
        val totalCartas = cuadernos.flatMap { dao.listarTemasPorCuaderno(it.id) }
            .sumOf { dao.listarFlashcardsPorTema(it.id).size }

        findViewById<TextView>(R.id.textView36).text = session.obtenerNombre()
        findViewById<TextView>(R.id.textView35).text = session.obtenerEmail()
        findViewById<TextView>(R.id.textView60).text = cuadernos.size.toString()
        findViewById<TextView>(R.id.textView61).text = totalCartas.toString()

        findViewById<Button>(R.id.button14).setOnClickListener {
            startActivity(Intent(this, LogoutConfirmActivity::class.java))
        }
        findViewById<TextView>(R.id.textView40).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }
        findViewById<TextView>(R.id.textView41).setOnClickListener {
            startActivity(Intent(this, ProgressActivity::class.java))
            finish()
        }
    }
}

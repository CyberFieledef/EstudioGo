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

class ProgressActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.panel_7)

        val session = SessionManager(this)
        val dao = EstudioGoDao(EstudioGoDbHelper(this))
        val userId = session.obtenerUsuarioId()

        val allCards = if (userId > 0L) {
            dao.listarCuadernosPorUsuario(userId)
                .flatMap { dao.listarTemasPorCuaderno(it.id) }
                .flatMap { dao.listarFlashcardsPorTema(it.id) }
        } else {
            emptyList()
        }

        val aprendidas = allCards.count { it.estado.equals("aprendido", ignoreCase = true) }
        val dudo = allCards.count { it.estado.equals("dudo", ignoreCase = true) }
        val repasar = allCards.count {
            it.estado.equals("repasar", ignoreCase = true) ||
                it.estado.equals("pendiente", ignoreCase = true)
        }

        val racha = session.obtenerRachaDias()
        findViewById<TextView>(R.id.textView36).text = if (racha == 1) "1 día" else "$racha días"
        findViewById<TextView>(R.id.textView35).text =
            if (racha == 0) "¡Estudia hoy para empezar tu racha!" else "de racha seguida"

        findViewById<TextView>(R.id.textView60).text = aprendidas.toString()
        findViewById<TextView>(R.id.textView61).text = dudo.toString()
        findViewById<TextView>(R.id.textView62).text = repasar.toString()

        findViewById<Button>(R.id.button14).setOnClickListener {
            startActivity(Intent(this, LogoutConfirmActivity::class.java))
        }
        findViewById<TextView>(R.id.textView40).setOnClickListener { finish() }
        findViewById<TextView>(R.id.textView39).setOnClickListener {
            startActivity(Intent(this, CreateNotebookActivity::class.java))
        }
    }
}

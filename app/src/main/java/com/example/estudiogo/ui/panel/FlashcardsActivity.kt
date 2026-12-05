package com.example.estudiogo.ui.panel

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.example.estudiogo.R
import com.example.estudiogo.data.SessionManager
import com.example.estudiogo.data.dao.EstudioGoDao
import com.example.estudiogo.data.db.EstudioGoDbHelper
import com.example.estudiogo.data.model.Flashcard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FlashcardsActivity : Activity() {

    private lateinit var dao: EstudioGoDao
    private var cards: List<Flashcard> = emptyList()
    private var indiceActual = 0
    private var mostrandoRespuesta = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.panel_4)

        dao = EstudioGoDao(EstudioGoDbHelper(this))
        val cuadernoId = intent.getLongExtra(HomeActivity.EXTRA_CUADERNO_ID, -1L)
        val cuadernoNombre = intent.getStringExtra(HomeActivity.EXTRA_CUADERNO_NOMBRE) ?: "Cuaderno"
        val temaId = intent.getLongExtra(NotebookDetailActivity.EXTRA_TEMA_ID, -1L)

        findViewById<TextView>(R.id.textView36).text = cuadernoNombre

        cards = if (temaId > 0L) {
            dao.listarFlashcardsPorTema(temaId)
        } else {
            dao.listarTemasPorCuaderno(cuadernoId).flatMap { dao.listarFlashcardsPorTema(it.id) }
        }

        val tvContador = findViewById<TextView>(R.id.textView48)
        val tvEtiqueta = findViewById<TextView>(R.id.textView52)
        val tvContenido = findViewById<TextView>(R.id.textView50)
        val cardView = findViewById<LinearLayout>(R.id.view33)

        fun renderCard() {
            if (cards.isEmpty()) {
                tvContador.text = "0 tarjetas"
                tvEtiqueta.text = "SIN TARJETAS"
                tvContenido.text = "No hay flashcards registradas para este tema."
                return
            }
            val card = cards[indiceActual]
            tvContador.text = "Tarjeta ${indiceActual + 1} de ${cards.size} (${card.estado})"
            if (mostrandoRespuesta) {
                tvEtiqueta.text = "RESPUESTA"
                tvContenido.text = card.respuesta
            } else {
                tvEtiqueta.text = "PREGUNTA"
                tvContenido.text = card.pregunta
            }
        }

        cardView.setOnClickListener {
            if (cards.isNotEmpty()) {
                cardView.animate().rotationY(90f).setDuration(120).withEndAction {
                    mostrandoRespuesta = !mostrandoRespuesta
                    renderCard()
                    cardView.rotationY = -90f
                    cardView.animate().rotationY(0f).setDuration(120).start()
                }.start()
            }
        }

        fun marcarEstado(nuevoEstado: String) {
            if (cards.isEmpty()) return
            val card = cards[indiceActual]
            val fecha = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            dao.registrarRepasoFlashcard(card.id, nuevoEstado == "aprendido", nuevoEstado, fecha)
            SessionManager(this).registrarActividadHoy()
            Toast.makeText(this, "Marcada como '$nuevoEstado'", Toast.LENGTH_SHORT).show()
            mostrandoRespuesta = false
            indiceActual = (indiceActual + 1) % cards.size
            cards = if (temaId > 0L) {
                dao.listarFlashcardsPorTema(temaId)
            } else {
                dao.listarTemasPorCuaderno(cuadernoId).flatMap { dao.listarFlashcardsPorTema(it.id) }
            }
            renderCard()
        }

        findViewById<Button>(R.id.button10).setOnClickListener { marcarEstado("dudo") }
        findViewById<Button>(R.id.button12).setOnClickListener { marcarEstado("repasar") }
        findViewById<Button>(R.id.button11).setOnClickListener { marcarEstado("aprendido") }

        findViewById<TextView>(R.id.textView42).setOnClickListener { finish() }
        findViewById<TextView>(R.id.textView58).setOnClickListener {
            startActivity(Intent(this, QuizActivity::class.java).apply {
                putExtra(HomeActivity.EXTRA_CUADERNO_ID, cuadernoId)
                putExtra(HomeActivity.EXTRA_CUADERNO_NOMBRE, cuadernoNombre)
                putExtra(NotebookDetailActivity.EXTRA_TEMA_ID, temaId)
            })
            finish()
        }
        findViewById<TextView>(R.id.textView40).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }
        findViewById<TextView>(R.id.textView41).setOnClickListener {
            startActivity(Intent(this, ProgressActivity::class.java))
        }

        renderCard()
    }
}

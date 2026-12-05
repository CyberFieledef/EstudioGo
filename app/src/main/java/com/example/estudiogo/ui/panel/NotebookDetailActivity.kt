package com.example.estudiogo.ui.panel

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.estudiogo.R
import com.example.estudiogo.data.dao.EstudioGoDao
import com.example.estudiogo.data.db.EstudioGoDbHelper
import com.example.estudiogo.data.model.Tema

class NotebookDetailActivity : Activity() {

    private var cuadernoId: Long = -1L
    private var cuadernoNombre: String = ""
    private var temas: List<Tema> = emptyList()
    private var temaSeleccionadoId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.panel_3)

        cuadernoId = intent.getLongExtra(HomeActivity.EXTRA_CUADERNO_ID, -1L)
        cuadernoNombre = intent.getStringExtra(HomeActivity.EXTRA_CUADERNO_NOMBRE) ?: "Cuaderno"

        findViewById<TextView>(R.id.textView36).text = cuadernoNombre
        cargarTemas()

        findViewById<Button>(R.id.btnAgregarTemaIA).setOnClickListener {
            startActivity(Intent(this, CreateNotebookActivity::class.java).apply {
                putExtra(HomeActivity.EXTRA_CUADERNO_ID, cuadernoId)
                putExtra(HomeActivity.EXTRA_CUADERNO_NOMBRE, cuadernoNombre)
            })
        }

        findViewById<TextView>(R.id.textView46).setOnClickListener {
            startActivity(Intent(this, FlashcardsActivity::class.java).apply {
                putExtra(HomeActivity.EXTRA_CUADERNO_ID, cuadernoId)
                putExtra(HomeActivity.EXTRA_CUADERNO_NOMBRE, cuadernoNombre)
                putExtra(EXTRA_TEMA_ID, temaSeleccionadoId)
            })
        }

        findViewById<TextView>(R.id.textView58).setOnClickListener {
            startActivity(Intent(this, QuizActivity::class.java).apply {
                putExtra(HomeActivity.EXTRA_CUADERNO_ID, cuadernoId)
                putExtra(HomeActivity.EXTRA_CUADERNO_NOMBRE, cuadernoNombre)
                putExtra(EXTRA_TEMA_ID, temaSeleccionadoId)
            })
        }

        val abrirTutor = {
            val temaActual = temas.firstOrNull { it.id == temaSeleccionadoId }
            startActivity(Intent(this, ChatTutorActivity::class.java).apply {
                putExtra(EXTRA_TEMA_ID, temaSeleccionadoId)
                putExtra(ChatTutorActivity.EXTRA_TEMA_NOMBRE, temaActual?.nombre ?: cuadernoNombre)
                putExtra(ChatTutorActivity.EXTRA_TEMA_RESUMEN, temaActual?.resumen ?: "")
            })
        }
        findViewById<TextView>(R.id.tvTabTutorIA).setOnClickListener { abrirTutor() }
        findViewById<Button>(R.id.btnPreguntarTutorIA).setOnClickListener { abrirTutor() }

        findViewById<TextView>(R.id.textView40).setOnClickListener { finish() }
        findViewById<TextView>(R.id.textView39).setOnClickListener {
            startActivity(Intent(this, CreateNotebookActivity::class.java))
        }
        findViewById<TextView>(R.id.textView41).setOnClickListener {
            startActivity(Intent(this, ProgressActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        cargarTemas()
    }

    private fun cargarTemas() {
        val dao = EstudioGoDao(EstudioGoDbHelper(this))
        temas = dao.listarTemasPorCuaderno(cuadernoId)
        val totalCartas = temas.sumOf { dao.listarFlashcardsPorTema(it.id).size }

        findViewById<TextView>(R.id.textView35).text = "${temas.size} Temas - $totalCartas Cartas"

        val llTemas = findViewById<LinearLayout>(R.id.llListaTemas)
        val tvTituloTema = findViewById<TextView>(R.id.tvTituloTemaSeleccionado)
        val tvResumen = findViewById<TextView>(R.id.textView50)
        val tvPuntos = findViewById<TextView>(R.id.textView54)

        llTemas.removeAllViews()

        fun seleccionarTema(tema: Tema) {
            temaSeleccionadoId = tema.id
            tvTituloTema.text = tema.nombre
            tvResumen.text = tema.resumen ?: "Sin resumen disponible."
            tvPuntos.text = tema.puntosClave ?: "Sin puntos clave registrados."
        }

        temas.forEach { tema ->
            val tvTema = TextView(this).apply {
                text = tema.nombre
                setTextColor(Color.WHITE)
                textSize = 15f
                setBackgroundResource(R.drawable.box7)
                setPadding(32, 24, 32, 24)
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.bottomMargin = 14
                layoutParams = params
                setOnClickListener { seleccionarTema(tema) }
            }
            llTemas.addView(tvTema)
        }

        if (temas.isNotEmpty()) {
            seleccionarTema(temas.first())
        }
    }

    companion object {
        const val EXTRA_TEMA_ID = "extra_tema_id"
    }
}

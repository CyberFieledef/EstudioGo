package com.example.estudiogo.ui.panel

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import com.example.estudiogo.R
import com.example.estudiogo.data.dao.EstudioGoDao
import com.example.estudiogo.data.db.EstudioGoDbHelper
import com.example.estudiogo.data.model.BancoPregunta
import com.example.estudiogo.data.model.Cuestionario
import com.example.estudiogo.data.model.CuestionarioPregunta
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class QuizActivity : Activity() {

    private lateinit var dao: EstudioGoDao
    private var preguntas: List<BancoPregunta> = emptyList()
    private var indice = 0
    private var aciertos = 0
    private val respuestas = mutableListOf<Triple<Long, String, Boolean>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.panel_5)

        dao = EstudioGoDao(EstudioGoDbHelper(this))
        val cuadernoId = intent.getLongExtra(HomeActivity.EXTRA_CUADERNO_ID, -1L)
        val cuadernoNombre = intent.getStringExtra(HomeActivity.EXTRA_CUADERNO_NOMBRE) ?: "Cuaderno"
        var temaId = intent.getLongExtra(NotebookDetailActivity.EXTRA_TEMA_ID, -1L)

        if (temaId <= 0L) {
            temaId = dao.listarTemasPorCuaderno(cuadernoId).firstOrNull()?.id ?: -1L
        }

        preguntas = if (temaId > 0L) dao.listarPreguntasPorTema(temaId) else emptyList()

        val tvProgreso = findViewById<TextView>(R.id.textView29)
        val tvEnunciado = findViewById<TextView>(R.id.textView50)
        val rgOpciones = findViewById<RadioGroup>(R.id.rgOpciones)
        val rbA = findViewById<RadioButton>(R.id.radioButton)
        val rbB = findViewById<RadioButton>(R.id.radioButton2)
        val rbC = findViewById<RadioButton>(R.id.radioButton3)
        val btnResponder = findViewById<Button>(R.id.btnResponderTest)

        fun renderPregunta() {
            rgOpciones.clearCheck()
            if (preguntas.isEmpty()) {
                tvProgreso.text = "Sin preguntas"
                tvEnunciado.text = "No hay preguntas registradas para este tema."
                btnResponder.isEnabled = false
                return
            }
            val p = preguntas[indice]
            tvProgreso.text = "Pregunta ${indice + 1} de ${preguntas.size}"
            tvEnunciado.text = p.enunciado
            rbA.text = "A) ${p.opcionA}"
            rbB.text = "B) ${p.opcionB}"
            rbC.text = "C) ${p.opcionC}"
        }

        btnResponder.setOnClickListener {
            if (preguntas.isEmpty()) return@setOnClickListener
            val seleccion = when (rgOpciones.checkedRadioButtonId) {
                R.id.radioButton -> "A"
                R.id.radioButton2 -> "B"
                R.id.radioButton3 -> "C"
                else -> {
                    Toast.makeText(this, "Selecciona una opción", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
            }

            val actual = preguntas[indice]
            val esCorrecta = seleccion.equals(actual.correcta, ignoreCase = true)
            if (esCorrecta) aciertos++
            respuestas.add(Triple(actual.id, seleccion, esCorrecta))

            if (indice + 1 < preguntas.size) {
                indice++
                renderPregunta()
            } else {
                val calificacion = if (preguntas.isNotEmpty()) (aciertos * 100.0) / preguntas.size else 0.0
                com.example.estudiogo.data.SessionManager(this).registrarActividadHoy()
                val cuestionarioId = dao.insertarCuestionario(
                    Cuestionario(
                        temaId = temaId,
                        titulo = "Test - $cuadernoNombre"
                    )
                )
                respuestas.forEachIndexed { idx, (preguntaId, respUsuario, correcta) ->
                    dao.insertarCuestionarioPregunta(
                        CuestionarioPregunta(
                            cuestionarioId = cuestionarioId,
                            preguntaId = preguntaId,
                            orden = idx + 1,
                            respuestaUsuario = respUsuario,
                            esCorrecta = correcta
                        )
                    )
                }
                android.app.AlertDialog.Builder(this)
                    .setTitle("¡Test completado!")
                    .setMessage("Resultado: $aciertos / ${preguntas.size} (${calificacion.toInt()}%)\n\n¡Sigue practicando para mantener tu racha diaria!")
                    .setPositiveButton("Aceptar") { _, _ -> finish() }
                    .setCancelable(false)
                    .show()
            }
        }

        findViewById<TextView>(R.id.textView42).setOnClickListener { finish() }
        findViewById<TextView>(R.id.textView46).setOnClickListener {
            startActivity(Intent(this, FlashcardsActivity::class.java).apply {
                putExtra(HomeActivity.EXTRA_CUADERNO_ID, cuadernoId)
                putExtra(HomeActivity.EXTRA_CUADERNO_NOMBRE, cuadernoNombre)
                putExtra(NotebookDetailActivity.EXTRA_TEMA_ID, temaId)
            })
            finish()
        }

        renderPregunta()
    }
}

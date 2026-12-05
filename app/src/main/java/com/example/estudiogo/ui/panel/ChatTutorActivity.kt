package com.example.estudiogo.ui.panel

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.example.estudiogo.R
import com.example.estudiogo.data.SessionManager
import com.example.estudiogo.data.ai.GeminiService
import com.example.estudiogo.data.dao.EstudioGoDao
import com.example.estudiogo.data.db.EstudioGoDbHelper
import com.example.estudiogo.data.model.ChatTutor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ChatTutorActivity : Activity() {

    private lateinit var dao: EstudioGoDao
    private lateinit var session: SessionManager
    private lateinit var llMensajes: LinearLayout
    private lateinit var svChat: ScrollView

    private var temaId: Long = -1L
    private var temaNombre: String = "Tema"
    private var temaResumen: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.panel_chat_tutor)

        dao = EstudioGoDao(EstudioGoDbHelper(this))
        session = SessionManager(this)

        temaId = intent.getLongExtra(NotebookDetailActivity.EXTRA_TEMA_ID, -1L)
        temaNombre = intent.getStringExtra(EXTRA_TEMA_NOMBRE) ?: "Tema"
        temaResumen = intent.getStringExtra(EXTRA_TEMA_RESUMEN) ?: ""

        findViewById<TextView>(R.id.tvTemaTutor).text = temaNombre
        findViewById<TextView>(R.id.tvVolverTutor).setOnClickListener { finish() }

        llMensajes = findViewById(R.id.llMensajesTutor)
        svChat = findViewById(R.id.svChatTutor)

        val etPregunta = findViewById<EditText>(R.id.etPreguntaTutor)
        val btnEnviar = findViewById<Button>(R.id.btnEnviarTutor)

        cargarHistorial()

        btnEnviar.setOnClickListener {
            val texto = etPregunta.text.toString().trim()
            if (texto.isEmpty()) return@setOnClickListener
            if (temaId <= 0L) {
                Toast.makeText(this, "Selecciona primero un tema", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val userId = session.obtenerUsuarioId()
            etPregunta.setText("")
            btnEnviar.isEnabled = false

            dao.insertarMensajeChatTutor(
                ChatTutor(
                    temaId = temaId,
                    rol = "estudiante",
                    tipoMensaje = "duda",
                    mensaje = texto
                )
            )
            agregarBurbuja("estudiante", texto)

            CoroutineScope(Dispatchers.IO).launch {
                val respuesta = GeminiService.responderTutor(temaNombre, temaResumen, texto)
                    ?: "No pude conectarme con la IA en este momento. Intenta de nuevo."

                dao.insertarMensajeChatTutor(
                    ChatTutor(
                        temaId = temaId,
                        rol = "ia",
                        tipoMensaje = "explicacion",
                        mensaje = respuesta
                    )
                )

                withContext(Dispatchers.Main) {
                    agregarBurbuja("ia", respuesta)
                    btnEnviar.isEnabled = true
                }
            }
        }
    }

    private fun cargarHistorial() {
        llMensajes.removeAllViews()
        if (temaId <= 0L) return
        val mensajes = dao.listarMensajesChatTutor(temaId)
        if (mensajes.isEmpty()) {
            agregarBurbuja("ia", "¡Hola! Soy tu Tutor IA. Pregúntame cualquier duda sobre \"$temaNombre\".")
        } else {
            mensajes.forEach { agregarBurbuja(it.rol, it.mensaje) }
        }
    }

    private fun agregarBurbuja(rol: String, mensaje: String) {
        val esEstudiante = rol == "estudiante"
        val contenedor = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = if (esEstudiante) Gravity.END else Gravity.START
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.bottomMargin = 16
            layoutParams = params
        }

        val tv = TextView(this).apply {
            text = mensaje
            setTextColor(if (esEstudiante) Color.parseColor("#0F291E") else Color.WHITE)
            textSize = 14f
            setBackgroundResource(if (esEstudiante) R.drawable.box6 else R.drawable.box9)
            setPadding(28, 20, 28, 20)
            maxWidth = (resources.displayMetrics.widthPixels * 0.78).toInt()
        }

        contenedor.addView(tv)
        llMensajes.addView(contenedor)
        svChat.post { svChat.fullScroll(View.FOCUS_DOWN) }
    }

    companion object {
        const val EXTRA_TEMA_NOMBRE = "extra_tema_nombre"
        const val EXTRA_TEMA_RESUMEN = "extra_tema_resumen"
    }
}

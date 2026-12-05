package com.example.estudiogo.ui.panel

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.estudiogo.MainActivity
import com.example.estudiogo.R
import com.example.estudiogo.data.SessionManager
import com.example.estudiogo.data.dao.EstudioGoDao
import com.example.estudiogo.data.db.EstudioGoDbHelper
import com.example.estudiogo.data.model.Cuaderno

class HomeActivity : Activity() {

    private lateinit var dao: EstudioGoDao
    private lateinit var session: SessionManager
    private lateinit var llLista: LinearLayout
    private lateinit var tvTituloLista: TextView
    private var todosLosCuadernos: List<Cuaderno> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        session = SessionManager(this)
        if (!session.haySesionActiva()) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.panel_1)
        dao = EstudioGoDao(EstudioGoDbHelper(this))

        llLista = findViewById(R.id.llListaCuadernos)
        tvTituloLista = findViewById(R.id.textView14)

        val ivAvatar = findViewById<ImageView>(R.id.view4)
        val btnSubirApuntes = findViewById<Button>(R.id.button6)
        val tvPlus = findViewById<TextView>(R.id.textView18)
        val tvProgreso = findViewById<TextView>(R.id.textView20)
        val etBuscar = findViewById<EditText>(R.id.etBuscarCuaderno)

        ivAvatar.setOnClickListener {
            startActivity(Intent(this, ProfileMenuActivity::class.java))
        }

        val abrirCrear = {
            startActivity(Intent(this, CreateNotebookActivity::class.java))
        }
        btnSubirApuntes.setOnClickListener { abrirCrear() }
        tvPlus.setOnClickListener { abrirCrear() }

        tvProgreso.setOnClickListener {
            startActivity(Intent(this, ProgressActivity::class.java))
        }

        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                mostrarCuadernos(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    override fun onResume() {
        super.onResume()
        val racha = session.obtenerRachaDias()
        val rachaTxt = if (racha == 1) "1 día" else "$racha días"
        findViewById<TextView>(R.id.textView8).text =
            "Hola, ${session.obtenerNombre()}  •  🔥 $rachaTxt"

        val userId = session.obtenerUsuarioId()
        if (userId > 0L) {
            todosLosCuadernos = dao.listarCuadernosPorUsuario(userId)
            mostrarCuadernos(findViewById<EditText>(R.id.etBuscarCuaderno).text.toString())
        }
    }

    private fun mostrarCuadernos(filtro: String) {
        val filtrados = if (filtro.isBlank()) {
            todosLosCuadernos
        } else {
            todosLosCuadernos.filter { it.nombre.contains(filtro, ignoreCase = true) }
        }

        tvTituloLista.text = "Mis Cuadernos ( ${filtrados.size} )"
        llLista.removeAllViews()

        if (filtrados.isEmpty()) {
            val tvVacio = TextView(this).apply {
                text = "📚 Aún no tienes cuadernos.\nToca 'SUBIR APUNTES' o '+' para crear tu primer cuaderno con IA."
                setTextColor(Color.parseColor("#BCEAD5"))
                textSize = 14f
                gravity = android.view.Gravity.CENTER
                setBackgroundResource(R.drawable.bg_card_modern)
                setPadding(40, 48, 40, 48)
            }
            llLista.addView(tvVacio)
            return
        }

        filtrados.forEach { cuaderno ->
            val temas = dao.listarTemasPorCuaderno(cuaderno.id)
            val flashcards = temas.flatMap { dao.listarFlashcardsPorTema(it.id) }
            val totalCartas = flashcards.size
            val aprendidas = flashcards.count { it.estado == "aprendido" || it.estado == "dominada" }
            val porcentaje = if (totalCartas > 0) (aprendidas * 100) / totalCartas else 0

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_card_modern)
                setPadding(36, 28, 36, 28)
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.bottomMargin = 20
                layoutParams = params
                setOnClickListener {
                    val intent = Intent(this@HomeActivity, NotebookDetailActivity::class.java).apply {
                        putExtra(EXTRA_CUADERNO_ID, cuaderno.id)
                        putExtra(EXTRA_CUADERNO_NOMBRE, cuaderno.nombre)
                    }
                    startActivity(intent)
                }
                setOnLongClickListener {
                    android.app.AlertDialog.Builder(this@HomeActivity)
                        .setTitle("Eliminar cuaderno")
                        .setMessage("¿Seguro que quieres eliminar '${cuaderno.nombre}'?")
                        .setPositiveButton("Eliminar") { _, _ ->
                            dao.eliminarCuaderno(cuaderno.id)
                            todosLosCuadernos = dao.listarCuadernosPorUsuario(session.obtenerUsuarioId())
                            mostrarCuadernos(findViewById<EditText>(R.id.etBuscarCuaderno).text.toString())
                        }
                        .setNegativeButton("Cancelar", null)
                        .show()
                    true
                }
            }

            val tvChipMateria = TextView(this).apply {
                text = cuaderno.materia.uppercase()
                setTextColor(Color.parseColor("#0F291E"))
                textSize = 11f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setBackgroundResource(R.drawable.box6)
                setPadding(16, 4, 16, 4)
                val p = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                p.bottomMargin = 8
                layoutParams = p
            }

            val tvNombre = TextView(this).apply {
                text = cuaderno.nombre
                setTextColor(Color.WHITE)
                textSize = 18f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }
            val tvInfo = TextView(this).apply {
                text = "${temas.size} Temas  •  $totalCartas Cartas  •  $porcentaje% dominado"
                setTextColor(Color.parseColor("#30CC95"))
                textSize = 13f
            }

            val pbProgreso = android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = porcentaje
                val p = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    12
                )
                p.topMargin = 12
                layoutParams = p
            }

            card.addView(tvChipMateria)
            card.addView(tvNombre)
            card.addView(tvInfo)
            card.addView(pbProgreso)
            llLista.addView(card)
        }
    }

    companion object {
        const val EXTRA_CUADERNO_ID = "extra_cuaderno_id"
        const val EXTRA_CUADERNO_NOMBRE = "extra_cuaderno_nombre"
    }
}

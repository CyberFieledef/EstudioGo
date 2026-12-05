package com.example.estudiogo.ui.panel

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import com.example.estudiogo.R
import com.example.estudiogo.data.SessionManager
import com.example.estudiogo.data.ai.GeminiService
import com.example.estudiogo.data.ai.GeminiService.aFlashcards
import com.example.estudiogo.data.ai.GeminiService.aPreguntas
import com.example.estudiogo.data.ai.GeminiService.aTema
import com.example.estudiogo.data.ai.MaterialExtractor
import com.example.estudiogo.data.dao.EstudioGoDao
import com.example.estudiogo.data.db.EstudioGoDbHelper
import com.example.estudiogo.data.model.BancoPregunta
import com.example.estudiogo.data.model.Cuaderno
import com.example.estudiogo.data.model.Flashcard
import com.example.estudiogo.data.model.Material
import com.example.estudiogo.data.model.Tema
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CreateNotebookActivity : Activity() {

    companion object {
        private const val REQ_CAMARA = 1001
        private const val REQ_PDF    = 1002
        private const val REQ_IMAGEN = 1003
    }

    private var materialUri: Uri? = null
    private var materialTipo: String = ""
    private var paginasExtraidas: List<Bitmap> = emptyList()
    private var textoDocumentoExtraido: String = ""
    private var cuadernoExistenteId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.panel_2)

        cuadernoExistenteId = intent.getLongExtra(HomeActivity.EXTRA_CUADERNO_ID, -1L)
        val nombreExistente = intent.getStringExtra(HomeActivity.EXTRA_CUADERNO_NOMBRE)

        val dao = EstudioGoDao(EstudioGoDbHelper(this))
        val session = SessionManager(this)

        val etNombre    = findViewById<EditText>(R.id.etNombreCuaderno)
        val etMateria   = findViewById<EditText>(R.id.etMateriaCuaderno)
        val btnCamara   = findViewById<Button>(R.id.button7)
        val btnPdf      = findViewById<Button>(R.id.button8)
        val tvArchivo   = findViewById<TextView>(R.id.tvArchivoSeleccionado)
        val swTemas     = findViewById<Switch>(R.id.switch1)
        val swFlash     = findViewById<Switch>(R.id.switch2)
        val swTest      = findViewById<Switch>(R.id.switch5)
        val btnGenerar  = findViewById<Button>(R.id.button9)

        if (cuadernoExistenteId > 0L && !nombreExistente.isNullOrBlank()) {
            etNombre.setText(nombreExistente)
            etNombre.hint = "Tema o enfoque nuevo para '$nombreExistente'"
            btnGenerar.text = "Añadir al Cuaderno con IA"
        }

        // ── Seleccionar material ─────────────────────────────────────────

        btnCamara.setOnClickListener {
            // Intentar cámara nativa primero
            val camaraIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            if (camaraIntent.resolveActivity(packageManager) != null) {
                startActivityForResult(camaraIntent, REQ_CAMARA)
            } else {
                // Fallback: galería de imágenes
                val galeria = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
                startActivityForResult(galeria, REQ_IMAGEN)
            }
        }

        btnPdf.setOnClickListener {
            val picker = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                putExtra(
                    Intent.EXTRA_MIME_TYPES,
                    arrayOf(
                        "application/pdf",
                        "text/plain",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                    )
                )
            }
            startActivityForResult(Intent.createChooser(picker, "Selecciona PDF, Word o TXT"), REQ_PDF)
        }

        // ── Generar cuaderno ─────────────────────────────────────────────

        btnGenerar.setOnClickListener {
            val nombre = etNombre.text.toString().trim()
            if (nombre.isEmpty()) {
                Toast.makeText(this, "Escribe un nombre para el cuaderno", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val usarIA = swTemas.isChecked || swFlash.isChecked || swTest.isChecked

            btnGenerar.isEnabled = false
            btnGenerar.text = if (paginasExtraidas.isNotEmpty())
                "Analizando tu material con IA…"
            else if (usarIA)
                "Generando con IA…"
            else
                "Guardando…"

            CoroutineScope(Dispatchers.IO).launch {
                val userId = session.obtenerUsuarioId()

                // 1. Crear cuaderno o usar el existente
                val materia = etMateria.text.toString().trim().ifEmpty { "General" }
                val cuadernoId = if (cuadernoExistenteId > 0L) {
                    cuadernoExistenteId
                } else {
                    dao.insertarCuaderno(
                        Cuaderno(usuarioId = userId, nombre = nombre, materia = materia)
                    )
                }

                // 2. Registrar material en BD (si existe)
                if (materialUri != null && materialTipo.isNotEmpty()) {
                    val tituloMat = materialUri?.lastPathSegment ?: "Material $materialTipo"
                    dao.insertarMaterial(
                        Material(
                            cuadernoId = cuadernoId,
                            tipo = materialTipo,
                            titulo = tituloMat,
                            uri = materialUri.toString(),
                            estadoProcesamiento = "procesado"
                        )
                    )
                }

                // 3. Generar con Gemini
                if (usarIA) {
                    /*
                     * - Si hay páginas extraídas  → Gemini analiza el material real del usuario
                     * - Si no hay material        → Gemini genera desde su propio conocimiento
                     */
                    val resultado = GeminiService.generarCuaderno(
                        tituloCuaderno    = nombre,
                        paginas           = paginasExtraidas,
                        generarFlashcards = swFlash.isChecked,
                        generarTest       = swTest.isChecked,
                        textoMaterial     = textoDocumentoExtraido
                    )

                    if (resultado != null && resultado.temas.isNotEmpty()) {
                        resultado.temas.forEach { temaGen ->
                            val temaId = dao.insertarTema(temaGen.aTema(cuadernoId))
                            if (swFlash.isChecked) temaGen.aFlashcards(temaId).forEach { dao.insertarFlashcard(it) }
                            if (swTest.isChecked)  temaGen.aPreguntas(temaId).forEach { dao.insertarPregunta(it) }
                        }
                        val totalT = resultado.temas.size
                        val totalF = resultado.temas.sumOf { it.flashcards.size }
                        val totalQ = resultado.temas.sumOf { it.preguntas.size }
                        val fuente = if (paginasExtraidas.isNotEmpty()) "tu material" else "conocimiento general"
                        withContext(Dispatchers.Main) {
                            Toast.makeText(
                                this@CreateNotebookActivity,
                                "✓ '$nombre' generado desde $fuente: $totalT temas, $totalF flashcards, $totalQ preguntas",
                                Toast.LENGTH_LONG
                            ).show()
                            finish()
                        }
                    } else {
                        generarFallback(dao, cuadernoId, nombre, swFlash.isChecked, swTest.isChecked)
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@CreateNotebookActivity, "Cuaderno guardado (IA no disponible)", Toast.LENGTH_LONG).show()
                            finish()
                        }
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@CreateNotebookActivity, "Cuaderno '$nombre' guardado", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }

                withContext(Dispatchers.Main) {
                    btnGenerar.isEnabled = true
                    btnGenerar.text = "Generar Cuaderno"
                }
            }
        }
    }

    // ── Resultados del selector de archivo / cámara ──────────────────────

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return

        val tvArchivo = findViewById<TextView>(R.id.tvArchivoSeleccionado)

        when (requestCode) {
            REQ_CAMARA -> {
                // La cámara devuelve el thumbnail en data.extras
                val bitmap = data?.extras?.get("data") as? Bitmap
                if (bitmap != null) {
                    materialTipo = "IMAGEN"
                    paginasExtraidas = listOf(bitmap)
                    tvArchivo.text = "✓ Foto capturada (1 imagen lista para analizar)"
                } else {
                    Toast.makeText(this, "No se pudo obtener la foto", Toast.LENGTH_SHORT).show()
                }
            }

            REQ_IMAGEN -> {
                val uri = data?.data ?: return
                materialUri = uri
                materialTipo = "IMAGEN"
                tvArchivo.text = "⏳ Cargando imagen…"
                CoroutineScope(Dispatchers.IO).launch {
                    paginasExtraidas = MaterialExtractor.extraerPaginas(this@CreateNotebookActivity, uri, "IMAGEN")
                    withContext(Dispatchers.Main) {
                        tvArchivo.text = if (paginasExtraidas.isNotEmpty())
                            "✓ Imagen lista para analizar"
                        else
                            "⚠ No se pudo cargar la imagen"
                    }
                }
            }

            REQ_PDF -> {
                val uri = data?.data ?: return
                materialUri = uri
                val mime = contentResolver.getType(uri).orEmpty()
                val nombreArch = uri.lastPathSegment.orEmpty().lowercase()
                tvArchivo.text = "⏳ Procesando documento…"
                CoroutineScope(Dispatchers.IO).launch {
                    if (mime.contains("text") || nombreArch.endsWith(".txt")) {
                        materialTipo = "TXT"
                        paginasExtraidas = emptyList()
                        textoDocumentoExtraido = runCatching {
                            contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                        }.getOrDefault("")
                    } else if (mime.contains("word") || nombreArch.endsWith(".docx")) {
                        materialTipo = "DOCX"
                        paginasExtraidas = emptyList()
                        textoDocumentoExtraido = extraerTextoDocx(uri)
                    } else {
                        materialTipo = "PDF"
                        textoDocumentoExtraido = ""
                        paginasExtraidas = MaterialExtractor.extraerPaginas(this@CreateNotebookActivity, uri, "PDF")
                    }
                    withContext(Dispatchers.Main) {
                        tvArchivo.text = when {
                            paginasExtraidas.isNotEmpty() -> "✓ PDF listo (${paginasExtraidas.size} página(s) para analizar)"
                            textoDocumentoExtraido.isNotBlank() -> "✓ Documento $materialTipo listo para analizar"
                            else -> "⚠ No se pudo leer el documento"
                        }
                    }
                }
            }
        }
    }

    private fun extraerTextoDocx(uri: Uri): String {
        return runCatching {
            contentResolver.openInputStream(uri)?.use { input ->
                java.util.zip.ZipInputStream(input).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        if (entry.name == "word/document.xml") {
                            val xml = zip.bufferedReader().readText()
                            return xml.replace(Regex("<[^>]+>"), " ")
                                .replace(Regex("\\s+"), " ")
                                .trim()
                        }
                        entry = zip.nextEntry
                    }
                    ""
                }
            }.orEmpty()
        }.getOrDefault("")
    }

    // ── Fallback si Gemini no responde ───────────────────────────────────

    private fun generarFallback(
        dao: EstudioGoDao,
        cuadernoId: Long,
        nombre: String,
        conFlash: Boolean,
        conTest: Boolean
    ) {
        val temaId = dao.insertarTema(
            Tema(cuadernoId = cuadernoId, nombre = "1. Introducción a $nombre",
                resumen = "Resumen general de $nombre.", puntosClave = "Concepto clave 1\nConcepto clave 2")
        )
        if (conFlash) dao.insertarFlashcard(
            Flashcard(temaId = temaId, pregunta = "¿Cuál es el objetivo principal de $nombre?",
                respuesta = "Comprender los fundamentos de $nombre.", estado = "pendiente", origen = "MANUAL")
        )
        if (conTest) dao.insertarPregunta(
            BancoPregunta(temaId = temaId, enunciado = "¿Qué describe mejor a $nombre?",
                opcionA = "Es un área clave de estudio", opcionB = "No tiene aplicaciones",
                opcionC = "Ninguna de las anteriores", correcta = "A", origen = "MANUAL")
        )
    }
}

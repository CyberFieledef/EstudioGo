package com.example.estudiogo.data.ai

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.estudiogo.BuildConfig
import com.example.estudiogo.data.model.BancoPregunta
import com.example.estudiogo.data.model.Flashcard
import com.example.estudiogo.data.model.Tema
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

/**
 * Servicio Gemini para EstudioGo (via REST API con OkHttp y fallback entre modelos).
 *
 * Lógica:
 *  1. Si el usuario subió material (imágenes/páginas de PDF) → se lo pasamos a Gemini como imagen.
 *  2. Si no hay material → Gemini genera los contenidos solo con el título del cuaderno.
 */
object GeminiService {

    private const val TAG = "GeminiService"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"

    // Modelos en orden de prioridad; si uno devuelve 404 o 503, se intenta el siguiente.
    private val MODELOS_FALLBACK = listOf(
        "gemini-3-flash-preview",
        "gemini-3.8-flash",
        "gemini-flash-latest",
        "gemini-2.5-flash-lite"
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    // ─── Modelos de resultado ───────────────────────────────────────────

    data class CuadernoGenerado(val temas: List<TemaGenerado>)

    data class TemaGenerado(
        val nombre: String,
        val resumen: String,
        val puntosClave: String,
        val dificultad: String = "básico",
        val flashcards: List<Par>,
        val preguntas: List<PreguntaGenerada>
    )

    data class Par(val pregunta: String, val respuesta: String, val pistaIa: String? = null)

    data class PreguntaGenerada(
        val enunciado: String,
        val opcionA: String,
        val opcionB: String,
        val opcionC: String,
        val correcta: String,  // "A", "B" o "C"
        val explicacion: String? = null,
        val dificultad: String = "media"
    )

    // ─── Punto de entrada principal ─────────────────────────────────────

    /**
     * Genera temas, flashcards y preguntas.
     *
     * @param tituloCuaderno Nombre del cuaderno (siempre presente).
     * @param paginas Bitmaps extraídos del material (imágenes/páginas de PDF).
     *                Si está vacío → Gemini trabaja solo con el título.
     * @param generarFlashcards Si se deben generar flashcards.
     * @param generarTest Si se deben generar preguntas de test.
     */
    suspend fun generarCuaderno(
        tituloCuaderno: String,
        paginas: List<Bitmap> = emptyList(),
        generarFlashcards: Boolean = true,
        generarTest: Boolean = true,
        textoMaterial: String? = null
    ): CuadernoGenerado? {
        return when {
            paginas.isNotEmpty() -> generarDesdeMaterial(tituloCuaderno, paginas, generarFlashcards, generarTest)
            !textoMaterial.isNullOrBlank() -> generarDesdeTextoMaterial(tituloCuaderno, textoMaterial, generarFlashcards, generarTest)
            else -> generarDesdeTexto(tituloCuaderno, generarFlashcards, generarTest)
        }
    }

    private fun generarDesdeTextoMaterial(
        tituloCuaderno: String,
        textoMaterial: String,
        conFlashcards: Boolean,
        conTest: Boolean
    ): CuadernoGenerado? {
        val recorte = textoMaterial.take(12000)
        val prompt = buildPrompt(
            instruccion = "El usuario tiene el cuaderno \"$tituloCuaderno\" y subió este documento:\n\n$recorte\n\nExtrae los conceptos clave de ESTE DOCUMENTO y genera 2 temas de estudio.",
            conFlashcards = conFlashcards,
            conTest = conTest
        )
        val parts = JSONArray().put(JSONObject().put("text", prompt))
        val texto = llamarGeminiConFallback(parts, temperatura = 0.3)
            ?: return generarDesdeTexto(tituloCuaderno, conFlashcards, conTest)
        return parsearRespuesta(texto, conFlashcards, conTest)
    }

    // ─── Caso 1: sin material, Gemini genera por su cuenta ──────────────

    private fun generarDesdeTexto(
        tituloCuaderno: String,
        conFlashcards: Boolean,
        conTest: Boolean
    ): CuadernoGenerado? {
        val prompt = buildPrompt(
            instruccion = "Basándote en tus conocimientos sobre \"$tituloCuaderno\", genera 2 temas de estudio.",
            conFlashcards = conFlashcards,
            conTest = conTest
        )
        val parts = JSONArray().apply {
            put(JSONObject().put("text", prompt))
        }
        val texto = llamarGeminiConFallback(parts, temperatura = 0.4) ?: return null
        Log.d(TAG, "[TEXTO] Respuesta:\n$texto")
        return parsearRespuesta(texto, conFlashcards, conTest)
    }

    // ─── Caso 2: con material real (imágenes / páginas de PDF) ──────────

    private fun generarDesdeMaterial(
        tituloCuaderno: String,
        paginas: List<Bitmap>,
        conFlashcards: Boolean,
        conTest: Boolean
    ): CuadernoGenerado? {
        val paginasUsar = paginas.take(5)
        val instruccion = """
            El usuario tiene el cuaderno titulado "$tituloCuaderno".
            Las siguientes imágenes son páginas de su material (apuntes, PDF o fotos de cuaderno).
            Extrae los conceptos clave de ESTAS IMÁGENES y genera 2 temas de estudio con ellos.
            Si hay poca información en las imágenes, complementa con tus conocimientos sobre el tema.
        """.trimIndent()

        val prompt = buildPrompt(instruccion = instruccion, conFlashcards = conFlashcards, conTest = conTest)

        val parts = JSONArray().apply {
            for (bitmap in paginasUsar) {
                val b64 = bitmapToBase64(bitmap)
                put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject()
                            .put("mime_type", "image/jpeg")
                            .put("data", b64)
                    )
                )
            }
            put(JSONObject().put("text", prompt))
        }

        val texto = llamarGeminiConFallback(parts, temperatura = 0.3)
        if (texto != null) {
            Log.d(TAG, "[VISION] Respuesta:\n$texto")
            val parsed = parsearRespuesta(texto, conFlashcards, conTest)
            if (parsed.temas.isNotEmpty()) return parsed
        }

        Log.w(TAG, "[VISION] Fallback a generación solo con texto")
        return generarDesdeTexto(tituloCuaderno, conFlashcards, conTest)
    }

    // ─── Tutor IA y consejo de cuestionario ──────────────────────────────

    suspend fun responderTutor(
        nombreTema: String,
        resumenTema: String,
        preguntaUsuario: String
    ): String? {
        val prompt = """
            Eres el tutor de estudio de EstudioGO. El estudiante está repasando el tema "$nombreTema".
            Contexto del tema: $resumenTema
            Pregunta o duda del estudiante: "$preguntaUsuario"
            Responde de forma clara, amigable y concisa (máximo 4 oraciones), sin markdown ni asteriscos.
        """.trimIndent()
        val parts = JSONArray().put(JSONObject().put("text", prompt))
        return llamarGeminiConFallback(parts, temperatura = 0.5)
    }

    suspend fun generarConsejoCuestionario(
        nombreTema: String,
        aciertos: Int,
        total: Int,
        fallos: List<String>
    ): String? {
        val detalleFallos = if (fallos.isEmpty()) "No tuvo fallos." else "Falló en: ${fallos.take(4).joinToString("; ")}"
        val prompt = """
            El estudiante terminó un test sobre "$nombreTema" con $aciertos/$total aciertos.
            $detalleFallos
            Dale un consejo breve y motivador de 2 oraciones sobre qué reforzar. Sin markdown ni asteriscos.
        """.trimIndent()
        val parts = JSONArray().put(JSONObject().put("text", prompt))
        return llamarGeminiConFallback(parts, temperatura = 0.5)
    }

    // ─── Cliente HTTP con fallback de modelos ────────────────────────────

    private fun llamarGeminiConFallback(parts: JSONArray, temperatura: Double): String? {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank()) {
            Log.e(TAG, "GEMINI_API_KEY está vacía en BuildConfig")
            return null
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()

        for (modelo in MODELOS_FALLBACK) {
            try {
                val genConfig = JSONObject()
                    .put("temperature", temperatura)
                    .put("maxOutputTokens", 8192)
                if (modelo.contains("2.5") || modelo.contains("3")) {
                    genConfig.put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
                }
                val modelPayload = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().put("parts", parts)))
                    put("generationConfig", genConfig)
                }.toString()

                val url = "$BASE_URL/$modelo:generateContent?key=$apiKey"
                val request = Request.Builder()
                    .url(url)
                    .post(modelPayload.toRequestBody(mediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        val json = JSONObject(bodyStr)
                        val text = json.optJSONArray("candidates")
                            ?.optJSONObject(0)
                            ?.optJSONObject("content")
                            ?.optJSONArray("parts")
                            ?.optJSONObject(0)
                            ?.optString("text")
                            ?.takeIf { it.isNotBlank() }

                        if (text != null) {
                            Log.d(TAG, "Modelo $modelo respondió OK")
                            return text
                        }
                        Log.w(TAG, "Modelo $modelo devolvió respuesta vacía: $bodyStr")
                    } else {
                        Log.w(TAG, "Modelo $modelo falló (${response.code}): $bodyStr")
                        // Si es 401/403 (API key inválida), no tiene sentido probar otros modelos
                        if (response.code == 401 || response.code == 403) return null
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Excepción llamando a $modelo: ${e.message}", e)
            }
        }
        return null
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    // ─── Prompt compartido ───────────────────────────────────────────────

    private fun buildPrompt(instruccion: String, conFlashcards: Boolean, conTest: Boolean): String {
        val bloqueFlash = if (conFlashcards) """
            FLASHCARDS:
            F1P: <pregunta 1>
            F1R: <respuesta 1>
            F2P: <pregunta 2>
            F2R: <respuesta 2>
            F3P: <pregunta 3>
            F3R: <respuesta 3>
        """.trimIndent() else "FLASHCARDS: ninguna"

        val bloqueTest = if (conTest) """
            TEST:
            Q1: <enunciado de la pregunta>
            Q1A: <opción A>
            Q1B: <opción B>
            Q1C: <opción C>
            Q1OK: <letra correcta: A, B o C>
            Q2: <enunciado>
            Q2A: <opción A>
            Q2B: <opción B>
            Q2C: <opción C>
            Q2OK: <letra correcta>
        """.trimIndent() else "TEST: ninguno"

        return """
            $instruccion

            Responde EXACTAMENTE con este formato (sin markdown, sin asteriscos, sin texto extra fuera del formato):

            ---TEMA1---
            NOMBRE: <nombre corto del tema>
            RESUMEN: <párrafo de 3-4 oraciones resumiendo el tema>
            PUNTOS:
            - <punto clave 1>
            - <punto clave 2>
            - <punto clave 3>
            $bloqueFlash
            $bloqueTest
            ---TEMA2---
            NOMBRE: <nombre corto del tema>
            RESUMEN: <párrafo de 3-4 oraciones>
            PUNTOS:
            - <punto clave 1>
            - <punto clave 2>
            - <punto clave 3>
            $bloqueFlash
            $bloqueTest
        """.trimIndent()
    }

    // ─── Parser de respuesta ─────────────────────────────────────────────

    private fun parsearRespuesta(
        texto: String,
        conFlashcards: Boolean,
        conTest: Boolean
    ): CuadernoGenerado {
        val limpio = texto.replace("**", "")
        val bloques = limpio.split(Regex("---TEMA\\d+---")).drop(1)
        val temas = bloques.mapIndexedNotNull { idx, bloque ->
            try {
                val nombre = linea(bloque, "NOMBRE:") ?: "Tema ${idx + 1}"
                val resumen = linea(bloque, "RESUMEN:") ?: ""
                val puntos = bloque.lines()
                    .filter { it.trimStart().startsWith("- ") }
                    .joinToString("\n") { it.trim().removePrefix("- ") }

                val flashcards = if (conFlashcards) {
                    (1..5).mapNotNull { n ->
                        val p = linea(bloque, "F${n}P:") ?: return@mapNotNull null
                        val r = linea(bloque, "F${n}R:") ?: return@mapNotNull null
                        Par(p, r)
                    }
                } else emptyList()

                val preguntas = if (conTest) {
                    (1..3).mapNotNull { n ->
                        val enunciado = linea(bloque, "Q${n}:") ?: return@mapNotNull null
                        val a = linea(bloque, "Q${n}A:") ?: return@mapNotNull null
                        val b = linea(bloque, "Q${n}B:") ?: return@mapNotNull null
                        val c = linea(bloque, "Q${n}C:") ?: return@mapNotNull null
                        val ok = linea(bloque, "Q${n}OK:")?.uppercase()?.take(1) ?: "A"
                        PreguntaGenerada(enunciado, a, b, c, ok)
                    }
                } else emptyList()

                TemaGenerado(
                    nombre = nombre,
                    resumen = resumen,
                    puntosClave = puntos,
                    flashcards = flashcards,
                    preguntas = preguntas
                )
            } catch (e: Exception) {
                Log.w(TAG, "Error parseando tema $idx: ${e.message}")
                null
            }
        }
        return CuadernoGenerado(temas)
    }

    private fun linea(texto: String, prefijo: String): String? =
        texto.lines()
            .firstOrNull { it.trimStart().startsWith(prefijo) }
            ?.substringAfter(prefijo)?.trim()?.takeIf { it.isNotEmpty() }

    // ─── Helpers para convertir a modelos de BD ─────────────────────────

    fun TemaGenerado.aFlashcards(temaId: Long): List<Flashcard> = flashcards.map {
        Flashcard(
            temaId = temaId,
            pregunta = it.pregunta,
            respuesta = it.respuesta,
            pistaIa = it.pistaIa,
            estado = "pendiente",
            origen = "IA"
        )
    }

    fun TemaGenerado.aPreguntas(temaId: Long): List<BancoPregunta> = preguntas.map {
        BancoPregunta(
            temaId = temaId,
            enunciado = it.enunciado,
            opcionA = it.opcionA,
            opcionB = it.opcionB,
            opcionC = it.opcionC,
            correcta = it.correcta,
            explicacion = it.explicacion,
            dificultad = it.dificultad,
            origen = "IA"
        )
    }

    fun TemaGenerado.aTema(cuadernoId: Long, orden: Int = 1): Tema =
        Tema(
            cuadernoId = cuadernoId,
            nombre = nombre,
            resumen = resumen,
            puntosClave = puntosClave,
            orden = orden,
            dificultad = dificultad
        )
}

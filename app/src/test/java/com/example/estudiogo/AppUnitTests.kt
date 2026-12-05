package com.example.estudiogo

import com.example.estudiogo.data.db.EstudioGoContract
import com.example.estudiogo.data.SessionManager
import org.junit.Assert.*
import org.junit.Test

/**
 * Pruebas unitarias puras (sin Android): esquema de BD, parser de Gemini y lógica de sesión.
 */
class AppUnitTests {

    // ─── 1. Esquema de base de datos ─────────────────────────────────────

    @Test fun bd_tiene_exactamente_9_tablas() {
        assertEquals(9, EstudioGoContract.ALL_CREATE_TABLES.size)
    }

    @Test fun bd_orden_de_drop_es_correcto_9_elementos() {
        assertEquals(9, EstudioGoContract.ALL_TABLES_DROP_ORDER.size)
    }

    @Test fun usuario_tiene_username_unique() {
        assertTrue(EstudioGoContract.Usuario.CREATE_SQL.contains("username TEXT NOT NULL UNIQUE"))
    }

    @Test fun usuario_tiene_email_unique() {
        assertTrue(EstudioGoContract.Usuario.CREATE_SQL.contains("email TEXT NOT NULL UNIQUE"))
    }

    @Test fun banco_preguntas_check_correcta() {
        val sql = EstudioGoContract.BancoPreguntas.CREATE_SQL
        assertTrue(sql.contains("CHECK (correcta IN ('A', 'B', 'C', 'a', 'b', 'c'))"))
    }

    @Test fun cuestionario_tiene_creado_en() {
        assertTrue(EstudioGoContract.Cuestionario.CREATE_SQL.contains("creado_en"))
    }

    @Test fun cuestionario_pregunta_tiene_unique_compuesto() {
        assertTrue(EstudioGoContract.CuestionarioPregunta.CREATE_SQL.contains("UNIQUE (cuestionario_id, pregunta_id)"))
    }

    @Test fun tema_NO_tiene_material_id_ni_FK_a_material() {
        val sql = EstudioGoContract.Tema.CREATE_SQL
        assertFalse("Tema no debe tener material_id", sql.contains("material_id"))
        assertFalse("Tema no debe tener FK a material", sql.contains("REFERENCES material"))
    }

    @Test fun cuaderno_tiene_cascade_delete() {
        assertTrue(EstudioGoContract.Cuaderno.CREATE_SQL.contains("ON DELETE CASCADE"))
    }

    @Test fun flashcard_FK_a_tema_con_cascade() {
        val sql = EstudioGoContract.Flashcard.CREATE_SQL
        assertTrue(sql.contains("REFERENCES tema") && sql.contains("ON DELETE CASCADE"))
    }

    // ─── 2. Hash de contraseñas ───────────────────────────────────────────

    @Test fun hash_de_misma_clave_es_igual() {
        val h1 = SessionManager.hashPassword("miClave123")
        val h2 = SessionManager.hashPassword("miClave123")
        assertEquals(h1, h2)
    }

    @Test fun hash_de_claves_distintas_es_distinto() {
        val h1 = SessionManager.hashPassword("claveA")
        val h2 = SessionManager.hashPassword("claveB")
        assertNotEquals(h1, h2)
    }

    @Test fun hash_es_sha256_longitud_64() {
        val hash = SessionManager.hashPassword("test")
        assertEquals("SHA-256 debe producir 64 caracteres hex", 64, hash.length)
    }

    @Test fun hash_no_contiene_contrasena_original() {
        val hash = SessionManager.hashPassword("secreto")
        assertFalse(hash.contains("secreto"))
    }

    // ─── 3. Parser de respuesta de Gemini (simulado) ──────────────────────

    @Test fun parser_extrae_dos_temas_correctamente() {
        val respuestaSimulada = """
            ---TEMA1---
            NOMBRE: Sistema Nervioso Central
            RESUMEN: El SNC controla el cuerpo humano.
            PUNTOS:
            - El encéfalo procesa información
            - La médula transmite señales
            - La mielina acelera impulsos
            FLASHCARDS:
            F1P: ¿Qué es el SNC?
            F1R: El encéfalo y la médula espinal.
            TEST:
            Q1: ¿Qué compone el SNC?
            Q1A: Encéfalo y médula
            Q1B: Solo el cerebro
            Q1C: Los nervios periféricos
            Q1OK: A
            ---TEMA2---
            NOMBRE: Sistema Óseo
            RESUMEN: El esqueleto soporta el cuerpo.
            PUNTOS:
            - 206 huesos en adultos
            - Produce células sanguíneas
            - Protege órganos vitales
            FLASHCARDS:
            F1P: ¿Cuántos huesos tiene un adulto?
            F1R: 206 huesos.
            TEST:
            Q1: ¿Cuál es el hueso más largo?
            Q1A: Fémur
            Q1B: Tibia
            Q1C: Húmero
            Q1OK: A
        """.trimIndent()

        val resultado = parsearRespuestaTest(respuestaSimulada)
        assertEquals("Debe haber 2 temas", 2, resultado.size)
        assertEquals("Sistema Nervioso Central", resultado[0].first)
        assertEquals("Sistema Óseo", resultado[1].first)
    }

    @Test fun parser_extrae_puntos_clave() {
        val bloque = """
            ---TEMA1---
            NOMBRE: Biología Celular
            RESUMEN: Resumen de la célula.
            PUNTOS:
            - La célula es la unidad básica de la vida
            - Tiene membrana, citoplasma y núcleo
            - Se reproduce por mitosis o meiosis
        """.trimIndent()
        val puntos = bloque.lines().filter { it.trimStart().startsWith("- ") }
        assertEquals(3, puntos.size)
    }

    @Test fun parser_flashcard_extrae_pregunta_y_respuesta() {
        val bloque = "F1P: ¿Qué es la fotosíntesis?\nF1R: Proceso de conversión de luz en energía."
        val pregunta = lineasTest(bloque, "F1P:")
        val respuesta = lineasTest(bloque, "F1R:")
        assertEquals("¿Qué es la fotosíntesis?", pregunta)
        assertEquals("Proceso de conversión de luz en energía.", respuesta)
    }

    @Test fun parser_respuesta_correcta_es_uppercase() {
        val bloque = "Q1OK: b"
        val ok = lineasTest(bloque, "Q1OK:")?.uppercase()?.take(1)
        assertEquals("B", ok)
    }

    @Test fun parser_tema_sin_material_no_falla() {
        val respuesta = """
            ---TEMA1---
            NOMBRE: Matemáticas
            RESUMEN: Ciencia del número y la forma.
            PUNTOS:
            - Álgebra estudia ecuaciones
            - Geometría estudia figuras
        """.trimIndent()
        val resultado = parsearRespuestaTest(respuesta)
        assertEquals(1, resultado.size)
        assertEquals("Matemáticas", resultado[0].first)
    }

    // ─── Helpers para tests del parser (replica la lógica de GeminiService) ──

    private fun lineasTest(texto: String, prefijo: String): String? =
        texto.lines().firstOrNull { it.trimStart().startsWith(prefijo) }
            ?.substringAfter(prefijo)?.trim()?.takeIf { it.isNotEmpty() }

    private fun parsearRespuestaTest(texto: String): List<Pair<String, String>> {
        val bloques = texto.split(Regex("---TEMA\\d+---")).drop(1)
        return bloques.mapNotNull { bloque ->
            val nombre = lineasTest(bloque, "NOMBRE:") ?: return@mapNotNull null
            val resumen = lineasTest(bloque, "RESUMEN:") ?: ""
            Pair(nombre, resumen)
        }
    }
}

package com.example.estudiogo.data.dao

import android.content.ContentValues
import android.database.Cursor
import com.example.estudiogo.data.db.EstudioGoContract as C
import com.example.estudiogo.data.db.EstudioGoDbHelper
import com.example.estudiogo.data.model.BancoPregunta
import com.example.estudiogo.data.model.ChatTutor
import com.example.estudiogo.data.model.Cuaderno
import com.example.estudiogo.data.model.Cuestionario
import com.example.estudiogo.data.model.CuestionarioPregunta
import com.example.estudiogo.data.model.Flashcard
import com.example.estudiogo.data.model.Material
import com.example.estudiogo.data.model.Tema
import com.example.estudiogo.data.model.Usuario

/**
 * DAO único sobre SQLite para las 9 tablas de EstudioGo.
 */
class EstudioGoDao(private val dbHelper: EstudioGoDbHelper) {

    // ─── Usuario ──────────────────────────────────────────────────────────

    fun insertarUsuario(usuario: Usuario): Long {
        val values = ContentValues().apply {
            put(C.Usuario.NOMBRE, usuario.nombre)
            put(C.Usuario.APELLIDOS, usuario.apellidos)
            put(C.Usuario.USERNAME, usuario.username)
            put(C.Usuario.EMAIL, usuario.email)
            put(C.Usuario.PASSWORD_HASH, usuario.passwordHash)
        }
        return dbHelper.writableDatabase.insertOrThrow(C.Usuario.TABLE, null, values)
    }

    fun obtenerUsuarioPorUsernameOEmail(identificador: String): Usuario? {
        val sql = """
            SELECT * FROM ${C.Usuario.TABLE}
            WHERE ${C.Usuario.USERNAME} = ? OR ${C.Usuario.EMAIL} = ?
            LIMIT 1
        """.trimIndent()
        return queryOne(sql, arrayOf(identificador, identificador), ::cursorAUsuario)
    }

    fun eliminarUsuario(id: Long): Int =
        dbHelper.writableDatabase.delete(C.Usuario.TABLE, "${C.Usuario.ID} = ?", arrayOf(id.toString()))

    // ─── Cuaderno ─────────────────────────────────────────────────────────

    fun insertarCuaderno(cuaderno: Cuaderno): Long {
        val values = ContentValues().apply {
            put(C.Cuaderno.USUARIO_ID, cuaderno.usuarioId)
            put(C.Cuaderno.NOMBRE, cuaderno.nombre)
            put(C.Cuaderno.DESCRIPCION, cuaderno.descripcion)
            put(C.Cuaderno.MATERIA, cuaderno.materia)
            put(C.Cuaderno.ESTADO, cuaderno.estado)
        }
        return dbHelper.writableDatabase.insertOrThrow(C.Cuaderno.TABLE, null, values)
    }

    fun listarCuadernosPorUsuario(usuarioId: Long): List<Cuaderno> {
        val sql = "SELECT * FROM ${C.Cuaderno.TABLE} WHERE ${C.Cuaderno.USUARIO_ID} = ? ORDER BY ${C.Cuaderno.ID} DESC"
        return queryList(sql, arrayOf(usuarioId.toString()), ::cursorACuaderno)
    }

    fun actualizarEstadoCuaderno(id: Long, estado: String): Int {
        val values = ContentValues().apply {
            put(C.Cuaderno.ESTADO, estado)
        }
        return dbHelper.writableDatabase.update(
            C.Cuaderno.TABLE, values, "${C.Cuaderno.ID} = ?", arrayOf(id.toString())
        )
    }

    fun eliminarCuaderno(id: Long): Int =
        dbHelper.writableDatabase.delete(C.Cuaderno.TABLE, "${C.Cuaderno.ID} = ?", arrayOf(id.toString()))

    // ─── Material ─────────────────────────────────────────────────────────

    fun insertarMaterial(material: Material): Long {
        val values = ContentValues().apply {
            put(C.Material.CUADERNO_ID, material.cuadernoId)
            put(C.Material.TIPO, material.tipo)
            put(C.Material.TITULO, material.titulo)
            put(C.Material.URI, material.uri)
            put(C.Material.TEXTO_EXTRAIDO, material.textoExtraido)
            put(C.Material.ESTADO_PROCESAMIENTO, material.estadoProcesamiento)
        }
        return dbHelper.writableDatabase.insertOrThrow(C.Material.TABLE, null, values)
    }

    fun listarMaterialesPorCuaderno(cuadernoId: Long): List<Material> {
        val sql = "SELECT * FROM ${C.Material.TABLE} WHERE ${C.Material.CUADERNO_ID} = ? ORDER BY ${C.Material.ID} DESC"
        return queryList(sql, arrayOf(cuadernoId.toString()), ::cursorAMaterial)
    }

    // ─── Tema ─────────────────────────────────────────────────────────────

    fun insertarTema(tema: Tema): Long {
        val values = ContentValues().apply {
            put(C.Tema.CUADERNO_ID, tema.cuadernoId)
            put(C.Tema.NOMBRE, tema.nombre)
            put(C.Tema.RESUMEN, tema.resumen)
            put(C.Tema.PUNTOS_CLAVE, tema.puntosClave)
            put(C.Tema.ORDEN, tema.orden)
            put(C.Tema.DIFICULTAD, tema.dificultad)
            put(C.Tema.ESTADO_AVANCE, tema.estadoAvance)
        }
        return dbHelper.writableDatabase.insertOrThrow(C.Tema.TABLE, null, values)
    }

    fun listarTemasPorCuaderno(cuadernoId: Long): List<Tema> {
        val sql = "SELECT * FROM ${C.Tema.TABLE} WHERE ${C.Tema.CUADERNO_ID} = ? ORDER BY ${C.Tema.ORDEN} ASC, ${C.Tema.ID} ASC"
        return queryList(sql, arrayOf(cuadernoId.toString()), ::cursorATema)
    }

    fun actualizarEstadoAvanceTema(id: Long, estadoAvance: String): Int {
        val values = ContentValues().apply {
            put(C.Tema.ESTADO_AVANCE, estadoAvance)
        }
        return dbHelper.writableDatabase.update(
            C.Tema.TABLE, values, "${C.Tema.ID} = ?", arrayOf(id.toString())
        )
    }

    // ─── Chat Tutor ───────────────────────────────────────────────────────

    fun insertarMensajeChatTutor(msg: ChatTutor): Long {
        val values = ContentValues().apply {
            put(C.ChatTutor.TEMA_ID, msg.temaId)
            put(C.ChatTutor.ROL, msg.rol)
            put(C.ChatTutor.TIPO_MENSAJE, msg.tipoMensaje)
            put(C.ChatTutor.MENSAJE, msg.mensaje)
        }
        return dbHelper.writableDatabase.insertOrThrow(C.ChatTutor.TABLE, null, values)
    }

    fun listarMensajesChatTutor(temaId: Long): List<ChatTutor> {
        val sql = "SELECT * FROM ${C.ChatTutor.TABLE} WHERE ${C.ChatTutor.TEMA_ID} = ? ORDER BY ${C.ChatTutor.ID} ASC"
        return queryList(sql, arrayOf(temaId.toString()), ::cursorAChatTutor)
    }

    // ─── Flashcard ────────────────────────────────────────────────────────

    fun insertarFlashcard(flashcard: Flashcard): Long {
        val values = ContentValues().apply {
            put(C.Flashcard.TEMA_ID, flashcard.temaId)
            put(C.Flashcard.PREGUNTA, flashcard.pregunta)
            put(C.Flashcard.RESPUESTA, flashcard.respuesta)
            put(C.Flashcard.PISTA_IA, flashcard.pistaIa)
            put(C.Flashcard.ESTADO, flashcard.estado)
            put(C.Flashcard.ORIGEN, flashcard.origen)
            put(C.Flashcard.VECES_REPASADA, flashcard.vecesRepasada)
            put(C.Flashcard.VECES_ACERTADA, flashcard.vecesAcertada)
            put(C.Flashcard.ULTIMA_REVISION, flashcard.ultimaRevision)
            put(C.Flashcard.PROXIMA_REVISION, flashcard.proximaRevision)
        }
        return dbHelper.writableDatabase.insertOrThrow(C.Flashcard.TABLE, null, values)
    }

    fun listarFlashcardsPorTema(temaId: Long): List<Flashcard> {
        val sql = "SELECT * FROM ${C.Flashcard.TABLE} WHERE ${C.Flashcard.TEMA_ID} = ? ORDER BY ${C.Flashcard.ID} ASC"
        return queryList(sql, arrayOf(temaId.toString()), ::cursorAFlashcard)
    }

    fun actualizarEstadoFlashcard(id: Long, estado: String, ultimaRevision: String): Int {
        val values = ContentValues().apply {
            put(C.Flashcard.ESTADO, estado)
            put(C.Flashcard.ULTIMA_REVISION, ultimaRevision)
        }
        return dbHelper.writableDatabase.update(
            C.Flashcard.TABLE,
            values,
            "${C.Flashcard.ID} = ?",
            arrayOf(id.toString())
        )
    }

    fun registrarRepasoFlashcard(id: Long, acertada: Boolean, estado: String, ultimaRevision: String) {
        val incAcierto = if (acertada) 1 else 0
        val sql = """
            UPDATE ${C.Flashcard.TABLE}
            SET ${C.Flashcard.ESTADO} = ?,
                ${C.Flashcard.ULTIMA_REVISION} = ?,
                ${C.Flashcard.VECES_REPASADA} = ${C.Flashcard.VECES_REPASADA} + 1,
                ${C.Flashcard.VECES_ACERTADA} = ${C.Flashcard.VECES_ACERTADA} + ?
            WHERE ${C.Flashcard.ID} = ?
        """.trimIndent()
        dbHelper.writableDatabase.execSQL(sql, arrayOf(estado, ultimaRevision, incAcierto, id))
    }

    // ─── Banco de Preguntas ───────────────────────────────────────────────

    fun insertarPregunta(pregunta: BancoPregunta): Long {
        val values = ContentValues().apply {
            put(C.BancoPreguntas.TEMA_ID, pregunta.temaId)
            put(C.BancoPreguntas.ENUNCIADO, pregunta.enunciado)
            put(C.BancoPreguntas.OPCION_A, pregunta.opcionA)
            put(C.BancoPreguntas.OPCION_B, pregunta.opcionB)
            put(C.BancoPreguntas.OPCION_C, pregunta.opcionC)
            put(C.BancoPreguntas.CORRECTA, pregunta.correcta.uppercase())
            put(C.BancoPreguntas.EXPLICACION, pregunta.explicacion)
            put(C.BancoPreguntas.DIFICULTAD, pregunta.dificultad)
            put(C.BancoPreguntas.ORIGEN, pregunta.origen)
        }
        return dbHelper.writableDatabase.insertOrThrow(C.BancoPreguntas.TABLE, null, values)
    }

    fun listarPreguntasPorTema(temaId: Long): List<BancoPregunta> {
        val sql = "SELECT * FROM ${C.BancoPreguntas.TABLE} WHERE ${C.BancoPreguntas.TEMA_ID} = ? ORDER BY ${C.BancoPreguntas.ID} ASC"
        return queryList(sql, arrayOf(temaId.toString()), ::cursorABancoPregunta)
    }

    // ─── Cuestionario ─────────────────────────────────────────────────────

    fun insertarCuestionario(cuestionario: Cuestionario): Long {
        val values = ContentValues().apply {
            put(C.Cuestionario.TEMA_ID, cuestionario.temaId)
            put(C.Cuestionario.TITULO, cuestionario.titulo)
            put(C.Cuestionario.CONSEJO_IA, cuestionario.consejoIa)
        }
        return dbHelper.writableDatabase.insertOrThrow(C.Cuestionario.TABLE, null, values)
    }

    fun listarCuestionariosPorTema(temaId: Long): List<Cuestionario> {
        val sql = "SELECT * FROM ${C.Cuestionario.TABLE} WHERE ${C.Cuestionario.TEMA_ID} = ? ORDER BY ${C.Cuestionario.ID} DESC"
        return queryList(sql, arrayOf(temaId.toString()), ::cursorACuestionario)
    }

    // ─── CuestionarioPregunta ─────────────────────────────────────────────

    fun insertarCuestionarioPregunta(detalle: CuestionarioPregunta): Long {
        val values = ContentValues().apply {
            put(C.CuestionarioPregunta.CUESTIONARIO_ID, detalle.cuestionarioId)
            put(C.CuestionarioPregunta.PREGUNTA_ID, detalle.preguntaId)
            put(C.CuestionarioPregunta.ORDEN, detalle.orden)
            put(C.CuestionarioPregunta.RESPUESTA_USUARIO, detalle.respuestaUsuario)
            put(C.CuestionarioPregunta.ES_CORRECTA, detalle.esCorrecta?.let { if (it) 1 else 0 })
            put(C.CuestionarioPregunta.TIEMPO_RESPUESTA_SEG, detalle.tiempoRespuestaSeg)
            put(C.CuestionarioPregunta.RESPONDIDA_EN, detalle.respondidaEn)
        }
        return dbHelper.writableDatabase.insertOrThrow(C.CuestionarioPregunta.TABLE, null, values)
    }

    fun listarDetallesPorCuestionario(cuestionarioId: Long): List<CuestionarioPregunta> {
        val sql = """
            SELECT * FROM ${C.CuestionarioPregunta.TABLE}
            WHERE ${C.CuestionarioPregunta.CUESTIONARIO_ID} = ?
            ORDER BY ${C.CuestionarioPregunta.ORDEN} ASC, ${C.CuestionarioPregunta.ID} ASC
        """.trimIndent()
        return queryList(sql, arrayOf(cuestionarioId.toString()), ::cursorACuestionarioPregunta)
    }

    // ─── Helpers ──────────────────────────────────────────────────────────

    private inline fun <T> queryOne(sql: String, args: Array<String>, mapper: (Cursor) -> T): T? {
        dbHelper.readableDatabase.rawQuery(sql, args).use { cursor ->
            return if (cursor.moveToFirst()) mapper(cursor) else null
        }
    }

    private inline fun <T> queryList(sql: String, args: Array<String>, mapper: (Cursor) -> T): List<T> {
        val list = mutableListOf<T>()
        dbHelper.readableDatabase.rawQuery(sql, args).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(mapper(cursor))
            }
        }
        return list
    }

    private fun cursorAUsuario(c: Cursor) = Usuario(
        id = c.getLong(c.getColumnIndexOrThrow(C.Usuario.ID)),
        nombre = c.getString(c.getColumnIndexOrThrow(C.Usuario.NOMBRE)),
        apellidos = c.getString(c.getColumnIndexOrThrow(C.Usuario.APELLIDOS)),
        username = c.getString(c.getColumnIndexOrThrow(C.Usuario.USERNAME)),
        email = c.getString(c.getColumnIndexOrThrow(C.Usuario.EMAIL)),
        passwordHash = c.getString(c.getColumnIndexOrThrow(C.Usuario.PASSWORD_HASH)),
        creadoEn = c.getString(c.getColumnIndexOrThrow(C.Usuario.CREADO_EN))
    )

    private fun cursorACuaderno(c: Cursor) = Cuaderno(
        id = c.getLong(c.getColumnIndexOrThrow(C.Cuaderno.ID)),
        usuarioId = c.getLong(c.getColumnIndexOrThrow(C.Cuaderno.USUARIO_ID)),
        nombre = c.getString(c.getColumnIndexOrThrow(C.Cuaderno.NOMBRE)),
        descripcion = c.getStringOrNull(C.Cuaderno.DESCRIPCION),
        materia = c.getStringOrNull(C.Cuaderno.MATERIA) ?: "General",
        estado = c.getStringOrNull(C.Cuaderno.ESTADO) ?: "activo",
        creadoEn = c.getString(c.getColumnIndexOrThrow(C.Cuaderno.CREADO_EN)),
        actualizadoEn = c.getStringOrNull(C.Cuaderno.ACTUALIZADO_EN) ?: ""
    )

    private fun cursorAMaterial(c: Cursor) = Material(
        id = c.getLong(c.getColumnIndexOrThrow(C.Material.ID)),
        cuadernoId = c.getLong(c.getColumnIndexOrThrow(C.Material.CUADERNO_ID)),
        tipo = c.getString(c.getColumnIndexOrThrow(C.Material.TIPO)),
        titulo = c.getStringOrNull(C.Material.TITULO) ?: "",
        uri = c.getString(c.getColumnIndexOrThrow(C.Material.URI)),
        textoExtraido = c.getStringOrNull(C.Material.TEXTO_EXTRAIDO),
        estadoProcesamiento = c.getStringOrNull(C.Material.ESTADO_PROCESAMIENTO) ?: "procesado",
        creadoEn = c.getString(c.getColumnIndexOrThrow(C.Material.CREADO_EN))
    )

    private fun cursorATema(c: Cursor) = Tema(
        id = c.getLong(c.getColumnIndexOrThrow(C.Tema.ID)),
        cuadernoId = c.getLong(c.getColumnIndexOrThrow(C.Tema.CUADERNO_ID)),
        nombre = c.getString(c.getColumnIndexOrThrow(C.Tema.NOMBRE)),
        resumen = c.getStringOrNull(C.Tema.RESUMEN),
        puntosClave = c.getStringOrNull(C.Tema.PUNTOS_CLAVE),
        orden = c.getIntOrDefault(C.Tema.ORDEN, 1),
        dificultad = c.getStringOrNull(C.Tema.DIFICULTAD) ?: "básico",
        estadoAvance = c.getStringOrNull(C.Tema.ESTADO_AVANCE) ?: "sin empezar",
        creadoEn = c.getString(c.getColumnIndexOrThrow(C.Tema.CREADO_EN))
    )

    private fun cursorAChatTutor(c: Cursor) = ChatTutor(
        id = c.getLong(c.getColumnIndexOrThrow(C.ChatTutor.ID)),
        temaId = c.getLong(c.getColumnIndexOrThrow(C.ChatTutor.TEMA_ID)),
        rol = c.getString(c.getColumnIndexOrThrow(C.ChatTutor.ROL)),
        tipoMensaje = c.getStringOrNull(C.ChatTutor.TIPO_MENSAJE) ?: "duda",
        mensaje = c.getString(c.getColumnIndexOrThrow(C.ChatTutor.MENSAJE)),
        creadoEn = c.getString(c.getColumnIndexOrThrow(C.ChatTutor.CREADO_EN))
    )

    private fun cursorAFlashcard(c: Cursor) = Flashcard(
        id = c.getLong(c.getColumnIndexOrThrow(C.Flashcard.ID)),
        temaId = c.getLong(c.getColumnIndexOrThrow(C.Flashcard.TEMA_ID)),
        pregunta = c.getString(c.getColumnIndexOrThrow(C.Flashcard.PREGUNTA)),
        respuesta = c.getString(c.getColumnIndexOrThrow(C.Flashcard.RESPUESTA)),
        pistaIa = c.getStringOrNull(C.Flashcard.PISTA_IA),
        estado = c.getString(c.getColumnIndexOrThrow(C.Flashcard.ESTADO)),
        origen = c.getStringOrNull(C.Flashcard.ORIGEN),
        vecesRepasada = c.getIntOrDefault(C.Flashcard.VECES_REPASADA, 0),
        vecesAcertada = c.getIntOrDefault(C.Flashcard.VECES_ACERTADA, 0),
        ultimaRevision = c.getStringOrNull(C.Flashcard.ULTIMA_REVISION),
        proximaRevision = c.getStringOrNull(C.Flashcard.PROXIMA_REVISION),
        creadoEn = c.getString(c.getColumnIndexOrThrow(C.Flashcard.CREADO_EN))
    )

    private fun cursorABancoPregunta(c: Cursor) = BancoPregunta(
        id = c.getLong(c.getColumnIndexOrThrow(C.BancoPreguntas.ID)),
        temaId = c.getLong(c.getColumnIndexOrThrow(C.BancoPreguntas.TEMA_ID)),
        enunciado = c.getString(c.getColumnIndexOrThrow(C.BancoPreguntas.ENUNCIADO)),
        opcionA = c.getString(c.getColumnIndexOrThrow(C.BancoPreguntas.OPCION_A)),
        opcionB = c.getString(c.getColumnIndexOrThrow(C.BancoPreguntas.OPCION_B)),
        opcionC = c.getString(c.getColumnIndexOrThrow(C.BancoPreguntas.OPCION_C)),
        correcta = c.getString(c.getColumnIndexOrThrow(C.BancoPreguntas.CORRECTA)),
        explicacion = c.getStringOrNull(C.BancoPreguntas.EXPLICACION),
        dificultad = c.getStringOrNull(C.BancoPreguntas.DIFICULTAD) ?: "media",
        origen = c.getStringOrNull(C.BancoPreguntas.ORIGEN),
        creadoEn = c.getString(c.getColumnIndexOrThrow(C.BancoPreguntas.CREADO_EN))
    )

    private fun cursorACuestionario(c: Cursor) = Cuestionario(
        id = c.getLong(c.getColumnIndexOrThrow(C.Cuestionario.ID)),
        temaId = c.getLong(c.getColumnIndexOrThrow(C.Cuestionario.TEMA_ID)),
        titulo = c.getString(c.getColumnIndexOrThrow(C.Cuestionario.TITULO)),
        consejoIa = c.getStringOrNull(C.Cuestionario.CONSEJO_IA),
        creadoEn = c.getString(c.getColumnIndexOrThrow(C.Cuestionario.CREADO_EN))
    )

    private fun cursorACuestionarioPregunta(c: Cursor): CuestionarioPregunta {
        val idxCorrecta = c.getColumnIndexOrThrow(C.CuestionarioPregunta.ES_CORRECTA)
        val esCorrecta = if (c.isNull(idxCorrecta)) null else c.getInt(idxCorrecta) == 1
        return CuestionarioPregunta(
            id = c.getLong(c.getColumnIndexOrThrow(C.CuestionarioPregunta.ID)),
            cuestionarioId = c.getLong(c.getColumnIndexOrThrow(C.CuestionarioPregunta.CUESTIONARIO_ID)),
            preguntaId = c.getLong(c.getColumnIndexOrThrow(C.CuestionarioPregunta.PREGUNTA_ID)),
            orden = c.getIntOrDefault(C.CuestionarioPregunta.ORDEN, 1),
            respuestaUsuario = c.getStringOrNull(C.CuestionarioPregunta.RESPUESTA_USUARIO),
            esCorrecta = esCorrecta,
            tiempoRespuestaSeg = c.getIntOrDefault(C.CuestionarioPregunta.TIEMPO_RESPUESTA_SEG, 0),
            respondidaEn = c.getStringOrNull(C.CuestionarioPregunta.RESPONDIDA_EN)
        )
    }

    private fun Cursor.getStringOrNull(column: String): String? {
        val idx = getColumnIndex(column)
        return if (idx < 0 || isNull(idx)) null else getString(idx)
    }

    private fun Cursor.getIntOrDefault(column: String, default: Int): Int {
        val idx = getColumnIndex(column)
        return if (idx < 0 || isNull(idx)) default else getInt(idx)
    }

    private fun Cursor.getDoubleOrDefault(column: String, default: Double): Double {
        val idx = getColumnIndex(column)
        return if (idx < 0 || isNull(idx)) default else getDouble(idx)
    }
}

package com.example.estudiogo.data.db

/**
 * Contrato de la base de datos SQLite de EstudioGo (9 tablas según modelo_bd_corregido.md).
 */
object EstudioGoContract {
    const val DATABASE_NAME = "estudiogo.db"
    const val DATABASE_VERSION = 3

    object Usuario {
        const val TABLE = "usuario"
        const val ID = "id"
        const val NOMBRE = "nombre"
        const val APELLIDOS = "apellidos"
        const val USERNAME = "username"
        const val EMAIL = "email"
        const val PASSWORD_HASH = "password_hash"
        const val CREADO_EN = "creado_en"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $NOMBRE TEXT NOT NULL,
                $APELLIDOS TEXT NOT NULL,
                $USERNAME TEXT NOT NULL UNIQUE,
                $EMAIL TEXT NOT NULL UNIQUE,
                $PASSWORD_HASH TEXT NOT NULL,
                $CREADO_EN TEXT NOT NULL DEFAULT (datetime('now'))
            );
        """.trimIndent()
    }

    object Cuaderno {
        const val TABLE = "cuaderno"
        const val ID = "id"
        const val USUARIO_ID = "usuario_id"
        const val NOMBRE = "nombre"
        const val DESCRIPCION = "descripcion"
        const val MATERIA = "materia"
        const val ESTADO = "estado"
        const val CREADO_EN = "creado_en"
        const val ACTUALIZADO_EN = "actualizado_en"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $USUARIO_ID INTEGER NOT NULL,
                $NOMBRE TEXT NOT NULL,
                $DESCRIPCION TEXT,
                $MATERIA TEXT NOT NULL DEFAULT 'General',
                $ESTADO TEXT NOT NULL DEFAULT 'activo',
                $CREADO_EN TEXT NOT NULL DEFAULT (datetime('now')),
                $ACTUALIZADO_EN TEXT NOT NULL DEFAULT (datetime('now')),
                FOREIGN KEY ($USUARIO_ID) REFERENCES ${Usuario.TABLE}(${Usuario.ID}) ON DELETE CASCADE
            );
        """.trimIndent()
    }

    object Material {
        const val TABLE = "material"
        const val ID = "id"
        const val CUADERNO_ID = "cuaderno_id"
        const val TIPO = "tipo"
        const val TITULO = "titulo"
        const val URI = "uri"
        const val TEXTO_EXTRAIDO = "texto_extraido"
        const val ESTADO_PROCESAMIENTO = "estado_procesamiento"
        const val CREADO_EN = "creado_en"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $CUADERNO_ID INTEGER NOT NULL,
                $TIPO TEXT NOT NULL,
                $TITULO TEXT NOT NULL DEFAULT '',
                $URI TEXT NOT NULL,
                $TEXTO_EXTRAIDO TEXT,
                $ESTADO_PROCESAMIENTO TEXT NOT NULL DEFAULT 'procesado',
                $CREADO_EN TEXT NOT NULL DEFAULT (datetime('now')),
                FOREIGN KEY ($CUADERNO_ID) REFERENCES ${Cuaderno.TABLE}(${Cuaderno.ID}) ON DELETE CASCADE
            );
        """.trimIndent()
    }

    object Tema {
        const val TABLE = "tema"
        const val ID = "id"
        const val CUADERNO_ID = "cuaderno_id"
        const val NOMBRE = "nombre"
        const val RESUMEN = "resumen"
        const val PUNTOS_CLAVE = "puntos_clave"
        const val ORDEN = "orden"
        const val DIFICULTAD = "dificultad"
        const val ESTADO_AVANCE = "estado_avance"
        const val CREADO_EN = "creado_en"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $CUADERNO_ID INTEGER NOT NULL,
                $NOMBRE TEXT NOT NULL,
                $RESUMEN TEXT,
                $PUNTOS_CLAVE TEXT,
                $ORDEN INTEGER NOT NULL DEFAULT 1,
                $DIFICULTAD TEXT NOT NULL DEFAULT 'básico',
                $ESTADO_AVANCE TEXT NOT NULL DEFAULT 'sin empezar',
                $CREADO_EN TEXT NOT NULL DEFAULT (datetime('now')),
                FOREIGN KEY ($CUADERNO_ID) REFERENCES ${Cuaderno.TABLE}(${Cuaderno.ID}) ON DELETE CASCADE
            );
        """.trimIndent()
    }

    object ChatTutor {
        const val TABLE = "chat_tutor"
        const val ID = "id"
        const val TEMA_ID = "tema_id"
        const val ROL = "rol"
        const val TIPO_MENSAJE = "tipo_mensaje"
        const val MENSAJE = "mensaje"
        const val CREADO_EN = "creado_en"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $TEMA_ID INTEGER NOT NULL,
                $ROL TEXT NOT NULL,
                $TIPO_MENSAJE TEXT NOT NULL DEFAULT 'duda',
                $MENSAJE TEXT NOT NULL,
                $CREADO_EN TEXT NOT NULL DEFAULT (datetime('now')),
                FOREIGN KEY ($TEMA_ID) REFERENCES ${Tema.TABLE}(${Tema.ID}) ON DELETE CASCADE
            );
        """.trimIndent()
    }

    object Flashcard {
        const val TABLE = "flashcard"
        const val ID = "id"
        const val TEMA_ID = "tema_id"
        const val PREGUNTA = "pregunta"
        const val RESPUESTA = "respuesta"
        const val PISTA_IA = "pista_ia"
        const val ESTADO = "estado"
        const val ORIGEN = "origen"
        const val VECES_REPASADA = "veces_repasada"
        const val VECES_ACERTADA = "veces_acertada"
        const val ULTIMA_REVISION = "ultima_revision"
        const val PROXIMA_REVISION = "proxima_revision"
        const val CREADO_EN = "creado_en"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $TEMA_ID INTEGER NOT NULL,
                $PREGUNTA TEXT NOT NULL,
                $RESPUESTA TEXT NOT NULL,
                $PISTA_IA TEXT,
                $ESTADO TEXT NOT NULL DEFAULT 'pendiente',
                $ORIGEN TEXT,
                $VECES_REPASADA INTEGER NOT NULL DEFAULT 0,
                $VECES_ACERTADA INTEGER NOT NULL DEFAULT 0,
                $ULTIMA_REVISION TEXT,
                $PROXIMA_REVISION TEXT,
                $CREADO_EN TEXT NOT NULL DEFAULT (datetime('now')),
                FOREIGN KEY ($TEMA_ID) REFERENCES ${Tema.TABLE}(${Tema.ID}) ON DELETE CASCADE
            );
        """.trimIndent()
    }

    object BancoPreguntas {
        const val TABLE = "banco_preguntas"
        const val ID = "id"
        const val TEMA_ID = "tema_id"
        const val ENUNCIADO = "enunciado"
        const val OPCION_A = "opcion_a"
        const val OPCION_B = "opcion_b"
        const val OPCION_C = "opcion_c"
        const val CORRECTA = "correcta"
        const val EXPLICACION = "explicacion"
        const val DIFICULTAD = "dificultad"
        const val ORIGEN = "origen"
        const val CREADO_EN = "creado_en"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $TEMA_ID INTEGER NOT NULL,
                $ENUNCIADO TEXT NOT NULL,
                $OPCION_A TEXT NOT NULL,
                $OPCION_B TEXT NOT NULL,
                $OPCION_C TEXT NOT NULL,
                $CORRECTA TEXT NOT NULL CHECK ($CORRECTA IN ('A', 'B', 'C', 'a', 'b', 'c')),
                $EXPLICACION TEXT,
                $DIFICULTAD TEXT NOT NULL DEFAULT 'media',
                $ORIGEN TEXT,
                $CREADO_EN TEXT NOT NULL DEFAULT (datetime('now')),
                FOREIGN KEY ($TEMA_ID) REFERENCES ${Tema.TABLE}(${Tema.ID}) ON DELETE CASCADE
            );
        """.trimIndent()
    }

    object Cuestionario {
        const val TABLE = "cuestionario"
        const val ID = "id"
        const val TEMA_ID = "tema_id"
        const val TITULO = "titulo"
        const val CONSEJO_IA = "consejo_ia"
        const val CREADO_EN = "creado_en"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $TEMA_ID INTEGER NOT NULL,
                $TITULO TEXT NOT NULL,
                $CONSEJO_IA TEXT,
                $CREADO_EN TEXT NOT NULL DEFAULT (datetime('now')),
                FOREIGN KEY ($TEMA_ID) REFERENCES ${Tema.TABLE}(${Tema.ID}) ON DELETE CASCADE
            );
        """.trimIndent()
    }

    object CuestionarioPregunta {
        const val TABLE = "cuestionario_pregunta"
        const val ID = "id"
        const val CUESTIONARIO_ID = "cuestionario_id"
        const val PREGUNTA_ID = "pregunta_id"
        const val ORDEN = "orden"
        const val RESPUESTA_USUARIO = "respuesta_usuario"
        const val ES_CORRECTA = "es_correcta"
        const val TIEMPO_RESPUESTA_SEG = "tiempo_respuesta_seg"
        const val RESPONDIDA_EN = "respondida_en"

        val CREATE_SQL = """
            CREATE TABLE IF NOT EXISTS $TABLE (
                $ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $CUESTIONARIO_ID INTEGER NOT NULL,
                $PREGUNTA_ID INTEGER NOT NULL,
                $ORDEN INTEGER NOT NULL DEFAULT 1,
                $RESPUESTA_USUARIO TEXT,
                $ES_CORRECTA INTEGER,
                $TIEMPO_RESPUESTA_SEG INTEGER NOT NULL DEFAULT 0,
                $RESPONDIDA_EN TEXT,
                UNIQUE ($CUESTIONARIO_ID, $PREGUNTA_ID),
                FOREIGN KEY ($CUESTIONARIO_ID) REFERENCES ${Cuestionario.TABLE}(${Cuestionario.ID}) ON DELETE CASCADE,
                FOREIGN KEY ($PREGUNTA_ID) REFERENCES ${BancoPreguntas.TABLE}(${BancoPreguntas.ID}) ON DELETE NO ACTION
            );
        """.trimIndent()
    }

    val ALL_CREATE_TABLES = listOf(
        Usuario.CREATE_SQL,
        Cuaderno.CREATE_SQL,
        Material.CREATE_SQL,
        Tema.CREATE_SQL,
        ChatTutor.CREATE_SQL,
        Flashcard.CREATE_SQL,
        BancoPreguntas.CREATE_SQL,
        Cuestionario.CREATE_SQL,
        CuestionarioPregunta.CREATE_SQL
    )

    val ALL_TABLES_DROP_ORDER = listOf(
        CuestionarioPregunta.TABLE,
        Cuestionario.TABLE,
        BancoPreguntas.TABLE,
        Flashcard.TABLE,
        ChatTutor.TABLE,
        Tema.TABLE,
        Material.TABLE,
        Cuaderno.TABLE,
        Usuario.TABLE
    )
}

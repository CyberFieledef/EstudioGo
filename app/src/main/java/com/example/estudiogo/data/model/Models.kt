package com.example.estudiogo.data.model

data class Usuario(
    val id: Long = 0L,
    val nombre: String,
    val apellidos: String,
    val username: String,
    val email: String,
    val passwordHash: String,
    val creadoEn: String = ""
)

data class Cuaderno(
    val id: Long = 0L,
    val usuarioId: Long,
    val nombre: String,
    val descripcion: String? = null,
    val materia: String = "General",
    val estado: String = "activo",
    val creadoEn: String = "",
    val actualizadoEn: String = ""
)

data class Material(
    val id: Long = 0L,
    val cuadernoId: Long,
    val tipo: String,
    val titulo: String = "",
    val uri: String,
    val textoExtraido: String? = null,
    val estadoProcesamiento: String = "procesado",
    val creadoEn: String = ""
)

data class Tema(
    val id: Long = 0L,
    val cuadernoId: Long,
    val nombre: String,
    val resumen: String? = null,
    val puntosClave: String? = null,
    val orden: Int = 1,
    val dificultad: String = "básico",
    val estadoAvance: String = "sin empezar",
    val creadoEn: String = ""
)

data class ChatTutor(
    val id: Long = 0L,
    val temaId: Long,
    val rol: String,          // "estudiante" | "ia"
    val tipoMensaje: String = "duda", // "duda" | "consejo" | "explicacion"
    val mensaje: String,
    val creadoEn: String = ""
)

data class Flashcard(
    val id: Long = 0L,
    val temaId: Long,
    val pregunta: String,
    val respuesta: String,
    val pistaIa: String? = null,
    val estado: String = "pendiente",
    val origen: String? = null,
    val vecesRepasada: Int = 0,
    val vecesAcertada: Int = 0,
    val ultimaRevision: String? = null,
    val proximaRevision: String? = null,
    val creadoEn: String = ""
)

data class BancoPregunta(
    val id: Long = 0L,
    val temaId: Long,
    val enunciado: String,
    val opcionA: String,
    val opcionB: String,
    val opcionC: String,
    val correcta: String,
    val explicacion: String? = null,
    val dificultad: String = "media",
    val origen: String? = null,
    val creadoEn: String = ""
)

data class Cuestionario(
    val id: Long = 0L,
    val temaId: Long,
    val titulo: String,
    val consejoIa: String? = null,
    val creadoEn: String = ""
)

data class CuestionarioPregunta(
    val id: Long = 0L,
    val cuestionarioId: Long,
    val preguntaId: Long,
    val orden: Int = 1,
    val respuestaUsuario: String? = null,
    val esCorrecta: Boolean? = null,
    val tiempoRespuestaSeg: Int = 0,
    val respondidaEn: String? = null
)

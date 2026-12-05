package com.example.estudiogo.data

import android.content.Context
import com.example.estudiogo.data.dao.EstudioGoDao
import com.example.estudiogo.data.model.BancoPregunta
import com.example.estudiogo.data.model.Cuaderno
import com.example.estudiogo.data.model.Flashcard
import com.example.estudiogo.data.model.Tema
import java.security.MessageDigest

/**
 * Maneja la sesión del usuario activo y siembra un cuaderno inicial si el usuario aún no tiene ninguno.
 */
class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences("estudiogo_session", Context.MODE_PRIVATE)

    fun guardarSesion(usuarioId: Long, nombre: String, email: String) {
        prefs.edit()
            .putLong(KEY_USER_ID, usuarioId)
            .putString(KEY_USER_NAME, nombre)
            .putString(KEY_USER_EMAIL, email)
            .apply()
    }

    fun obtenerUsuarioId(): Long = prefs.getLong(KEY_USER_ID, -1L)

    fun obtenerNombre(): String = prefs.getString(KEY_USER_NAME, "Usuario") ?: "Usuario"

    fun obtenerEmail(): String = prefs.getString(KEY_USER_EMAIL, "usuario@gmail.com") ?: "usuario@gmail.com"

    fun haySesionActiva(): Boolean = obtenerUsuarioId() > 0L

    fun cerrarSesion() {
        prefs.edit().clear().apply()
    }

    /**
     * Registra actividad de estudio del día actual y actualiza la racha real por días.
     * - Primer día: racha = 1
     * - Día consecutivo (ayer estudió): racha + 1
     * - Mismo día: mantiene la racha actual
     * - Si pasaron 2+ días sin estudiar: reinicia a 1
     */
    fun registrarActividadHoy(): Int {
        val hoy = java.time.LocalDate.now()
        val hoyStr = hoy.toString()
        val ultimoStr = prefs.getString(KEY_ULTIMA_FECHA_RACHA, null)
        var racha = prefs.getInt(KEY_RACHA_DIAS, 0)

        if (ultimoStr == null) {
            racha = 1
        } else if (ultimoStr != hoyStr) {
            val ultimo = runCatching { java.time.LocalDate.parse(ultimoStr) }.getOrNull()
            racha = if (ultimo != null && ultimo.plusDays(1) == hoy) {
                racha + 1
            } else {
                1
            }
        }
        prefs.edit()
            .putString(KEY_ULTIMA_FECHA_RACHA, hoyStr)
            .putInt(KEY_RACHA_DIAS, racha)
            .apply()
        return racha
    }

    fun obtenerRachaDias(): Int = prefs.getInt(KEY_RACHA_DIAS, 0)

    companion object {
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_RACHA_DIAS = "racha_dias"
        private const val KEY_ULTIMA_FECHA_RACHA = "ultima_fecha_racha"

        fun hashPassword(password: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun sembrarCuadernoInicialSiVacio(dao: EstudioGoDao, usuarioId: Long) {
            // Siembra desactivada: la BD debe empezar vacía.
            // El usuario crea sus propios cuadernos desde la app.
        }
    }
}

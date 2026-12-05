package com.example.estudiogo

import com.example.estudiogo.data.db.EstudioGoContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DatabaseSchemaTest {

    @Test
    fun todasLasNueveTablasEstanDefinidas() {
        assertEquals(9, EstudioGoContract.ALL_CREATE_TABLES.size)
        assertEquals(9, EstudioGoContract.ALL_TABLES_DROP_ORDER.size)
    }

    @Test
    fun usuarioTieneRestriccionesUnicas() {
        val sql = EstudioGoContract.Usuario.CREATE_SQL
        assertTrue(sql.contains("username TEXT NOT NULL UNIQUE"))
        assertTrue(sql.contains("email TEXT NOT NULL UNIQUE"))
    }

    @Test
    fun bancoPreguntasYCuestionarioTienenConstraints() {
        assertTrue(
            EstudioGoContract.BancoPreguntas.CREATE_SQL
                .contains("CHECK (correcta IN ('A', 'B', 'C', 'a', 'b', 'c'))")
        )
        assertTrue(
            EstudioGoContract.Cuestionario.CREATE_SQL
                .contains("FOREIGN KEY (tema_id) REFERENCES tema(id) ON DELETE CASCADE")
        )
    }

    @Test
    fun cuestionarioPreguntaTieneUniqueComposta() {
        assertTrue(
            EstudioGoContract.CuestionarioPregunta.CREATE_SQL
                .contains("UNIQUE (cuestionario_id, pregunta_id)")
        )
    }
}

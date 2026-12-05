package com.example.estudiogo

import android.database.sqlite.SQLiteConstraintException
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.estudiogo.data.dao.EstudioGoDao
import com.example.estudiogo.data.db.EstudioGoDbHelper
import com.example.estudiogo.data.model.BancoPregunta
import com.example.estudiogo.data.model.Cuaderno
import com.example.estudiogo.data.model.Cuestionario
import com.example.estudiogo.data.model.CuestionarioPregunta
import com.example.estudiogo.data.model.Flashcard
import com.example.estudiogo.data.model.Material
import com.example.estudiogo.data.model.Tema
import com.example.estudiogo.data.model.Usuario
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EstudioGoDbTest {

    private lateinit var dbHelper: EstudioGoDbHelper
    private lateinit var dao: EstudioGoDao
    private val testDbName = "test_estudiogo.db"

    @Before
    fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(testDbName)
        dbHelper = EstudioGoDbHelper(context, testDbName)
        dao = EstudioGoDao(dbHelper)
    }

    @After
    fun tearDown() {
        dbHelper.close()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(testDbName)
    }

    @Test
    fun flujoCompletoCrudYCascade() {
        val userId = dao.insertarUsuario(
            Usuario(
                nombre = "Ana",
                apellidos = "Pérez",
                username = "anap",
                email = "ana@example.com",
                passwordHash = "hash123"
            )
        )
        assertTrue(userId > 0)
        assertNotNull(dao.obtenerUsuarioPorUsernameOEmail("anap"))

        val cuadernoId = dao.insertarCuaderno(
            Cuaderno(usuarioId = userId, nombre = "Anatomía", descripcion = "Apuntes")
        )
        val materialId = dao.insertarMaterial(
            Material(cuadernoId = cuadernoId, tipo = "PDF", uri = "content://doc/1")
        )
        val temaId = dao.insertarTema(
            Tema(
                cuadernoId = cuadernoId,
                materialId = materialId,
                nombre = "Sistema Óseo",
                resumen = "Resumen breve"
            )
        )
        val flashcardId = dao.insertarFlashcard(
            Flashcard(temaId = temaId, pregunta = "¿Cuántos huesos?", respuesta = "206", origen = "IA")
        )
        assertTrue(flashcardId > 0)
        assertEquals(1, dao.listarFlashcardsPorTema(temaId).size)

        val preguntaId = dao.insertarPregunta(
            BancoPregunta(
                temaId = temaId,
                enunciado = "Hueso más largo",
                opcionA = "Fémur",
                opcionB = "Tibia",
                opcionC = "Húmero",
                correcta = "A",
                origen = "IA"
            )
        )
        val cuestionarioId = dao.insertarCuestionario(
            Cuestionario(temaId = temaId, titulo = "Quiz 1", aciertos = 1, total = 10)
        )
        val cpId = dao.insertarCuestionarioPregunta(
            CuestionarioPregunta(
                cuestionarioId = cuestionarioId,
                preguntaId = preguntaId,
                respuestaUsuario = "A",
                esCorrecta = true
            )
        )
        assertTrue(cpId > 0)
        assertEquals(1, dao.listarDetallesPorCuestionario(cuestionarioId).size)

        // Al eliminar el usuario, ON DELETE CASCADE limpia cuaderno, material, tema, etc.
        dao.eliminarUsuario(userId)
        assertEquals(0, dao.listarCuadernosPorUsuario(userId).size)
        assertEquals(0, dao.listarTemasPorCuaderno(cuadernoId).size)
    }

    @Test(expected = SQLiteConstraintException::class)
    fun rechazaRespuestaCorrectaInvalidaEnBancoPreguntas() {
        val userId = dao.insertarUsuario(
            Usuario(
                nombre = "Luis",
                apellidos = "Gómez",
                username = "luisg",
                email = "luis@example.com",
                passwordHash = "hash"
            )
        )
        val cuadernoId = dao.insertarCuaderno(Cuaderno(usuarioId = userId, nombre = "Bio"))
        val temaId = dao.insertarTema(Tema(cuadernoId = cuadernoId, nombre = "Célula"))

        dao.insertarPregunta(
            BancoPregunta(
                temaId = temaId,
                enunciado = "Pregunta",
                opcionA = "1",
                opcionB = "2",
                opcionC = "3",
                correcta = "Z" // Inválida por CHECK
            )
        )
    }
}

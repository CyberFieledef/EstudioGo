package com.example.estudiogo

import android.database.sqlite.SQLiteConstraintException
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.estudiogo.data.SessionManager
import com.example.estudiogo.data.dao.EstudioGoDao
import com.example.estudiogo.data.db.EstudioGoDbHelper
import com.example.estudiogo.data.model.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InstrumentedTests {

    private lateinit var dbHelper: EstudioGoDbHelper
    private lateinit var dao: EstudioGoDao
    private lateinit var session: SessionManager
    private val testDb = "test_ui_estudiogo.db"

    @Before
    fun setup() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        ctx.deleteDatabase(testDb)
        dbHelper = EstudioGoDbHelper(ctx, testDb)
        dao = EstudioGoDao(dbHelper)
        session = SessionManager(ctx)
        session.cerrarSesion()
    }

    @After
    fun tearDown() {
        dbHelper.close()
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        ctx.deleteDatabase(testDb)
    }

    // ══════════════════════════════════════════════════════════════════
    // 1. PRUEBAS DE BASE DE DATOS
    // ══════════════════════════════════════════════════════════════════

    @Test fun bd_insert_usuario_devuelve_id_positivo() {
        val id = dao.insertarUsuario(Usuario(nombre="Ana", apellidos="Pérez",
            username="anap", email="ana@test.com", passwordHash="hash"))
        assertTrue("El ID debe ser > 0", id > 0)
    }

    @Test fun bd_buscar_usuario_por_email_ok() {
        dao.insertarUsuario(Usuario(nombre="Luis", apellidos="Gómez",
            username="luisg", email="luis@test.com", passwordHash="hash"))
        val u = dao.obtenerUsuarioPorUsernameOEmail("luis@test.com")
        assertNotNull(u)
        assertEquals("luis@test.com", u!!.email)
    }

    @Test fun bd_buscar_usuario_por_username_ok() {
        dao.insertarUsuario(Usuario(nombre="Luis", apellidos="Gómez",
            username="luisg2", email="luis2@test.com", passwordHash="hash"))
        val u = dao.obtenerUsuarioPorUsernameOEmail("luisg2")
        assertNotNull(u)
        assertEquals("luisg2", u!!.username)
    }

    @Test fun bd_usuario_inexistente_devuelve_null() {
        val u = dao.obtenerUsuarioPorUsernameOEmail("noexiste@nada.com")
        assertNull(u)
    }

    @Test(expected = SQLiteConstraintException::class)
    fun bd_email_duplicado_lanza_excepcion() {
        dao.insertarUsuario(Usuario(nombre="A", apellidos="B", username="u1",
            email="dup@test.com", passwordHash="h"))
        dao.insertarUsuario(Usuario(nombre="C", apellidos="D", username="u2",
            email="dup@test.com", passwordHash="h"))
    }

    @Test fun bd_cuaderno_se_crea_y_lista() {
        val uid = dao.insertarUsuario(Usuario(nombre="X", apellidos="Y",
            username="xy", email="xy@test.com", passwordHash="h"))
        dao.insertarCuaderno(Cuaderno(usuarioId=uid, nombre="Biología"))
        dao.insertarCuaderno(Cuaderno(usuarioId=uid, nombre="Química"))
        val lista = dao.listarCuadernosPorUsuario(uid)
        assertEquals(2, lista.size)
    }

    @Test fun bd_tema_sin_material_id_se_inserta_correctamente() {
        val uid = dao.insertarUsuario(Usuario(nombre="T", apellidos="T",
            username="tt", email="tt@test.com", passwordHash="h"))
        val cid = dao.insertarCuaderno(Cuaderno(usuarioId=uid, nombre="Test"))
        val tid = dao.insertarTema(Tema(cuadernoId=cid, nombre="Tema 1"))
        assertTrue(tid > 0)
        val temas = dao.listarTemasPorCuaderno(cid)
        assertEquals(1, temas.size)
    }

    @Test fun bd_flashcard_se_inserta_y_su_estado_se_actualiza() {
        val uid = dao.insertarUsuario(Usuario(nombre="F", apellidos="F",
            username="ff", email="ff@test.com", passwordHash="h"))
        val cid = dao.insertarCuaderno(Cuaderno(usuarioId=uid, nombre="C"))
        val tid = dao.insertarTema(Tema(cuadernoId=cid, nombre="T"))
        val fid = dao.insertarFlashcard(Flashcard(temaId=tid, pregunta="P", respuesta="R"))
        assertTrue(fid > 0)
        val filas = dao.actualizarEstadoFlashcard(fid, "aprendido", "2026-11-27 10:00:00")
        assertEquals(1, filas)
        val cards = dao.listarFlashcardsPorTema(tid)
        assertEquals("aprendido", cards.first().estado)
    }

    @Test(expected = SQLiteConstraintException::class)
    fun bd_banco_preguntas_correcta_invalida_lanza_excepcion() {
        val uid = dao.insertarUsuario(Usuario(nombre="Z", apellidos="Z",
            username="zz", email="zz@test.com", passwordHash="h"))
        val cid = dao.insertarCuaderno(Cuaderno(usuarioId=uid, nombre="C"))
        val tid = dao.insertarTema(Tema(cuadernoId=cid, nombre="T"))
        dao.insertarPregunta(BancoPregunta(temaId=tid,
            enunciado="?", opcionA="1", opcionB="2", opcionC="3",
            correcta="Z")) // ← inválida: no es A, B o C
    }

    @Test fun bd_cascade_delete_elimina_todo_al_borrar_usuario() {
        val uid = dao.insertarUsuario(Usuario(nombre="D", apellidos="D",
            username="dd", email="dd@test.com", passwordHash="h"))
        val cid = dao.insertarCuaderno(Cuaderno(usuarioId=uid, nombre="C"))
        val tid = dao.insertarTema(Tema(cuadernoId=cid, nombre="T"))
        dao.insertarFlashcard(Flashcard(temaId=tid, pregunta="P", respuesta="R"))
        dao.eliminarUsuario(uid)
        assertEquals(0, dao.listarCuadernosPorUsuario(uid).size)
        assertEquals(0, dao.listarFlashcardsPorTema(tid).size)
    }

    @Test fun bd_cuestionario_total_valido_10_20_30() {
        val uid = dao.insertarUsuario(Usuario(nombre="Q", apellidos="Q",
            username="qq", email="qq@test.com", passwordHash="h"))
        val cid = dao.insertarCuaderno(Cuaderno(usuarioId=uid, nombre="C"))
        val tid = dao.insertarTema(Tema(cuadernoId=cid, nombre="T"))
        val id10 = dao.insertarCuestionario(Cuestionario(temaId=tid, titulo="Q10", total=10))
        val id20 = dao.insertarCuestionario(Cuestionario(temaId=tid, titulo="Q20", total=20))
        val id30 = dao.insertarCuestionario(Cuestionario(temaId=tid, titulo="Q30", total=30))
        assertTrue(id10 > 0 && id20 > 0 && id30 > 0)
    }

    @Test fun bd_siembra_inicial_crea_tema_flashcards_y_preguntas() {
        val uid = dao.insertarUsuario(Usuario(nombre="S", apellidos="S",
            username="ss", email="ss@test.com", passwordHash="h"))
        SessionManager.sembrarCuadernoInicialSiVacio(dao, uid)
        val cuadernos = dao.listarCuadernosPorUsuario(uid)
        assertEquals(1, cuadernos.size)
        val temas = dao.listarTemasPorCuaderno(cuadernos[0].id)
        assertTrue(temas.isNotEmpty())
        val flashcards = dao.listarFlashcardsPorTema(temas[0].id)
        assertTrue(flashcards.isNotEmpty())
        val preguntas = dao.listarPreguntasPorTema(temas[0].id)
        assertTrue(preguntas.isNotEmpty())
    }

    @Test fun bd_siembra_no_duplica_si_ya_tiene_cuadernos() {
        val uid = dao.insertarUsuario(Usuario(nombre="N", apellidos="N",
            username="nn", email="nn@test.com", passwordHash="h"))
        SessionManager.sembrarCuadernoInicialSiVacio(dao, uid)
        SessionManager.sembrarCuadernoInicialSiVacio(dao, uid) // segunda llamada
        assertEquals("No debe duplicar cuadernos", 1, dao.listarCuadernosPorUsuario(uid).size)
    }

    // ══════════════════════════════════════════════════════════════════
    // 2. PRUEBAS DE UI - PANTALLA DE LOGIN (Espresso)
    // ══════════════════════════════════════════════════════════════════

    @Test fun ui_login_botones_estan_visibles() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.button2)).check(matches(isDisplayed()))  // Iniciar Sesión
            onView(withId(R.id.button)).check(matches(isDisplayed()))   // Google
            onView(withId(R.id.textView5)).check(matches(isDisplayed())) // Registrate
            onView(withId(R.id.textView3)).check(matches(isDisplayed())) // Olvidaste
        }
    }

    @Test fun ui_login_campos_de_entrada_visibles() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.editTextTextEmailAddress)).check(matches(isDisplayed()))
            onView(withId(R.id.editTextNumberPassword)).check(matches(isDisplayed()))
        }
    }

    @Test fun ui_login_campos_aceptan_texto() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.editTextTextEmailAddress))
                .perform(clearText(), typeText("test@test.com"), closeSoftKeyboard())
            onView(withId(R.id.editTextTextEmailAddress))
                .check(matches(withText("test@test.com")))
        }
    }

    @Test fun ui_login_campos_vacios_no_crashea() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.editTextTextEmailAddress)).perform(clearText())
            onView(withId(R.id.editTextNumberPassword)).perform(clearText())
            onView(withId(R.id.button2)).perform(click()) // Sin crash esperado
        }
    }

    @Test fun ui_login_click_registrate_no_crashea() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.textView5)).perform(click())
        }
    }

    @Test fun ui_login_click_olvidaste_no_crashea() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.textView3)).perform(click())
        }
    }

    @Test fun ui_login_google_button_es_clickeable() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withId(R.id.button)).check(matches(isClickable()))
        }
    }
}

package com.example.estudiogo.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.Log

/**
 * Extrae bitmaps del material seleccionado por el usuario (imagen o PDF).
 * El resultado se pasa a GeminiService para que la IA analice el contenido real.
 */
object MaterialExtractor {

    /**
     * Extrae una lista de Bitmaps desde una URI de imagen o PDF.
     * - Imagen (JPG, PNG, WEBP): devuelve la imagen redimensionada.
     * - PDF: renderiza cada página como Bitmap (máx. 10 páginas).
     * - Otro tipo o error: devuelve lista vacía.
     */
    fun extraerPaginas(context: Context, uri: Uri, tipo: String): List<Bitmap> {
        return try {
            when {
                tipo == "IMAGEN" || esImagen(context, uri) -> extraerImagen(context, uri)
                tipo == "PDF" || esPdf(context, uri)      -> extraerPdf(context, uri)
                else -> emptyList()
            }
        } catch (e: Exception) {
            Log.e("MaterialExtractor", "Error extrayendo material: ${e.message}", e)
            emptyList()
        }
    }

    // ── Imagen ───────────────────────────────────────────────────────────

    private fun extraerImagen(context: Context, uri: Uri): List<Bitmap> {
        val stream = context.contentResolver.openInputStream(uri) ?: return emptyList()
        val bitmap = BitmapFactory.decodeStream(stream)
        stream.close()
        return if (bitmap != null) listOf(escalar(bitmap, 1024)) else emptyList()
    }

    // ── PDF ──────────────────────────────────────────────────────────────

    private fun extraerPdf(context: Context, uri: Uri): List<Bitmap> {
        val pfd: ParcelFileDescriptor =
            context.contentResolver.openFileDescriptor(uri, "r") ?: return emptyList()

        val paginas = mutableListOf<Bitmap>()
        PdfRenderer(pfd).use { renderer ->
            val totalPaginas = minOf(renderer.pageCount, 10) // máx 10 páginas
            for (i in 0 until totalPaginas) {
                renderer.openPage(i).use { page ->
                    // Renderizar a 150 DPI (escala razonable para Gemini)
                    val escala = 1.5f
                    val ancho = (page.width * escala).toInt()
                    val alto = (page.height * escala).toInt()
                    val bitmap = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    paginas.add(escalar(bitmap, 1024))
                }
            }
        }
        pfd.close()
        return paginas
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    /** Redimensiona manteniendo aspecto, sin superar maxLado px. */
    private fun escalar(src: Bitmap, maxLado: Int): Bitmap {
        val factor = minOf(maxLado.toFloat() / src.width, maxLado.toFloat() / src.height)
        if (factor >= 1f) return src
        val w = (src.width * factor).toInt()
        val h = (src.height * factor).toInt()
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    private fun esImagen(context: Context, uri: Uri): Boolean {
        val mime = context.contentResolver.getType(uri) ?: return false
        return mime.startsWith("image/")
    }

    private fun esPdf(context: Context, uri: Uri): Boolean {
        val mime = context.contentResolver.getType(uri) ?: return false
        return mime == "application/pdf"
    }
}

package com.lopex57.inicio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import java.io.File

/**
 * Padroniza os ícones. Cada um é convertido uma única vez e guardado em arquivo;
 * nas próximas vezes o launcher só lê a imagem pronta.
 */
class Conversor(private val context: Context) {
    private val lado = (52 * context.resources.displayMetrics.density).toInt()
    private val corDoTexto = context.getColor(R.color.texto)
    private val pasta = File(context.cacheDir, "icones").apply { mkdirs() }

    fun nomeDoArquivo(chave: String, atualizadoEm: Long): String =
        "v1_${lado}_${chave.replace(Regex("[^A-Za-z0-9._-]"), "_")}_$atualizadoEm.png"

    fun obter(arquivo: String, original: () -> Drawable?): Bitmap? {
        val guardado = File(pasta, arquivo)
        if (guardado.exists()) BitmapFactory.decodeFile(guardado.path)?.let { return it }
        val icone = original() ?: return null
        val pronto = converter(icone)
        // Grava com outro nome e renomeia, para nunca sobrar um arquivo pela metade.
        val temporario = File(pasta, "$arquivo.tmp")
        try {
            temporario.outputStream().use { pronto.compress(Bitmap.CompressFormat.PNG, 100, it) }
            temporario.renameTo(guardado)
        } catch (e: java.io.IOException) {
            temporario.delete()
        }
        return pronto
    }

    /** Apaga os ícones de aplicativos removidos ou de versões antigas. */
    fun limpar(emUso: Set<String>) {
        pasta.listFiles()?.forEach { if (it.name !in emUso) it.delete() }
    }

    private fun converter(icone: Drawable): Bitmap {
        val umaCor = versaoDeUmaCor(icone)
        return if (umaCor != null) desenharUmaCor(umaCor) else desenharEmCinza(icone)
    }

    /** Desde o Android 13, o aplicativo pode trazer um desenho próprio de uma cor. */
    private fun versaoDeUmaCor(icone: Drawable): Drawable? =
        if (Build.VERSION.SDK_INT >= 33 && icone is AdaptiveIconDrawable) icone.monochrome else null

    private fun desenharUmaCor(camada: Drawable): Bitmap {
        val imagem = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
        val sobra = (lado * 0.15f).toInt()
        camada.mutate().apply {
            setBounds(-sobra, -sobra, lado + sobra, lado + sobra)
            setColorFilter(corDoTexto, PorterDuff.Mode.SRC_IN)
            draw(Canvas(imagem))
        }
        return imagem
    }

    /** Para os outros aplicativos: recorta em círculo e tira a cor. */
    private fun desenharEmCinza(icone: Drawable): Bitmap {
        val colorida = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
        val tela = Canvas(colorida)
        val meio = lado / 2f
        tela.clipPath(Path().apply { addCircle(meio, meio, meio, Path.Direction.CW) })
        if (icone is AdaptiveIconDrawable) {
            // As camadas têm 108 de lado, mas só os 72 do meio aparecem.
            val sobra = lado / 4
            listOf(icone.background, icone.foreground).forEach { camada ->
                camada?.setBounds(-sobra, -sobra, lado + sobra, lado + sobra)
                camada?.draw(tela)
            }
        } else {
            val margem = (lado * 0.2f).toInt()
            icone.setBounds(margem, margem, lado - margem, lado - margem)
            icone.draw(tela)
        }

        val cinza = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
        val semCor = ColorMatrix().apply { setSaturation(0f) }
        semCor.postConcat(ColorMatrix().apply { setScale(0.82f, 0.82f, 0.82f, 1f) })
        val pincel = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        pincel.colorFilter = ColorMatrixColorFilter(semCor)
        Canvas(cinza).drawBitmap(colorida, 0f, 0f, pincel)
        colorida.recycle()
        return cinza
    }
}

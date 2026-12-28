package com.lopex57.inicio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.os.Build
import java.io.File

/**
 * Transforma os ícones em logotipos de uma cor, inteiros e nítidos. Cada um é
 * desenhado grande em uma [Mesa], separado do fundo e medido, e só então reduzido para
 * os pontos exatos de cada tela. O resultado fica em arquivo; nas próximas vezes o
 * launcher só lê a imagem pronta.
 */
class Conversor(private val context: Context) {
    private val densidade = context.resources.displayMetrics.densityDpi
    private val pasta = File(context.cacheDir, "icones").apply { mkdirs() }
    private var mesa: Mesa? = null

    /** O tamanho faz parte do nome, então mudar a escala da tela refaz as imagens. */
    fun nomeDoArquivo(chave: String, atualizadoEm: Long, lado: Int): String =
        "v4_${lado}_${chave.replace(Regex("[^A-Za-z0-9._-]"), "_")}_$atualizadoEm.png"

    /** As imagens já prontas, uma por tamanho, ou nulo se faltar alguma. */
    fun guardadas(chave: String, atualizadoEm: Long, lados: List<Int>): List<Bitmap>? = lados.map { lado ->
        val arquivo = File(pasta, nomeDoArquivo(chave, atualizadoEm, lado))
        val imagem = if (arquivo.exists()) BitmapFactory.decodeFile(arquivo.path) else null
        if (imagem == null || imagem.width != lado) return null
        imagem.density = densidade
        imagem
    }

    /** Converte o ícone uma vez e grava uma imagem para cada tamanho pedido. */
    fun converter(icone: Drawable, chave: String, atualizadoEm: Long, lados: List<Int>): List<Bitmap> {
        val arte = separar(icone, mesaPara(lados.max()))
        return lados.map { lado ->
            val imagem = Bitmap.createBitmap(arte.emTamanho(lado), lado, lado, Bitmap.Config.ARGB_8888)
            imagem.density = densidade
            gravar(imagem, nomeDoArquivo(chave, atualizadoEm, lado))
            imagem
        }
    }

    /** Apaga os ícones de aplicativos removidos ou de versões antigas. */
    fun limpar(emUso: Set<String>) {
        pasta.listFiles()?.forEach { if (it.name !in emUso) it.delete() }
    }

    /** Devolve a memória da mesa, que só é usada durante a conversão. */
    fun guardarMesa() {
        mesa = null
    }

    private fun gravar(imagem: Bitmap, nome: String) {
        // Grava com outro nome e renomeia, para nunca sobrar um arquivo pela metade.
        val temporario = File(pasta, "$nome.tmp")
        try {
            temporario.outputStream().use { imagem.compress(Bitmap.CompressFormat.PNG, 100, it) }
            temporario.renameTo(File(pasta, nome))
        } catch (e: java.io.IOException) {
            temporario.delete()
        }
    }

    /** Tenta do melhor para o pior: desenho de uma cor, símbolo, ícone inteiro em cinza. */
    private fun separar(icone: Drawable, mesa: Mesa): Arte {
        val lado = mesa.lado
        if (icone !is AdaptiveIconDrawable) return doIconeAntigo(mesa.pintarSolto(icone), lado, mesa.origem(icone))

        // Desde o Android 13, o aplicativo pode trazer um desenho próprio de uma cor.
        val umaCor = if (Build.VERSION.SDK_INT >= 33) icone.monochrome else null
        if (umaCor != null) {
            deUmaCor(mesa.pintar(umaCor), lado, mesa.origem(umaCor))?.let { return it }
        }
        val fundo = mesa.pintar(icone.background, base = Color.BLACK).copyOf()
        val completo = mesa.pintar(icone.background, icone.foreground, base = Color.BLACK)
        val origem = mesa.origem(icone.foreground)
        return dasCamadas(completo, fundo, lado, origem)
            ?: daImagem(completo, areaVisivel(lado), lado, origem)
            ?: inteiro(completo, areaVisivel(lado), lado, origem)
    }

    /** Pelo menos o dobro do que vai para a tela, para o contorno sair suave. */
    private fun mesaPara(destino: Int): Mesa {
        val preciso = maxOf(LADO_DA_MESA, (destino * 2.6f / 108).toInt() * 108 + 108)
        return mesa?.takeIf { it.lado == preciso } ?: Mesa(preciso).also { mesa = it }
    }

    private companion object {
        /** A maior resolução que um aplicativo traz: camadas de 108 dp com 4 pontos por dp. */
        const val LADO_DA_MESA = 432
    }
}

/** Onde o ícone é desenhado grande, sem recorte. Uma só, reaproveitada por todos. */
private class Mesa(val lado: Int) {
    private val imagem = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
    private val tela = Canvas(imagem)
    private val pontos = IntArray(lado * lado)

    /** Pinta as camadas uma sobre a outra. O resultado vale até a próxima pintura. */
    fun pintar(vararg camadas: Drawable?, base: Int = Color.TRANSPARENT): IntArray {
        imagem.eraseColor(base)
        for (camada in camadas) {
            camada?.setBounds(0, 0, lado, lado)
            camada?.draw(tela)
        }
        imagem.getPixels(pontos, 0, lado, 0, 0, lado, lado)
        return pontos
    }

    /** Ícone sem camadas: ocupa a mesa toda sem mudar de proporção. */
    fun pintarSolto(icone: Drawable): IntArray {
        val largura = icone.intrinsicWidth
        val altura = icone.intrinsicHeight
        val maior = maxOf(largura, altura)
        imagem.eraseColor(Color.TRANSPARENT)
        if (largura <= 0 || altura <= 0) icone.setBounds(0, 0, lado, lado) else {
            val dx = (lado - lado * largura / maior) / 2
            val dy = (lado - lado * altura / maior) / 2
            icone.setBounds(dx, dy, lado - dx, lado - dy)
        }
        icone.draw(tela)
        imagem.getPixels(pontos, 0, lado, 0, 0, lado, lado)
        return pontos
    }

    /** Quantos pontos a imagem original teria na mesa inteira. Desenhos em linhas não têm limite. */
    fun origem(camada: Drawable?): Int {
        var dentro = camada
        while (dentro is DrawableWrapper) dentro = dentro.drawable
        val original = (dentro as? BitmapDrawable)?.bitmap ?: return lado
        val largura = dentro.bounds.width()
        return if (largura <= 0) lado else (original.width * lado / largura).coerceIn(1, lado)
    }
}

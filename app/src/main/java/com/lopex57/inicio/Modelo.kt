package com.lopex57.inicio

import android.content.ComponentName
import android.content.pm.LauncherActivityInfo
import android.graphics.Bitmap
import android.os.UserHandle
import java.text.Normalizer
import java.util.Locale

/** Um aplicativo instalado, já com o ícone pronto para ser desenhado. */
class App(
    val chave: String,
    val nome: String,
    val componente: ComponentName,
    val usuario: UserHandle,
    /** Nulo enquanto o ícone ainda não foi convertido. */
    val logotipo: Logotipo?,
    /** Desenho padrão para telefone, câmera, agenda etc.; nulo para os outros. */
    val desenhoAutomatico: Desenho?,
    /** Falso para os aplicativos que vieram de fábrica. */
    val podeExcluir: Boolean,
    /** De onde vem o ícone original, para refazê-lo em outro tamanho. */
    val info: LauncherActivityInfo,
    val atualizadoEm: Long
) {
    val nomeDeBusca: String = simplificar(nome)

    fun com(logotipo: Logotipo): App =
        App(chave, nome, componente, usuario, logotipo, desenhoAutomatico, podeExcluir, info, atualizadoEm)
}

/** O ícone convertido para uma cor só, com os pontos exatos de cada lugar em que aparece. */
class Logotipo(val noInicio: Bitmap, val naLista: Bitmap)

/** Tira acentos e maiúsculas: "Câmera" vira "camera". */
fun simplificar(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD)
        .filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
        .lowercase(Locale.ROOT)
        .trim()

/** 0 = o nome começa com o texto, 1 = alguma palavra começa, 2 = contém, -1 = não tem. */
fun notaDaBusca(nome: String, texto: String): Int = when {
    nome.startsWith(texto) -> 0
    nome.contains(" $texto") -> 1
    nome.contains(texto) -> 2
    else -> -1
}

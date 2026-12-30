package com.lopex57.inicio

import android.content.ComponentName
import android.content.pm.LauncherActivityInfo
import android.graphics.Bitmap
import android.os.UserHandle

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

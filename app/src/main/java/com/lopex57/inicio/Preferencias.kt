package com.lopex57.inicio

import android.content.Context

/** O que fica salvo no celular: os favoritos e os ícones trocados. */
class Preferencias(context: Context) {
    private val dados = context.getSharedPreferences("inicio", Context.MODE_PRIVATE)

    /** Nulo enquanto os favoritos nunca foram definidos. */
    var favoritos: List<String>?
        get() = dados.getString("favoritos", null)?.split("\n")?.filter { it.isNotEmpty() }
        set(valor) = dados.edit().putString("favoritos", valor.orEmpty().joinToString("\n")).apply()

    /** Verdadeiro depois que o gesto de arrastar foi usado pela primeira vez. */
    var conheceOGesto: Boolean
        get() = dados.getBoolean("conhece_gesto", false)
        set(valor) = dados.edit().putBoolean("conhece_gesto", valor).apply()

    var dispensouFundoPreto: Boolean
        get() = dados.getBoolean("dispensou_fundo", false)
        set(valor) = dados.edit().putBoolean("dispensou_fundo", valor).apply()

    fun desenho(app: App): Desenho? = Desenho.porCodigo(dados.getString("desenho:" + app.chave, null))

    fun salvarDesenho(app: App, desenho: Desenho?) =
        dados.edit().putString("desenho:" + app.chave, desenho?.name).apply()

    companion object {
        const val MAXIMO_DE_FAVORITOS = 5
    }
}

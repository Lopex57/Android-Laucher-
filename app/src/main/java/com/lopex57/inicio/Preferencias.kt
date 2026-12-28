package com.lopex57.inicio

import android.content.Context

/** O que fica salvo no celular: favoritos, ícones trocados e a previsão do tempo. */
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

    /** A cidade da previsão, nula até ser escolhida. */
    var cidade: Cidade?
        get() = Cidade.ler(dados.getString("cidade", null))
        set(valor) = dados.edit().putString("cidade", valor?.guardar()).apply()

    /** A última resposta do Open-Meteo que deu certo, como veio. */
    var previsao: String?
        get() = dados.getString("previsao", null)
        set(valor) = dados.edit().putString("previsao", valor).apply()

    var previsaoBuscadaEm: Long?
        get() = dados.getLong("previsao_em", -1L).takeIf { it >= 0 }
        set(valor) = dados.edit().putLong("previsao_em", valor ?: -1L).apply()

    var previsaoTentadaEm: Long?
        get() = dados.getLong("previsao_tentada", -1L).takeIf { it >= 0 }
        set(valor) = dados.edit().putLong("previsao_tentada", valor ?: -1L).apply()

    fun desenho(app: App): Desenho? = Desenho.porCodigo(dados.getString("desenho:" + app.chave, null))

    fun salvarDesenho(app: App, desenho: Desenho?) =
        dados.edit().putString("desenho:" + app.chave, desenho?.name).apply()

    companion object {
        const val MAXIMO_DE_FAVORITOS = 5
    }
}

package com.lopex57.inicio

import android.content.Context

/** O que fica salvo no celular: o início e suas pastas, ícones trocados e a previsão do tempo. */
class Preferencias(context: Context) {
    private val dados = context.getSharedPreferences("inicio", Context.MODE_PRIVATE)

    /** Os itens e as pastas do início. Nulo enquanto nunca foram definidos. */
    var arrumacao: Arrumacao?
        get() = Arrumacao.ler(dados.getString("favoritos", null), dados.getString("pastas", null))
        set(valor) = dados.edit()
            .putString("favoritos", valor?.guardarItens())
            .putString("pastas", valor?.guardarPastas())
            .apply()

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

    /** O desenho escolhido para um aplicativo, pela chave, ou para uma pasta, pelo código. */
    fun desenho(de: String): Desenho? = Desenho.porCodigo(dados.getString("desenho:$de", null))

    fun salvarDesenho(de: String, desenho: Desenho?) =
        dados.edit().putString("desenho:$de", desenho?.name).apply()
}

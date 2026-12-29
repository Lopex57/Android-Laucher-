package com.lopex57.inicio

/** Uma pasta do início: o nome e a chave de cada aplicativo, na ordem em que aparecem. */
class Pasta(val codigo: String, val nome: String, val apps: List<String>) {
    val cheia: Boolean
        get() = apps.size >= MAXIMO

    fun com(apps: List<String>): Pasta = Pasta(codigo, nome, apps)

    companion object {
        /** O que cabe na tela sem rolar. */
        const val MAXIMO = 8
        const val MAIOR_NOME = 20

        /** Diferencia o código de uma pasta da chave de um aplicativo. */
        const val PREFIXO = "pasta:"
    }
}

/**
 * O que está no início: até cinco itens, cada um a chave de um aplicativo ou o código de
 * uma pasta. As [pastas] ficam na mesma ordem dos [itens].
 *
 * Um aplicativo fica em um lugar só, solto no início ou dentro de uma pasta. A lista
 * completa de aplicativos não depende disto e continua com todos.
 *
 * Uma arrumação nunca muda: cada operação devolve outra, e a antiga serve para voltar
 * atrás. As que podem não caber devolvem nulo.
 */
class Arrumacao(val itens: List<String>, val pastas: List<Pasta>) {

    /** Os aplicativos daqui: primeiro os soltos, depois os de dentro das pastas. */
    val apps: List<String>
        get() = itens.filter { pasta(it) == null } + pastas.flatMap { it.apps }

    fun pasta(codigo: String): Pasta? = pastas.firstOrNull { it.codigo == codigo }

    /** A pasta em que o aplicativo está, ou nulo. */
    fun pastaDe(app: String): Pasta? = pastas.firstOrNull { app in it.apps }

    /** Sem os aplicativos que foram desinstalados, para não ocuparem lugar. */
    fun so(instalados: Set<String>): Arrumacao = Arrumacao(
        itens.filter { it in instalados || pasta(it) != null },
        pastas.map { pasta -> pasta.com(pasta.apps.filter { it in instalados }) }
    )

    /** Se o aplicativo estava em uma pasta, sai dela. */
    fun porNoInicio(app: String): Arrumacao? = when {
        app in itens -> this
        itens.size >= MAXIMO -> null
        else -> sem(listOf(app)).let { Arrumacao(it.itens + app, it.pastas) }
    }

    fun tirarDoInicio(app: String): Arrumacao = Arrumacao(itens - app, pastas)

    /** Sai do início, ou da pasta em que estava, e entra no fim desta. */
    fun porNaPasta(app: String, codigo: String): Arrumacao? {
        val pasta = pasta(codigo) ?: return null
        if (app in pasta.apps) return this
        if (pasta.cheia) return null
        return sem(listOf(app)).trocar(codigo) { it.com(it.apps + app) }
    }

    /** Volta para o início, se ainda houver lugar; se não, fica só na lista. */
    fun tirarDaPasta(app: String): Arrumacao {
        if (pastaDe(app) == null) return this
        val resto = sem(listOf(app))
        return resto.porNoInicio(app) ?: resto
    }

    /** A pasta nova ocupa o lugar de um aplicativo do início ou, sem ele, vai para o fim. */
    fun criar(nome: String, apps: List<String>, noLugarDe: String?): Arrumacao? {
        val escolhidos = apps.distinct().take(Pasta.MAXIMO)
        val resto = sem(escolhidos)
        if (resto.itens.size >= MAXIMO) return null

        val codigo = Pasta.PREFIXO + ((pastas.maxOfOrNull { numero(it.codigo) } ?: 0) + 1)
        val nova = Pasta(codigo, nomeLimpo(nome, codigo), escolhidos)
        val lugar = if (noLugarDe !in itens) resto.itens.size
        else itens.takeWhile { it != noLugarDe }.count { it !in escolhidos }
        val novos = resto.itens.take(lugar) + codigo + resto.itens.drop(lugar)
        return Arrumacao(novos, (resto.pastas + nova).sortedBy { novos.indexOf(it.codigo) })
    }

    /** Quem entra sai de onde estava. Quem não veio na lista fica só na lista completa. */
    fun editar(codigo: String, nome: String, apps: List<String>): Arrumacao {
        val escolhidos = apps.distinct().take(Pasta.MAXIMO)
        return sem(escolhidos).trocar(codigo) { Pasta(codigo, nomeLimpo(nome, codigo), escolhidos) }
    }

    /** Só a pasta some. Nenhum aplicativo é desinstalado nem espalhado pelo início. */
    fun desfazer(codigo: String): Arrumacao =
        Arrumacao(itens - codigo, pastas.filter { it.codigo != codigo })

    /** Os mesmos itens em outra ordem. O que não vier na lista fica no fim. */
    fun ordenar(ordem: List<String>): Arrumacao {
        val novos = (ordem.filter { it in itens } + itens).distinct()
        return Arrumacao(novos, pastas.sortedBy { novos.indexOf(it.codigo) })
    }

    fun guardarItens(): String = itens.joinToString("\n")

    /** Uma pasta por linha: código, nome e aplicativos, separados por tabulação. */
    fun guardarPastas(): String =
        pastas.joinToString("\n") { (listOf(it.codigo, it.nome) + it.apps).joinToString("\t") }

    private fun sem(apps: List<String>): Arrumacao =
        Arrumacao(itens - apps.toSet(), pastas.map { it.com(it.apps - apps.toSet()) })

    private fun trocar(codigo: String, por: (Pasta) -> Pasta): Arrumacao =
        Arrumacao(itens, pastas.map { if (it.codigo == codigo) por(it) else it })

    /** Em uma linha só e sem passar do tamanho. Vazio, vira "Pasta", "Pasta 2" etc. */
    private fun nomeLimpo(texto: String, codigo: String): String {
        var limpo = texto.split(' ', '\t', '\n', '\r').filter { it.isNotEmpty() }.joinToString(" ").take(Pasta.MAIOR_NOME)
        // Um emoji ocupa duas letras; se só a primeira coube, sai inteiro.
        if (limpo.isNotEmpty() && limpo.last().isHighSurrogate()) limpo = limpo.dropLast(1)
        limpo = limpo.trim()
        if (limpo.isNotEmpty()) return limpo

        val usados = pastas.filter { it.codigo != codigo }.map { it.nome }
        var numero = 1
        while (true) {
            val nome = if (numero == 1) "Pasta" else "Pasta $numero"
            if (nome !in usados) return nome
            numero++
        }
    }

    companion object {
        const val MAXIMO = 5

        /**
         * Nulo enquanto o início nunca foi definido. Os itens guardados pelas versões sem
         * pastas valem como estão, e o que estiver estragado ou repetido é ignorado.
         */
        fun ler(itens: String?, pastas: String?): Arrumacao? {
            if (itens == null) return null
            val guardadas = pastas.orEmpty().split("\n")
                .map { it.split("\t") }
                .filter { it.size >= 2 && it[0].startsWith(Pasta.PREFIXO) && it[1].isNotEmpty() }
                .distinctBy { it[0] }
                .associateBy { it[0] }
            val lugares = itens.split("\n")
                .filter { it.isNotEmpty() && (!it.startsWith(Pasta.PREFIXO) || it in guardadas) }
                .distinct()
                .take(MAXIMO)
            val vistos = lugares.toMutableSet()
            val lidas = lugares.mapNotNull { guardadas[it] }.map { partes ->
                val apps = partes.drop(2).filter { it.isNotEmpty() && vistos.add(it) }
                Pasta(partes[0], partes[1], apps.take(Pasta.MAXIMO))
            }
            return Arrumacao(lugares, lidas)
        }

        private fun numero(codigo: String): Int = codigo.removePrefix(Pasta.PREFIXO).toIntOrNull() ?: 0
    }
}

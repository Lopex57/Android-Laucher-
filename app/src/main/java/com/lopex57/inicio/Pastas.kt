package com.lopex57.inicio

/** Uma pasta: o nome e a chave de cada aplicativo, na ordem em que aparecem. */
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
 * O que está no início e em cada pasta. Os [itens] do início são até cinco, cada um a chave
 * de um aplicativo ou o código de uma pasta. Todas as [pastas] aparecem na lista de
 * aplicativos, e as que também estão no início vêm primeiro aqui, na ordem dele.
 *
 * Um aplicativo que está em uma pasta não fica solto em mais nenhum lugar: nem no início,
 * nem na lista.
 *
 * Uma arrumação nunca muda: cada operação devolve outra, e a antiga serve para voltar
 * atrás. As que podem não caber devolvem nulo.
 */
class Arrumacao(val itens: List<String>, val pastas: List<Pasta>) {

    /** Os aplicativos daqui: primeiro os soltos, depois os de dentro das pastas. */
    val apps: List<String>
        get() = itens.filter { pasta(it) == null } + pastas.flatMap { it.apps }

    /** As pastas na ordem em que aparecem na lista de aplicativos. */
    val porNome: List<Pasta>
        get() = pastas.sortedWith { a, b ->
            val nomes = simplificar(a.nome).compareTo(simplificar(b.nome))
            if (nomes != 0) nomes else a.codigo.compareTo(b.codigo)
        }

    /** Destes aplicativos, os que não estão em nenhuma pasta. */
    fun soltos(todos: List<String>): List<String> {
        val guardados = pastas.flatMapTo(HashSet()) { it.apps }
        return todos.filter { it !in guardados }
    }

    fun pasta(codigo: String): Pasta? = pastas.firstOrNull { it.codigo == codigo }

    /** A pasta em que o aplicativo está, ou nulo. */
    fun pastaDe(app: String): Pasta? = pastas.firstOrNull { app in it.apps }

    /** Sem os aplicativos que foram desinstalados, para não ocuparem lugar. */
    fun so(instalados: Set<String>): Arrumacao = Arrumacao(
        itens.filter { it in instalados || pasta(it) != null },
        pastas.map { pasta -> pasta.com(pasta.apps.filter { it in instalados }) }
    )

    /** Um aplicativo, que sai da pasta em que estava, ou uma pasta, que continua na lista. */
    fun porNoInicio(item: String): Arrumacao? = when {
        item in itens -> this
        itens.size >= MAXIMO -> null
        else -> sem(listOf(item)).comItens { it + item }
    }

    /** O aplicativo ou a pasta continua na lista. */
    fun tirarDoInicio(item: String): Arrumacao = comItens { it - item }

    /** Sai do início, ou da pasta em que estava, e entra no fim desta. */
    fun porNaPasta(app: String, codigo: String): Arrumacao? {
        val pasta = pasta(codigo) ?: return null
        if (app in pasta.apps) return this
        if (pasta.cheia) return null
        return sem(listOf(app)).trocar(codigo) { it.com(it.apps + app) }
    }

    /** Volta para a lista e, se for pedido e houver lugar, também para o início. */
    fun tirarDaPasta(app: String, paraOInicio: Boolean): Arrumacao {
        if (pastaDe(app) == null) return this
        val resto = sem(listOf(app))
        return if (paraOInicio) resto.porNoInicio(app) ?: resto else resto
    }

    /**
     * A pasta nova ocupa o lugar de um aplicativo do início. Sem ele, ou sem lugar, fica só
     * na lista.
     */
    fun criar(nome: String, apps: List<String>, noLugarDe: String?): Arrumacao {
        val escolhidos = apps.distinct().take(Pasta.MAXIMO)
        val codigo = Pasta.PREFIXO + ((pastas.maxOfOrNull { numero(it.codigo) } ?: 0) + 1)
        val resto = sem(escolhidos)
        val com = Arrumacao(resto.itens, resto.pastas + Pasta(codigo, nomeLimpo(nome, codigo), escolhidos))
        if (noLugarDe !in itens || resto.itens.size >= MAXIMO) return com
        val lugar = itens.takeWhile { it != noLugarDe }.count { it !in escolhidos }
        return com.comItens { it.take(lugar) + codigo + it.drop(lugar) }
    }

    /** Quem entra sai de onde estava. Quem não veio na lista volta para a lista. */
    fun editar(codigo: String, nome: String, apps: List<String>): Arrumacao {
        val escolhidos = apps.distinct().take(Pasta.MAXIMO)
        return sem(escolhidos).trocar(codigo) { Pasta(codigo, nomeLimpo(nome, codigo), escolhidos) }
    }

    /** Só a pasta some. Os aplicativos voltam para a lista, sem se espalhar pelo início. */
    fun desfazer(codigo: String): Arrumacao =
        Arrumacao(itens - codigo, pastas.filter { it.codigo != codigo })

    /** Os mesmos itens em outra ordem. O que não vier na lista fica no fim. */
    fun ordenar(ordem: List<String>): Arrumacao =
        comItens { itens -> (ordem.filter { it in itens } + itens).distinct() }

    fun guardarItens(): String = itens.joinToString("\n")

    /** Uma pasta por linha: código, nome e aplicativos, separados por tabulação. */
    fun guardarPastas(): String =
        pastas.joinToString("\n") { (listOf(it.codigo, it.nome) + it.apps).joinToString("\t") }

    /** Muda o que está no início e põe as pastas na mesma ordem. */
    private fun comItens(mudar: (List<String>) -> List<String>): Arrumacao {
        val novos = mudar(itens)
        return Arrumacao(novos, naOrdem(novos, pastas))
    }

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
            val lidas = naOrdem(lugares, guardadas.values.map { Pasta(it[0], it[1], it.drop(2)) }).map { pasta ->
                pasta.com(pasta.apps.filter { it.isNotEmpty() && vistos.add(it) }.take(Pasta.MAXIMO))
            }
            return Arrumacao(lugares, lidas)
        }

        /** Primeiro as do início, na ordem dele. */
        private fun naOrdem(itens: List<String>, pastas: List<Pasta>): List<Pasta> =
            pastas.sortedBy { pasta -> itens.indexOf(pasta.codigo).let { if (it < 0) itens.size else it } }

        private fun numero(codigo: String): Int = codigo.removePrefix(Pasta.PREFIXO).toIntOrNull() ?: 0
    }
}

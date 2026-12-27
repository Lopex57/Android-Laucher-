package com.lopex57.inicio

/**
 * Lê JSON sem biblioteca: objetos viram Map, listas viram List, números viram
 * Double. Basta para as respostas do Open-Meteo. Texto quebrado gera
 * IllegalArgumentException.
 */
object Json {
    fun ler(texto: String): Any? {
        val leitor = Leitor(texto)
        val valor = leitor.valor()
        leitor.espacos()
        require(leitor.i == texto.length) { "sobrou texto depois do JSON" }
        return valor
    }

    private class Leitor(val s: String) {
        var i = 0

        fun espacos() {
            while (i < s.length && s[i].isWhitespace()) i++
        }

        fun valor(): Any? {
            espacos()
            require(i < s.length) { "o JSON acabou no meio" }
            return when (s[i]) {
                '{' -> objeto()
                '[' -> lista()
                '"' -> texto()
                't' -> palavra("true", true)
                'f' -> palavra("false", false)
                'n' -> palavra("null", null)
                else -> numero()
            }
        }

        private fun objeto(): Map<String, Any?> {
            val mapa = LinkedHashMap<String, Any?>()
            i++
            espacos()
            if (proximo('}')) return mapa
            while (true) {
                espacos()
                require(i < s.length && s[i] == '"') { "esperava um nome na posição $i" }
                val chave = texto()
                espacos()
                require(proximo(':')) { "esperava ':' na posição $i" }
                mapa[chave] = valor()
                espacos()
                if (proximo('}')) return mapa
                require(proximo(',')) { "esperava ',' ou '}' na posição $i" }
            }
        }

        private fun lista(): List<Any?> {
            val itens = ArrayList<Any?>()
            i++
            espacos()
            if (proximo(']')) return itens
            while (true) {
                itens += valor()
                espacos()
                if (proximo(']')) return itens
                require(proximo(',')) { "esperava ',' ou ']' na posição $i" }
            }
        }

        private fun texto(): String {
            val saida = StringBuilder()
            i++
            while (true) {
                require(i < s.length) { "texto sem fim" }
                val c = s[i++]
                when (c) {
                    '"' -> return saida.toString()
                    '\\' -> {
                        require(i < s.length) { "texto sem fim" }
                        when (val e = s[i++]) {
                            'n' -> saida.append('\n')
                            't' -> saida.append('\t')
                            'r' -> saida.append('\r')
                            'b' -> saida.append('\b')
                            'f' -> saida.append('\u000C')
                            'u' -> {
                                require(i + 4 <= s.length) { "código incompleto" }
                                saida.append(s.substring(i, i + 4).toInt(16).toChar())
                                i += 4
                            }
                            else -> saida.append(e)
                        }
                    }
                    else -> saida.append(c)
                }
            }
        }

        private fun numero(): Double {
            val inicio = i
            while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
            return s.substring(inicio, i).toDoubleOrNull()
                ?: throw IllegalArgumentException("número inválido na posição $inicio")
        }

        private fun palavra(p: String, valor: Any?): Any? {
            require(s.startsWith(p, i)) { "valor inválido na posição $i" }
            i += p.length
            return valor
        }

        private fun proximo(c: Char): Boolean {
            if (i < s.length && s[i] == c) {
                i++
                return true
            }
            return false
        }
    }
}

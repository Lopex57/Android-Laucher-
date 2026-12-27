package com.lopex57.inicio

import android.os.Handler
import android.os.Looper
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Busca e guarda a previsão. Não roda em segundo plano: a tela inicial chama
 * [talvezBuscar] quando aparece e a cada minuto em que fica visível, e a busca
 * só acontece se a última tem mais de uma hora.
 */
class Clima(private val preferencias: Preferencias, private val aoMudar: () -> Unit) {
    private val fila = Executors.newSingleThreadExecutor()
    private val principal = Handler(Looper.getMainLooper())
    private var buscando = false
    private var pedidoDeCidades = 0

    /** A resposta guardada já lida, para não ler o texto a cada minuto. */
    private var lida: Previsao? = null
    private var textoLido: String? = null

    val cidade: Cidade? get() = preferencias.cidade

    fun quadro(agora: Long = System.currentTimeMillis()): Quadro? {
        val texto = preferencias.previsao ?: return null
        if (texto != textoLido) {
            lida = runCatching { lerPrevisao(texto) }.getOrNull()
            textoLido = texto
        }
        val buscadaEm = preferencias.previsaoBuscadaEm ?: return null
        return resumir(lida, buscadaEm, agora, Locale.getDefault())
    }

    fun talvezBuscar() {
        val cidade = preferencias.cidade ?: return
        val agora = System.currentTimeMillis()
        if (buscando || !deveBuscar(agora, preferencias.previsaoBuscadaEm, preferencias.previsaoTentadaEm)) return
        buscando = true
        preferencias.previsaoTentadaEm = agora
        fila.execute {
            // Só guarda o que dá para ler.
            val texto = runCatching { baixar(enderecoDaPrevisao(cidade)).also { lerPrevisao(it) } }.getOrNull()
            principal.post {
                buscando = false
                // A cidade pode ter mudado durante a busca.
                if (texto != null && preferencias.cidade == cidade) {
                    preferencias.previsao = texto
                    preferencias.previsaoBuscadaEm = System.currentTimeMillis()
                    aoMudar()
                }
                if (preferencias.cidade != cidade) talvezBuscar()
            }
        }
    }

    fun escolher(nova: Cidade) {
        preferencias.cidade = nova
        preferencias.previsao = null
        preferencias.previsaoBuscadaEm = null
        preferencias.previsaoTentadaEm = null
        aoMudar()
        talvezBuscar()
    }

    /** Responde nulo se não houve conexão. Respostas de buscas antigas são descartadas. */
    fun buscarCidades(nome: String, resposta: (List<Cidade>?) -> Unit) {
        val pedido = ++pedidoDeCidades
        fila.execute {
            val cidades = runCatching { lerCidades(baixar(enderecoDaBusca(nome))) }.getOrNull()
            principal.post { if (pedido == pedidoDeCidades) resposta(cidades) }
        }
    }

    fun esquecerBuscaDeCidades() {
        pedidoDeCidades++
    }

    fun encerrar() = fila.shutdownNow()

    private fun baixar(endereco: String): String {
        val conexao = URL(endereco).openConnection() as HttpURLConnection
        try {
            conexao.connectTimeout = 10_000
            conexao.readTimeout = 10_000
            conexao.setRequestProperty("Accept", "application/json")
            val resultado = conexao.responseCode
            if (resultado != 200) throw IOException("resposta $resultado")
            val saida = ByteArrayOutputStream()
            conexao.inputStream.use { entrada ->
                val pedaco = ByteArray(8192)
                while (true) {
                    val lidos = entrada.read(pedaco)
                    if (lidos < 0) break
                    saida.write(pedaco, 0, lidos)
                    if (saida.size() > LIMITE) throw IOException("resposta grande demais")
                }
            }
            return saida.toString("UTF-8")
        } finally {
            conexao.disconnect()
        }
    }

    private companion object {
        const val LIMITE = 512 * 1024
    }
}

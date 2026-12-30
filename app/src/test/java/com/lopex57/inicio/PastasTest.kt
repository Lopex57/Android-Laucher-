package com.lopex57.inicio

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** As regras das pastas: um aplicativo fica em um lugar só, e nada passa do limite. */
class PastasTest {
    private val fone = "com.fone/.Main#0"
    private val mensagem = "com.mensagem/.Main#0"
    private val camera = "com.camera/.Main#0"
    private val email = "com.email/.Main#0"
    private val nota = "com.nota/.Main#0"
    private val banco = "com.banco/.Main#0"
    private val foto = "com.foto/.Main#0"

    private val trabalho = Pasta("pasta:1", "Trabalho", listOf(email, nota))
    private val financas = Pasta("pasta:2", "Finanças", listOf(banco))
    private val cheio = Arrumacao(listOf(fone, mensagem, "pasta:1", "pasta:2", camera), listOf(trabalho, financas))
    private val folgado = Arrumacao(listOf(fone, "pasta:1", camera), listOf(trabalho))

    private fun apps(quantos: Int, de: String = "x") = (1..quantos).map { "com.$de$it/.Main#0" }

    private fun conferir(a: Arrumacao) {
        val soltos = a.itens.filter { a.pasta(it) == null }
        val guardados = a.pastas.flatMap { it.apps }
        assertEquals("aplicativo em dois lugares", (soltos + guardados).toSet().size, soltos.size + guardados.size)
        assertEquals("item repetido", a.itens.toSet().size, a.itens.size)
        assertTrue("início cheio demais", a.itens.size <= Arrumacao.MAXIMO)
        assertTrue("pasta cheia demais", a.pastas.all { it.apps.size <= Pasta.MAXIMO })
        val noInicio = a.itens.filter { it.startsWith("pasta:") }
        assertEquals("as pastas do início vêm primeiro, na ordem dele", noInicio, a.pastas.map { it.codigo }.take(noInicio.size))
        assertEquals("código repetido", a.pastas.map { it.codigo }.toSet().size, a.pastas.size)
        val lida = Arrumacao.ler(a.guardarItens(), a.guardarPastas())!!
        assertEquals("guardou diferente", descrever(a), descrever(lida))
    }

    private fun descrever(a: Arrumacao) = a.itens.toString() + a.pastas.map { it.codigo + it.nome + it.apps }

    // ---------- Guardar e ler ----------

    @Test fun osFavoritosDasVersoesAnterioresContinuamNoLugar() {
        val a = Arrumacao.ler("$fone\n$mensagem\n$camera", null)!!
        assertEquals(listOf(fone, mensagem, camera), a.itens)
        assertTrue(a.pastas.isEmpty())
    }

    @Test fun nuncaDefinidoEDiferenteDeVazio() {
        assertNull(Arrumacao.ler(null, null))
        assertTrue(Arrumacao.ler("", null)!!.itens.isEmpty())
    }

    @Test fun guardaELeIgual() {
        conferir(cheio)
        conferir(folgado)
        conferir(Arrumacao(listOf("pasta:7"), listOf(Pasta("pasta:7", "Família é tudo", emptyList()))))
    }

    @Test fun oQueEstiverEstragadoEIgnorado() {
        val a = Arrumacao.ler(
            "$fone\npasta:1\npasta:9\n$fone\n$email\n\n$camera",
            "pasta:1\tTrabalho\t$email\t$nota\t$email\npasta:3\tSem lugar\t$banco\nlixo\n\npasta:1\tRepetida\t$foto"
        )!!
        conferir(a)
        assertEquals("a que não está no início continua na lista", listOf("Trabalho", "Sem lugar"), a.pastas.map { it.nome })
        assertEquals(listOf(fone, "pasta:1", email, camera), a.itens)
        assertEquals("fica onde apareceu primeiro, solto", listOf(nota), a.pastas[0].apps)
    }

    // ---------- Pôr e tirar ----------

    @Test fun porNaPastaTiraDoInicioEVaiParaOFim() {
        val a = cheio.porNaPasta(camera, "pasta:1")!!
        conferir(a)
        assertEquals(listOf(fone, mensagem, "pasta:1", "pasta:2"), a.itens)
        assertEquals(listOf(email, nota, camera), a.pasta("pasta:1")!!.apps)
    }

    @Test fun porEmOutraPastaTiraDaPrimeira() {
        val a = cheio.porNaPasta(email, "pasta:2")!!
        conferir(a)
        assertEquals(listOf(nota), a.pasta("pasta:1")!!.apps)
        assertEquals(listOf(banco, email), a.pasta("pasta:2")!!.apps)
    }

    @Test fun naPastaCheiaNaoCabeMais() {
        val lotada = Arrumacao(listOf("pasta:1", camera), listOf(Pasta("pasta:1", "Lotada", apps(8))))
        assertNull(lotada.porNaPasta(camera, "pasta:1"))
        assertNull("pasta que não existe", cheio.porNaPasta(camera, "pasta:9"))
    }

    @Test fun tirarDaPastaVoltaParaOInicioSeCouber() {
        val a = folgado.tirarDaPasta(email, paraOInicio = true)
        conferir(a)
        assertEquals(listOf(fone, "pasta:1", camera, email), a.itens)
        val b = cheio.tirarDaPasta(email, paraOInicio = true)
        conferir(b)
        assertEquals(cheio.itens, b.itens)
        assertNull(b.pastaDe(email))
    }

    @Test fun porNoInicioTiraDaPasta() {
        val a = folgado.porNoInicio(email)!!
        conferir(a)
        assertEquals(listOf(fone, "pasta:1", camera, email), a.itens)
        assertEquals(listOf(nota), a.pasta("pasta:1")!!.apps)
        assertNull("sem lugar", cheio.porNoInicio(foto))
        assertEquals("já estava lá", cheio.itens, cheio.porNoInicio(camera)!!.itens)
    }

    @Test fun tirarDoInicioNaoMexeNasPastas() {
        val a = cheio.tirarDoInicio(camera)
        conferir(a)
        assertEquals(listOf(fone, mensagem, "pasta:1", "pasta:2"), a.itens)
        assertEquals(2, a.pastas.size)
    }

    // ---------- Criar, editar e desfazer ----------

    @Test fun aPastaNovaFicaNoLugarDoAplicativo() {
        val a = cheio.criar("Lazer", listOf(mensagem, camera, foto), mensagem)
        conferir(a)
        assertEquals(listOf(fone, "pasta:3", "pasta:1", "pasta:2"), a.itens)
        assertEquals(listOf(mensagem, camera, foto), a.pasta("pasta:3")!!.apps)
        val b = cheio.criar("Lazer", listOf(fone, camera), camera)
        conferir(b)
        assertEquals(listOf(mensagem, "pasta:1", "pasta:2", "pasta:3"), b.itens)
        val c = cheio.criar("Conversas", listOf(mensagem, fone), mensagem)
        conferir(c)
        assertEquals("quem saiu de cima não desloca a pasta", listOf("pasta:3", "pasta:1", "pasta:2", camera), c.itens)
    }

    @Test fun aPastaCriadaNaListaFicaSoNaLista() {
        val a = folgado.criar("Fotos", listOf(foto), foto)
        conferir(a)
        assertEquals("o início não muda", folgado.itens, a.itens)
        assertEquals(listOf("Trabalho", "Fotos"), a.pastas.map { it.nome })
        val b = cheio.criar("Fotos", listOf(foto), null)
        conferir(b)
        assertEquals("o início cheio não impede", cheio.itens, b.itens)
        assertEquals(3, b.pastas.size)
    }

    @Test fun semLugarNoInicioAPastaVaiParaALista() {
        val a = cheio.criar("Fotos", listOf(foto), camera)
        conferir(a)
        assertEquals("a câmera foi desmarcada e continua onde estava", cheio.itens, a.itens)
        assertEquals(listOf(foto), a.pasta("pasta:3")!!.apps)
    }

    @Test fun aPastaEntraESaiDoInicioSemPerderNada() {
        val fora = folgado.tirarDoInicio("pasta:1")
        conferir(fora)
        assertEquals(listOf(fone, camera), fora.itens)
        assertEquals(listOf(email, nota), fora.pasta("pasta:1")!!.apps)
        val volta = fora.porNoInicio("pasta:1")!!
        conferir(volta)
        assertEquals(listOf(fone, camera, "pasta:1"), volta.itens)
        assertNull("início cheio", cheio.tirarDoInicio(camera).porNoInicio(foto)!!.let { it.criar("X", listOf(banco), null).porNoInicio("pasta:3") })
    }

    @Test fun naListaPrimeiroAsPastasEDepoisQuemEstaSolto() {
        val a = cheio.criar("álbum", listOf(foto), null)
        assertEquals("em ordem alfabética, sem ligar para acento", listOf("álbum", "Finanças", "Trabalho"), a.porNome.map { it.nome })
        val todos = listOf(banco, camera, email, fone, foto, mensagem, nota)
        assertEquals("quem está no início continua na lista", listOf(camera, fone, mensagem), a.soltos(todos))
        assertEquals(todos, a.desfazer("pasta:1").desfazer("pasta:2").desfazer("pasta:3").soltos(todos))
    }

    @Test fun tirarPelaListaNaoPoeNoInicio() {
        val a = folgado.tirarDaPasta(email, paraOInicio = false)
        conferir(a)
        assertEquals(folgado.itens, a.itens)
        assertNull(a.pastaDe(email))
    }

    @Test fun seOAplicativoFoiDesmarcadoEleContinuaNoInicio() {
        val a = folgado.criar("Bancos", listOf(banco), camera)
        conferir(a)
        assertEquals(listOf(fone, "pasta:1", "pasta:2", camera), a.itens)
    }

    @Test fun criarComAplicativosDeOutraPasta() {
        val a = folgado.criar("Escrita", listOf(camera, nota), camera)
        conferir(a)
        assertEquals(listOf(email), a.pasta("pasta:1")!!.apps)
        assertEquals(listOf(camera, nota), a.pasta("pasta:2")!!.apps)
    }

    @Test fun editarTrocaNomeEAplicativos() {
        val a = cheio.editar("pasta:1", "Escritório", listOf(nota, camera, banco))
        conferir(a)
        assertEquals("Escritório", a.pasta("pasta:1")!!.nome)
        assertEquals(listOf(nota, camera, banco), a.pasta("pasta:1")!!.apps)
        assertEquals(listOf(fone, mensagem, "pasta:1", "pasta:2"), a.itens)
        assertTrue(a.pasta("pasta:2")!!.apps.isEmpty())
        assertNull("o que saiu fica só na lista", a.pastaDe(email))
    }

    @Test fun desfazerNaoEspalhaOsAplicativos() {
        val a = cheio.desfazer("pasta:1")
        conferir(a)
        assertEquals(listOf(fone, mensagem, "pasta:2", camera), a.itens)
        assertNull(a.pastaDe(email))
    }

    @Test fun voltarAtrasEUsarAArrumacaoDeAntes() {
        val antes = descrever(cheio)
        cheio.desfazer("pasta:1"); cheio.porNaPasta(camera, "pasta:2"); cheio.editar("pasta:2", "X", listOf(camera))
        cheio.criar("Y", listOf(camera, email), camera); cheio.tirarDoInicio("pasta:1"); cheio.tirarDaPasta(email, true); cheio.so(setOf(fone))
        assertEquals("nenhuma operação muda a arrumação antiga", antes, descrever(cheio))
    }

    @Test fun osDesinstaladosNaoOcupamLugar() {
        val a = cheio.so(setOf(fone, camera, nota))
        conferir(a)
        assertEquals(listOf(fone, "pasta:1", "pasta:2", camera), a.itens)
        assertEquals(listOf(nota), a.pasta("pasta:1")!!.apps)
        assertTrue("a pasta fica, mesmo vazia", a.pasta("pasta:2")!!.apps.isEmpty())
    }

    @Test fun osAplicativosDoInicioEDasPastas() {
        assertEquals(listOf(fone, mensagem, camera, email, nota, banco), cheio.apps)
        val a = cheio.criar("Lazer", listOf(fone), fone)
        assertEquals("a ordem é a do início", listOf("Lazer", "Trabalho", "Finanças"), a.pastas.map { it.nome })
    }

    // ---------- Nome ----------

    @Test fun oNomeSaiLimpo() {
        fun nome(texto: String) = folgado.criar(texto, listOf(foto), foto).pasta("pasta:2")!!.nome
        assertEquals("Lazer", nome("  Lazer "))
        assertEquals("sem quebra de linha nem tabulação", "A B C", nome("A\tB\n C"))
        assertEquals("não corta um emoji ao meio", "Fotos da viagem 2026", nome("Fotos da viagem 2026\uD83C\uDF34"))
        assertEquals("Fotos da viagem 202", nome("Fotos da viagem 202\uD83C\uDF34"))
        assertEquals(20, nome("Um nome comprido demais para uma pasta").length)
        assertEquals("Pasta", nome("   "))
    }

    @Test fun semNomeCadaPastaGanhaUmNumero() {
        val a = Arrumacao(emptyList(), emptyList()).criar("", listOf(foto), null).criar("", listOf(nota), null).criar("", listOf(banco), null)
        conferir(a)
        assertEquals(listOf("Pasta", "Pasta 2", "Pasta 3"), a.pastas.map { it.nome })
        assertEquals("editar sem mudar o nome não troca o número", "Pasta 2", a.editar("pasta:2", "Pasta 2", listOf(nota)).pasta("pasta:2")!!.nome)
        assertEquals("apagar o nome na edição", "Pasta 2", a.editar("pasta:2", "", listOf(nota)).pasta("pasta:2")!!.nome)
    }

    @Test fun oCodigoNaoSeRepete() {
        val a = cheio.desfazer("pasta:1").criar("Nova", listOf(foto), foto)
        conferir(a)
        assertNotEquals("pasta:2", a.pastas.last().codigo)
        assertEquals(2, a.pastas.map { it.codigo }.toSet().size)
    }

    // ---------- Qualquer sequência ----------

    @Test fun nenhumaSequenciaDeixaUmAplicativoEmDoisLugares() {
        val todos = apps(20)
        repeat(300) { rodada ->
            val sorte = Random(rodada)
            var a = Arrumacao(todos.take(sorte.nextInt(6)), emptyList())
            repeat(60) {
                val app = todos.random(sorte)
                val pasta = a.pastas.randomOrNull(sorte)?.codigo
                val varios = todos.shuffled(sorte).take(1 + sorte.nextInt(8))
                a = when (sorte.nextInt(8)) {
                    0 -> a.criar("P$it", varios, app)
                    1 -> if (pasta != null) a.porNaPasta(app, pasta) ?: a else a
                    2 -> a.tirarDaPasta(app, sorte.nextBoolean())
                    3 -> a.porNoInicio(pasta?.takeIf { sorte.nextBoolean() } ?: app) ?: a
                    4 -> a.tirarDoInicio(pasta?.takeIf { sorte.nextBoolean() } ?: app)
                    5 -> if (pasta != null) a.editar(pasta, "E$it", varios) else a
                    6 -> if (pasta != null && sorte.nextInt(3) == 0) a.desfazer(pasta) else a
                    else -> if (sorte.nextInt(6) == 0) a.so(todos.shuffled(sorte).take(15).toSet()) else a
                }
                conferir(a)
            }
        }
    }

    // ---------- Contas das telas ----------

    @Test fun oPainelApareceAcimaOuAbaixoSemSairDaTela() {
        assertEquals("acima da linha", 516, lugarDoMenu(topo = 600, linha = 64, menu = 84, tela = 900, folga = 0).y)
        assertEquals("encostado no topo", 0, lugarDoMenu(84, 64, 84, 900, 0).y)
        assertEquals("sem espaço em cima, vai para baixo", 124, lugarDoMenu(60, 64, 84, 900, 0).y)
        assertEquals("abaixo ainda cabe", 438, lugarDoMenu(380, 58, 400, 900, 0).y)
        assertEquals("painel alto no meio da tela não passa do fim", 400, lugarDoMenu(480, 58, 500, 900, 0).y)
        assertEquals("maior que a tela, começa no topo", 0, lugarDoMenu(100, 58, 1000, 900, 0).y)
    }

    @Test fun aPastaCabeEmTelasMenores() {
        assertEquals("no celular do dono a linha é a normal", 64, alturaDaLinha(telaEmDp = 981, linhas = 9))
        assertEquals(64, alturaDaLinha(800, 5))
        assertEquals(57, alturaDaLinha(800, 9))
        assertEquals("nunca menor do que dá para tocar", 40, alturaDaLinha(560, 9))
        assertEquals(64, alturaDaLinha(560, 0))
        assertEquals("em 640 dp, os próximos dias abrem com pelo menos um", 48, alturaDaLinha(640 - UM_DIA, 5))
    }

    // ---------- Ordem ----------

    @Test
    fun `mudar a ordem leva os itens e mantem as pastas`() {
        val pastas = listOf(Pasta("pasta:1", "Um", listOf("x")), Pasta("pasta:2", "Dois", listOf("y")))
        val antes = Arrumacao(listOf("a", "pasta:1", "b", "pasta:2"), pastas)
        val nova = antes.ordenar(listOf("pasta:2", "a", "b", "pasta:1"))
        assertEquals(listOf("pasta:2", "a", "b", "pasta:1"), nova.itens)
        assertEquals(listOf("Dois", "Um"), nova.pastas.map { it.nome })
        assertEquals(listOf("y"), nova.pastas.first().apps)
    }

    @Test
    fun `uma ordem incompleta ou estranha nao perde nem inventa itens`() {
        val antes = Arrumacao(listOf("a", "b", "c"), emptyList())
        assertEquals(listOf("c", "a", "b"), antes.ordenar(listOf("c", "z", "c")).itens)
    }
}

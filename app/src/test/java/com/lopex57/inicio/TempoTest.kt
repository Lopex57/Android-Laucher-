package com.lopex57.inicio

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A previsão do tempo, sem internet e sem celular: só a leitura e as regras. */
class TempoTest {
    private val minuto = 60_000L
    private val hora = 60 * minuto

    /** Resposta no formato do Open-Meteo, para Londrina (UTC-3). */
    private val resposta = """
        {"latitude":-23.3,"longitude":-51.16,"generationtime_ms":0.05,"utc_offset_seconds":-10800,
         "timezone":"America/Sao_Paulo","timezone_abbreviation":"GMT-3","elevation":585.0,
         "current_units":{"time":"iso8601","interval":"seconds","temperature_2m":"°C","weather_code":"wmo code"},
         "current":{"time":"2026-12-27T10:00","interval":900,"temperature_2m":24.4,"weather_code":2},
         "daily_units":{"time":"iso8601","weather_code":"wmo code"},
         "daily":{"time":["2026-12-27","2026-12-28","2026-12-29","2026-12-30","2026-12-31","2027-01-01","2027-01-02"],
          "weather_code":[2,3,61,95,1,0,null],
          "temperature_2m_max":[29.2,27.0,24.4,23.1,26.0,28.0,null],
          "temperature_2m_min":[18.4,19.0,17.6,17.0,16.5,18.0,null],
          "sunrise":["2026-12-27T05:34","2026-12-28T05:35","2026-12-29T05:35","2026-12-30T05:36","2026-12-31T05:36","2027-01-01T05:37","2027-01-02T05:38"],
          "sunset":["2026-12-27T19:12","2026-12-28T19:12","2026-12-29T19:13","2026-12-30T19:13","2026-12-31T19:13","2027-01-01T19:14","2027-01-02T19:14"]}}
    """.trimIndent()

    /** Momento em UTC que corresponde a uma hora de Londrina, em 27/12/2026. */
    private fun emLondrina(h: Int, m: Int = 0, dia: Int = 27): Long =
        java.time.LocalDateTime.of(2026, 12, dia, h, m).toEpochSecond(java.time.ZoneOffset.ofHours(-3)) * 1000

    private val portugues = Locale("pt", "BR")

    // ---------- JSON ----------

    @Test fun leTextosNumerosListasEVazios() {
        val lido = Json.ler("""{"a":[1,-2.5,3e2,true,false,null],"b":{"c":"São \"x\" \u00e9\n"}}""") as Map<*, *>
        assertEquals(listOf(1.0, -2.5, 300.0, true, false, null), lido["a"])
        assertEquals("São \"x\" é\n", (lido["b"] as Map<*, *>)["c"])
    }

    @Test(expected = IllegalArgumentException::class)
    fun recusaJsonQuebrado() {
        Json.ler("""{"a":[1,2""")
    }

    // ---------- Código do tempo ----------

    @Test fun cadaCodigoViraUmCeu() {
        assertEquals(Ceu.LIMPO, Ceu.doCodigo(0))
        assertEquals(Ceu.LIMPO, Ceu.doCodigo(1))
        assertEquals(Ceu.POUCAS_NUVENS, Ceu.doCodigo(2))
        assertEquals(Ceu.NUBLADO, Ceu.doCodigo(3))
        assertEquals(Ceu.NEBLINA, Ceu.doCodigo(45))
        assertEquals(Ceu.GAROA, Ceu.doCodigo(53))
        assertEquals(Ceu.CHUVA, Ceu.doCodigo(63))
        assertEquals(Ceu.CHUVA, Ceu.doCodigo(81))
        assertEquals(Ceu.NEVE, Ceu.doCodigo(73))
        assertEquals(Ceu.RAIO, Ceu.doCodigo(95))
        assertEquals(Ceu.NUBLADO, Ceu.doCodigo(42))
    }

    // ---------- Cor do sol e noite ----------

    @Test fun oSolMudaDeCorAoLongoDoDia() {
        val nascer = 5 * 60 + 34
        val por = 19 * 60 + 12
        assertEquals(Luz.NOITE, luz(5 * 60, nascer, por))
        assertEquals(Luz.MANHA, luz(5 * 60 + 34, nascer, por))
        assertEquals(Luz.MANHA, luz(10 * 60 + 59, nascer, por))
        assertEquals(Luz.DIA, luz(11 * 60, nascer, por))
        assertEquals(Luz.DIA, luz(15 * 60 + 59, nascer, por))
        assertEquals(Luz.TARDE, luz(16 * 60, nascer, por))
        assertEquals(Luz.TARDE, luz(19 * 60 + 11, nascer, por))
        assertEquals(Luz.NOITE, luz(19 * 60 + 12, nascer, por))
    }

    @Test fun cadaCeuTemSeuDesenho() {
        assertEquals(Figura.SOL_MANHA, figura(Ceu.LIMPO, Luz.MANHA))
        assertEquals(Figura.SOL_TARDE, figura(Ceu.LIMPO, Luz.TARDE))
        assertEquals(Figura.SOLNUVEM_DIA, figura(Ceu.POUCAS_NUVENS, Luz.DIA))
        assertEquals(Figura.LUA, figura(Ceu.LIMPO, Luz.NOITE))
        assertEquals(Figura.LUANUVEM, figura(Ceu.POUCAS_NUVENS, Luz.NOITE))
        assertEquals(Figura.CHUVA, figura(Ceu.CHUVA, Luz.NOITE))
        assertEquals(Figura.NUBLADO, figura(Ceu.NUBLADO, Luz.MANHA))
    }

    // ---------- Leitura da previsão ----------

    @Test fun leAPrevisao() {
        val previsao = lerPrevisao(resposta)
        assertEquals(24.4, previsao.temperatura!!, 0.001)
        assertEquals(Ceu.POUCAS_NUVENS, previsao.ceuAgora)
        assertEquals(-10800, previsao.deslocamento)
        assertEquals(7, previsao.dias.size)
        assertEquals("2026-12-29", previsao.dias[2].data)
        assertEquals(Ceu.CHUVA, previsao.dias[2].ceu)
        assertEquals(24.4, previsao.dias[2].maxima!!, 0.001)
        assertEquals(5 * 60 + 35, previsao.dias[2].nascer)
        assertNull(previsao.dias[6].ceu)
    }

    @Test(expected = IllegalArgumentException::class)
    fun recusaRespostaSemDias() {
        lerPrevisao("""{"utc_offset_seconds":0,"current":{"temperature_2m":3}}""")
    }

    // ---------- O que a tela mostra ----------

    @Test fun mostraAgoraHojeEOsProximosCincoDias() {
        val quadro = resumir(lerPrevisao(resposta), buscadaEm = emLondrina(10), agora = emLondrina(10, 12), idioma = portugues)!!
        assertEquals(24, quadro.agora)
        assertEquals(Figura.SOLNUVEM_MANHA, quadro.figura)
        assertEquals(Ceu.POUCAS_NUVENS, quadro.ceu)
        assertEquals(29, quadro.maxima)
        assertEquals(18, quadro.minima)
        assertEquals(listOf("Segunda", "Terça", "Quarta", "Quinta", "Sexta"), quadro.proximos.map { it.nome })
        assertEquals(listOf(Figura.NUBLADO, Figura.CHUVA, Figura.RAIO, Figura.SOL_DIA, Figura.SOL_DIA), quadro.proximos.map { it.figura })
        assertEquals(24, quadro.proximos[1].maxima)
        assertEquals(18, quadro.proximos[1].minima)
    }

    @Test fun aNoiteMostraALua() {
        val quadro = resumir(lerPrevisao(resposta), emLondrina(21), emLondrina(21, 30), portugues)!!
        assertEquals(Figura.LUANUVEM, quadro.figura)
    }

    @Test fun usaOHorarioDaCidadeENaoODoCelular() {
        // 22h em UTC de 27/12 são 19h em Londrina: ainda antes do pôr do sol.
        val agora = java.time.LocalDateTime.of(2026, 12, 27, 22, 0).toEpochSecond(java.time.ZoneOffset.UTC) * 1000
        val quadro = resumir(lerPrevisao(resposta), agora, agora, portugues)!!
        assertEquals(Figura.SOLNUVEM_TARDE, quadro.figura)
    }

    @Test fun noDiaSeguinteAndaUmDia() {
        val quadro = resumir(lerPrevisao(resposta), emLondrina(10), emLondrina(9, dia = 28), portugues)!!
        assertEquals(27, quadro.maxima)
        assertEquals("Terça", quadro.proximos.first().nome)
        // O último dia não tem dados, então ficam só quatro.
        assertEquals(4, quadro.proximos.size)
    }

    @Test fun previsaoAntigaNaoMostraATemperaturaDeAgora() {
        val quadro = resumir(lerPrevisao(resposta), emLondrina(7), emLondrina(10, 1), portugues)!!
        assertNull(quadro.agora)
        assertEquals(29, quadro.maxima)
    }

    @Test fun previsaoDeOutraSemanaNaoServe() {
        val agora = java.time.LocalDateTime.of(2027, 1, 20, 12, 0).toEpochSecond(java.time.ZoneOffset.ofHours(-3)) * 1000
        assertNull(resumir(lerPrevisao(resposta), emLondrina(10), agora, portugues))
    }

    @Test fun contaOsDiasComoOJava() {
        for (texto in listOf("1970-01-01", "1969-12-31", "2000-02-29", "2026-12-27", "2027-01-01", "2100-03-01")) {
            assertEquals(texto, java.time.LocalDate.parse(texto).toEpochDay(), diasDesde1970(texto))
        }
        assertNull(diasDesde1970("2026-13-01"))
        assertNull(diasDesde1970("ontem"))
    }

    @Test fun arredondaSemMenosZero() {
        assertEquals(0, grau(-0.4))
        assertEquals(-1, grau(-0.6))
        assertEquals(25, grau(24.5))
    }

    // ---------- Quando buscar ----------

    @Test fun buscaUmaVezPorHora() {
        val agora = 10 * hora
        assertTrue(deveBuscar(agora, buscadaEm = null, tentouEm = null))
        assertFalse(deveBuscar(agora, buscadaEm = agora - 59 * minuto, tentouEm = agora - 59 * minuto))
        assertTrue(deveBuscar(agora, buscadaEm = agora - 60 * minuto, tentouEm = agora - 60 * minuto))
    }

    @Test fun depoisDeFalharEsperaDezMinutos() {
        val agora = 10 * hora
        assertFalse(deveBuscar(agora, buscadaEm = null, tentouEm = agora - 9 * minuto))
        assertTrue(deveBuscar(agora, buscadaEm = null, tentouEm = agora - 10 * minuto))
    }

    @Test fun relogioQueVoltouNaoTravaABusca() {
        val agora = 10 * hora
        assertTrue(deveBuscar(agora, buscadaEm = agora + 5 * hora, tentouEm = agora + 5 * hora))
    }

    // ---------- Cidades ----------

    @Test fun leAsCidades() {
        val cidades = lerCidades(
            """{"results":[
              {"id":1,"name":"Londrina","latitude":-23.31028,"longitude":-51.16278,"country":"Brasil","admin1":"Paraná"},
              {"id":2,"name":"Lisboa","latitude":38.71667,"longitude":-9.13333,"country":"Portugal","admin1":"Lisboa"},
              {"id":3,"name":"Mônaco","latitude":43.73,"longitude":7.42,"country":"Mônaco"}
            ],"generationtime_ms":0.1}"""
        )
        assertEquals(listOf("Londrina", "Lisboa", "Mônaco"), cidades.map { it.nome })
        assertEquals("Paraná, Brasil", cidades[0].regiao)
        assertEquals("Lisboa, Portugal", cidades[1].regiao)
        assertEquals("Mônaco", cidades[2].regiao)
        assertEquals(-51.16278, cidades[0].longitude, 1e-9)
    }

    @Test fun semResultadosDevolveListaVazia() {
        assertTrue(lerCidades("""{"generationtime_ms":0.1}""").isEmpty())
    }

    @Test fun guardaEDevolveACidade() {
        val cidade = Cidade("São José dos Campos", "São Paulo, Brasil", -23.17944, -45.88694)
        val volta = Cidade.ler(cidade.guardar())
        assertNotNull(volta)
        assertEquals(cidade, volta)
        assertNull(Cidade.ler("lixo"))
        assertNull(Cidade.ler(null))
    }

    @Test fun enderecosUsamPontoEOsDadosCertos() {
        Locale.setDefault(Locale("pt", "BR"))
        val cidade = Cidade("Londrina", "Paraná, Brasil", -23.31028, -51.16278)
        val previsao = enderecoDaPrevisao(cidade)
        assertTrue(previsao, previsao.startsWith("https://api.open-meteo.com/v1/forecast?latitude=-23.3103&longitude=-51.1628&"))
        assertTrue(previsao.contains("timezone=auto"))
        assertEquals(
            "https://geocoding-api.open-meteo.com/v1/search?name=S%C3%A3o+Jos%C3%A9&count=8&language=pt&format=json",
            enderecoDaBusca("São José")
        )
    }
}

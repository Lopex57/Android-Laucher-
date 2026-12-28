package com.lopex57.inicio

import java.net.URLEncoder
import java.text.DateFormatSymbols
import java.util.Locale
import kotlin.math.floor

// A previsão do tempo sem nada do Android, para poder ser testada no computador.
// Os dados vêm do Open-Meteo: https://open-meteo.com

/** O céu, a partir do código do tempo da Organização Meteorológica Mundial. */
enum class Ceu(val nome: String) {
    LIMPO("Sol"),
    POUCAS_NUVENS("Céu azul com nuvem"),
    NUBLADO("Nublado"),
    NEBLINA("Neblina"),
    GAROA("Garoa"),
    CHUVA("Chuva"),
    RAIO("Raios"),
    NEVE("Neve");

    /** Como o leitor de tela fala o céu, de dia ou de noite. */
    fun dito(luz: Luz): String = when {
        luz != Luz.NOITE -> nome
        this == LIMPO -> "Noite limpa"
        this == POUCAS_NUVENS -> "Noite com nuvem"
        else -> nome
    }

    companion object {
        fun doCodigo(codigo: Int): Ceu = when (codigo) {
            0, 1 -> LIMPO
            2 -> POUCAS_NUVENS
            3 -> NUBLADO
            45, 48 -> NEBLINA
            in 51..57 -> GAROA
            in 61..67, in 80..82 -> CHUVA
            in 71..77, 85, 86 -> NEVE
            in 95..99 -> RAIO
            else -> NUBLADO
        }
    }
}

/** A parte do dia, que decide a cor do sol e quando ele vira lua. */
enum class Luz { MANHA, DIA, TARDE, NOITE }

/** Os minutos são contados desde a meia-noite, no horário da cidade. */
fun luz(minuto: Int, nascer: Int, por: Int): Luz = when {
    minuto < nascer || minuto >= por -> Luz.NOITE
    minuto < 11 * 60 -> Luz.MANHA
    minuto < 16 * 60 -> Luz.DIA
    else -> Luz.TARDE
}

/** Cada desenho em res/drawable, com as suas cores. */
enum class Figura {
    SOL_MANHA, SOL_DIA, SOL_TARDE, SOLNUVEM_MANHA, SOLNUVEM_DIA, SOLNUVEM_TARDE,
    NUBLADO, NEBLINA, GAROA, CHUVA, RAIO, NEVE, LUA, LUANUVEM
}

fun figura(ceu: Ceu, luz: Luz): Figura = when (ceu) {
    Ceu.LIMPO -> when (luz) {
        Luz.MANHA -> Figura.SOL_MANHA
        Luz.DIA -> Figura.SOL_DIA
        Luz.TARDE -> Figura.SOL_TARDE
        Luz.NOITE -> Figura.LUA
    }
    Ceu.POUCAS_NUVENS -> when (luz) {
        Luz.MANHA -> Figura.SOLNUVEM_MANHA
        Luz.DIA -> Figura.SOLNUVEM_DIA
        Luz.TARDE -> Figura.SOLNUVEM_TARDE
        Luz.NOITE -> Figura.LUANUVEM
    }
    Ceu.NUBLADO -> Figura.NUBLADO
    Ceu.NEBLINA -> Figura.NEBLINA
    Ceu.GAROA -> Figura.GAROA
    Ceu.CHUVA -> Figura.CHUVA
    Ceu.RAIO -> Figura.RAIO
    Ceu.NEVE -> Figura.NEVE
}

// ---------- Leitura da resposta ----------

/** Um dia da previsão. Nascer e pôr do sol em minutos desde a meia-noite. */
class Dia(val data: String, val ceu: Ceu?, val maxima: Double?, val minima: Double?, val nascer: Int?, val por: Int?)

/** [deslocamento]: diferença da cidade para o UTC, em segundos. */
class Previsao(val temperatura: Double?, val ceuAgora: Ceu?, val deslocamento: Int, val dias: List<Dia>)

fun lerPrevisao(json: String): Previsao {
    val tudo = Json.ler(json) as? Map<*, *> ?: throw IllegalArgumentException("resposta sem objeto")
    val diario = tudo["daily"] as? Map<*, *> ?: throw IllegalArgumentException("resposta sem dias")
    val datas = (diario["time"] as? List<*>)?.map { it as? String }
        ?: throw IllegalArgumentException("resposta sem datas")
    fun numeros(nome: String): List<Double?> = (diario[nome] as? List<*>)?.map { it as? Double } ?: emptyList()
    fun minutos(nome: String): List<Int?> = (diario[nome] as? List<*>)?.map { minutoDoDia(it as? String) } ?: emptyList()
    val codigos = numeros("weather_code")
    val maximas = numeros("temperature_2m_max")
    val minimas = numeros("temperature_2m_min")
    val nasceres = minutos("sunrise")
    val pores = minutos("sunset")
    val dias = datas.mapIndexedNotNull { n, data ->
        data ?: return@mapIndexedNotNull null
        Dia(
            data,
            codigos.getOrNull(n)?.let { Ceu.doCodigo(it.toInt()) },
            maximas.getOrNull(n),
            minimas.getOrNull(n),
            nasceres.getOrNull(n),
            pores.getOrNull(n)
        )
    }
    val atual = tudo["current"] as? Map<*, *>
    return Previsao(
        temperatura = atual?.get("temperature_2m") as? Double,
        ceuAgora = (atual?.get("weather_code") as? Double)?.let { Ceu.doCodigo(it.toInt()) },
        deslocamento = (tudo["utc_offset_seconds"] as? Double)?.toInt() ?: 0,
        dias = dias
    )
}

/** "2026-12-27T05:34" vira 334. */
private fun minutoDoDia(texto: String?): Int? {
    val hora = texto?.substringAfter('T', "")?.split(':') ?: return null
    if (hora.size < 2) return null
    val h = hora[0].toIntOrNull() ?: return null
    val m = hora[1].toIntOrNull() ?: return null
    return h * 60 + m
}

// ---------- O que a tela mostra ----------

class Proximo(val nome: String, val figura: Figura, val ceu: Ceu, val maxima: Int, val minima: Int)

/** Tudo o que aparece ao lado do relógio e ao tocar nele. [agora] é nulo quando a busca é antiga. */
class Quadro(
    val agora: Int?,
    val figura: Figura,
    val ceu: Ceu,
    val luz: Luz,
    val maxima: Int,
    val minima: Int,
    val proximos: List<Proximo>
)

/** A temperatura de agora só aparece se a busca tem até três horas. */
private const val VALIDADE_DE_AGORA = 3 * 60 * 60_000L

/**
 * Monta o que a tela mostra no momento [agora]. Devolve nulo se a previsão
 * guardada não tem o dia de hoje da cidade.
 */
fun resumir(previsao: Previsao?, buscadaEm: Long, agora: Long, idioma: Locale): Quadro? {
    previsao ?: return null
    val segundos = agora.floorDiv(1000L) + previsao.deslocamento
    val diaLocal = segundos.floorDiv(86_400L)
    val minutoLocal = (segundos.mod(86_400L) / 60).toInt()
    val hoje = previsao.dias.indexOfFirst { diasDesde1970(it.data) == diaLocal }
    if (hoje < 0) return null
    val dia = previsao.dias[hoje]
    val maxima = dia.maxima ?: return null
    val minima = dia.minima ?: return null

    val recente = agora - buscadaEm in 0..VALIDADE_DE_AGORA
    val ceu = (if (recente) previsao.ceuAgora else null) ?: dia.ceu ?: return null
    val parte = luz(minutoLocal, dia.nascer ?: 6 * 60, dia.por ?: 18 * 60)
    val temperatura = if (recente) previsao.temperatura?.let { grau(it) } else null

    val proximos = previsao.dias.drop(hoje + 1).take(5).mapNotNull { d ->
        val c = d.ceu ?: return@mapNotNull null
        val max = d.maxima ?: return@mapNotNull null
        val min = d.minima ?: return@mapNotNull null
        Proximo(nomeDoDia(d.data, idioma) ?: return@mapNotNull null, figura(c, Luz.DIA), c, grau(max), grau(min))
    }
    return Quadro(temperatura, figura(ceu, parte), ceu, parte, grau(maxima), grau(minima), proximos)
}

/** Arredonda para o grau mais perto, sem "-0". */
fun grau(valor: Double): Int = floor(valor + 0.5).toInt()

/** "Segunda", "Terça"… sem o "-feira". */
private fun nomeDoDia(data: String, idioma: Locale): String? {
    val dias = diasDesde1970(data) ?: return null
    // 1º de janeiro de 1970 foi uma quinta. Nos nomes do Java, domingo é o 1.
    val domingoEhZero = (dias + 4).mod(7L).toInt()
    return DateFormatSymbols.getInstance(idioma).weekdays[domingoEhZero + 1]
        .substringBefore("-feira")
        .replaceFirstChar { it.titlecase(idioma) }
}

/**
 * "2026-12-27" vira o número de dias desde 1º de janeiro de 1970, pela conta
 * do calendário civil de Howard Hinnant. Feita à mão para valer em qualquer
 * versão do Android.
 */
internal fun diasDesde1970(data: String?): Long? {
    val partes = data?.split('-') ?: return null
    if (partes.size != 3) return null
    var ano = partes[0].toLongOrNull() ?: return null
    val mes = partes[1].toLongOrNull()?.takeIf { it in 1..12 } ?: return null
    val dia = partes[2].toLongOrNull()?.takeIf { it in 1..31 } ?: return null
    if (mes <= 2) ano--
    val era = ano.floorDiv(400L)
    val anoDaEra = ano - era * 400
    val diaDoAno = (153 * (if (mes > 2) mes - 3 else mes + 9) + 2) / 5 + dia - 1
    val diaDaEra = anoDaEra * 365 + anoDaEra / 4 - anoDaEra / 100 + diaDoAno
    return era * 146_097 + diaDaEra - 719_468
}

// ---------- Quando buscar ----------

private const val UMA_HORA = 60 * 60_000L
private const val DEZ_MINUTOS = 10 * 60_000L

/** Uma busca por hora no máximo e, depois de uma falha, dez minutos de espera. */
fun deveBuscar(agora: Long, buscadaEm: Long?, tentouEm: Long?): Boolean {
    val velha = buscadaEm == null || agora - buscadaEm !in 0 until UMA_HORA
    val podeTentar = tentouEm == null || agora - tentouEm !in 0 until DEZ_MINUTOS
    return velha && podeTentar
}

// ---------- Cidades ----------

/** A cidade escolhida. Só o nome dela e a posição vão para o Open-Meteo. */
data class Cidade(val nome: String, val regiao: String, val latitude: Double, val longitude: Double) {
    fun guardar(): String = listOf(nome, regiao, latitude.toString(), longitude.toString()).joinToString("\n")

    companion object {
        fun ler(texto: String?): Cidade? {
            val partes = texto?.split("\n") ?: return null
            if (partes.size != 4) return null
            val latitude = partes[2].toDoubleOrNull() ?: return null
            val longitude = partes[3].toDoubleOrNull() ?: return null
            return Cidade(partes[0], partes[1], latitude, longitude)
        }
    }
}

fun lerCidades(json: String): List<Cidade> {
    val tudo = Json.ler(json) as? Map<*, *> ?: throw IllegalArgumentException("resposta sem objeto")
    val resultados = tudo["results"] as? List<*> ?: return emptyList()
    return resultados.mapNotNull { item ->
        val c = item as? Map<*, *> ?: return@mapNotNull null
        val nome = c["name"] as? String ?: return@mapNotNull null
        val latitude = c["latitude"] as? Double ?: return@mapNotNull null
        val longitude = c["longitude"] as? Double ?: return@mapNotNull null
        val regiao = listOfNotNull(c["admin1"] as? String, c["country"] as? String)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
        Cidade(nome, regiao, latitude, longitude)
    }
}

fun enderecoDaPrevisao(cidade: Cidade): String =
    "https://api.open-meteo.com/v1/forecast" +
        "?latitude=" + String.format(Locale.US, "%.4f", cidade.latitude) +
        "&longitude=" + String.format(Locale.US, "%.4f", cidade.longitude) +
        "&current=temperature_2m,weather_code" +
        "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset" +
        "&timezone=auto&forecast_days=7"

fun enderecoDaBusca(nome: String): String =
    "https://geocoding-api.open-meteo.com/v1/search?name=" + URLEncoder.encode(nome.trim(), "UTF-8") +
        "&count=8&language=pt&format=json"

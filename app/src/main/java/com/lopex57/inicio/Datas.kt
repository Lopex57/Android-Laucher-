package com.lopex57.inicio

import java.time.LocalDate
import java.time.YearMonth

/** O tipo de uma data e o que aparece escrito ao lado dela. Em telas estreitas, vale o [curto]. */
enum class Tipo(val nome: String, val curto: String) {
    NACIONAL("Feriado nacional", "Nacional"),
    /** No lugar disto aparece o nome da cidade. */
    CIDADE("", ""),
    FACULTATIVO("Ponto facultativo", "Facultativo"),
    COMEMORATIVA("", "")
}

class Data(val dia: LocalDate, val nome: String, val tipo: Tipo) {
    val feriado: Boolean
        get() = tipo == Tipo.NACIONAL || tipo == Tipo.CIDADE
}

val MESES = listOf(
    "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
)

/** O domingo de Páscoa, pela regra de Meeus. Dele saem todas as datas que mudam de ano para ano. */
fun pascoa(ano: Int): LocalDate {
    val a = ano % 19
    val b = ano / 100
    val c = ano % 100
    val h = (19 * a + b - b / 4 - (b - (b + 8) / 25 + 1) / 3 + 15) % 30
    val l = (32 + 2 * (b % 4) + 2 * (c / 4) - h - c % 4) % 7
    val m = (a + 11 * h + 22 * l) / 451
    val dia = h + l - 7 * m + 114
    return LocalDate.of(ano, dia / 31, dia % 31 + 1)
}

/** As datas de um mês, em ordem. No mesmo dia, o feriado vem primeiro. */
fun datasDoMes(ano: Int, mes: Int, cidade: Cidade?): List<Data> =
    datasDoAno(ano, cidade).filter { it.dia.monthValue == mes }.sortedWith { a, b ->
        val dias = a.dia.compareTo(b.dia)
        if (dias != 0) dias else a.tipo.compareTo(b.tipo)
    }

/** Quantos dias vazios há antes do dia 1, com a semana começando na segunda. */
fun vaoDoMes(ano: Int, mes: Int): Int = LocalDate.of(ano, mes, 1).dayOfWeek.value - 1

fun semanasDoMes(ano: Int, mes: Int): Int = (vaoDoMes(ano, mes) + YearMonth.of(ano, mes).lengthOfMonth() + 6) / 7

private fun datasDoAno(ano: Int, cidade: Cidade?): List<Data> {
    val pascoa = pascoa(ano)
    fun em(dia: Int, mes: Int, nome: String, tipo: Tipo) = Data(LocalDate.of(ano, mes, dia), nome, tipo)
    fun daPascoa(dias: Long, nome: String, tipo: Tipo) = Data(pascoa.plusDays(dias), nome, tipo)
    fun segundoDomingo(mes: Int, nome: String) = em(14 - vaoDoMes(ano, mes), mes, nome, Tipo.COMEMORATIVA)

    val daCidade = if (cidade == null || cidade.nome != "Londrina" || !cidade.regiao.startsWith("Paraná")) emptyList()
    else listOf(
        // O Sagrado Coração de Jesus, na sexta-feira depois do Corpus Christi.
        daPascoa(68, "Padroeiro da cidade", Tipo.CIDADE),
        em(10, 12, "Aniversário da cidade", Tipo.CIDADE)
    )
    return daCidade + listOf(
        em(1, 1, "Ano-Novo", Tipo.NACIONAL),
        daPascoa(-48, "Carnaval", Tipo.FACULTATIVO),
        daPascoa(-47, "Carnaval", Tipo.FACULTATIVO),
        daPascoa(-46, "Quarta-feira de Cinzas", Tipo.FACULTATIVO),
        em(8, 3, "Dia da Mulher", Tipo.COMEMORATIVA),
        daPascoa(-2, "Sexta-feira Santa", Tipo.NACIONAL),
        daPascoa(0, "Páscoa", Tipo.COMEMORATIVA),
        em(21, 4, "Tiradentes", Tipo.NACIONAL),
        em(1, 5, "Dia do Trabalho", Tipo.NACIONAL),
        segundoDomingo(5, "Dia das Mães"),
        daPascoa(60, "Corpus Christi", Tipo.FACULTATIVO),
        em(12, 6, "Dia dos Namorados", Tipo.COMEMORATIVA),
        segundoDomingo(8, "Dia dos Pais"),
        em(7, 9, "Independência", Tipo.NACIONAL),
        em(12, 10, "Nossa Senhora Aparecida", Tipo.NACIONAL),
        em(12, 10, "Dia das Crianças", Tipo.COMEMORATIVA),
        em(15, 10, "Dia do Professor", Tipo.COMEMORATIVA),
        em(2, 11, "Finados", Tipo.NACIONAL),
        em(15, 11, "República", Tipo.NACIONAL),
        // Feriado em todo o país só a partir de 2024.
        em(20, 11, "Consciência Negra", if (ano >= 2024) Tipo.NACIONAL else Tipo.COMEMORATIVA),
        em(24, 12, "Véspera de Natal", Tipo.FACULTATIVO),
        em(25, 12, "Natal", Tipo.NACIONAL),
        em(31, 12, "Véspera de Ano-Novo", Tipo.FACULTATIVO)
    )
}

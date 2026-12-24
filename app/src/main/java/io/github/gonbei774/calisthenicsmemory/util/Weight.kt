package io.github.gonbei774.calisthenicsmemory.util

import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.util.Locale

private val WEIGHT_TEXT = Regex("""\d*([.,]\d{0,3})?""")

/**
 * Grams as the kilograms people read and type: "10", "12.5", "12,5" where the language writes a comma.
 * Exact, so saving an untouched field changes nothing. Western digits in every language.
 */
fun kgText(grams: Int, locale: Locale = Locale.getDefault()): String {
    val plain = BigDecimal(grams).movePointLeft(3).stripTrailingZeros().toPlainString()
    return if (DecimalFormatSymbols.getInstance(locale).decimalSeparator == ',') plain.replace('.', ',') else plain
}

/** A computed weight (an average, a sum) to one decimal, written as [kgText] writes one. */
fun kgRoundedText(kg: Float, locale: Locale = Locale.getDefault()): String = kgText(Math.round(kg * 10) * 100, locale)

/** Whether a load field may hold [text] while it is typed. */
fun isKgText(text: String): Boolean = WEIGHT_TEXT.matches(text)

/** Kilograms typed by a person ("62.5", "62,5") as grams; null for nothing or text that is not a number. */
fun kgStringToG(text: String): Int? {
    val number = text.trim()
        .map { if (it in '０'..'９') '0' + (it - '０') else it }.joinToString("")
        .replace('．', '.').replace(',', '.')
        .toBigDecimalOrNull() ?: return null
    return number.movePointRight(3).min(Int.MAX_VALUE.toBigDecimal()).toInt()
}

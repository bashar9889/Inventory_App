package com.ieeeconcordia.quickinv.tools

import kotlin.math.absoluteValue
import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.pow

@Suppress("unused")
class Unity {
    enum class Prefix(val symbol: String, val exponent: Int) {
        NONE("!", Int.MAX_VALUE),
        YOCTO("y", -24),
        ZEPTO("z", -21),
        ATTO("a", -18),
        FEMTO("f", -15),
        PICO("p", -12),
        NANO("n", -9),
        MICRO("u", -6),
        MILLI("m", -3),
        CENTI("c", -2),
        DECI("d", -1),
        UNIT("", 0),
        DECA("da", 1),
        HECTO("h", 2),
        KILO("k", 3),
        MEGA("M", 6),
        GIGA("G", 9),
        TERA("T", 12),
        PETA("P", 15),
        EXA("E", 18),
        ZETTA("Z", 21),
        YOTTA("Y", 24);
    }

    enum class Phase {
        DONE,
        STARTING,
        IN_PROGRESS_QTY,
        IN_PROGRESS_QTY_AFTER_DOT,
        IN_PROGRESS_PREFIX,
        IN_PROGRESS_UNIT,
        ERROR;
    }

    companion object {
        private const val ERROR_UNIT = "N/A"

        private val prefixSymbols = Prefix.entries.filter { it != Prefix.NONE }.map { it.symbol }
        private val caseSensitivePrefixSymbols = prefixSymbols.filter { prefixSymbols.contains(it.uppercase()) } //inefficient, but only done once

        /**
         * Normalizes a parsed string value into a string value (with exponents applied, i.e. same base prefix).
         * @param input The string to normalize.
         * @param prefixOnly Whether the string should be parsed as a prefix only (i.e. no unit).
         * @return A string value.
         */
        fun normalizeToString(input: String, prefixOnly: Boolean = false): String {
            val r = parse(input, prefixOnly)
            if (r.fourth == Phase.ERROR) return "NaN"

            return "${r.first * 10.0.pow(r.second.exponent)} ${r.third}"
        }

        /**
         * Normalizes a parsed string value into a double value (with exponents applied, i.e. same base prefix) and a unit.
         * @param input The string to normalize.
         * @param prefixOnly Whether the string should be parsed as a prefix only (i.e. no unit).
         * @return A pair of a double value and a unit.
         */
        fun normalizeToDoubleAndUnit(input: String, prefixOnly: Boolean = false): Pair<Double, String> {
            val r = parse(input, prefixOnly)
            if (r.fourth == Phase.ERROR) return Pair(Double.NaN, ERROR_UNIT)

            return Pair(r.first * 10.0.pow(r.second.exponent), r.third)
        }

        /**
         * Normalizes a parsed string value into a double value (with exponents applied, i.e. same base prefix).
         * @param input The string to normalize.
         * @param prefixOnly Whether the string should be parsed as a prefix only (i.e. no unit).
         * @return A double value.
         */
        fun normalizeToDouble(input: String, prefixOnly: Boolean = false): Double {
            val r = parse(input, prefixOnly)
            if (r.fourth == Phase.ERROR) return Double.NaN

            return r.first * 10.0.pow(r.second.exponent)
        }

        /**
         * Extracts a complete representation (value, prefix, unit, {error}) from a **normalized** string value ("exponent-applied-value unit").
         * @param input The string to denormalize.
         * @return A string value.
         */
        fun extractFromString(input: String): Quadruple<Double, Prefix, String, Phase> {
            val splitInput = input.split(" ")
            if (splitInput.size != 2) return Quadruple(Double.NaN, Prefix.NONE, ERROR_UNIT, Phase.ERROR)

            val value =
                splitInput[0].toDoubleOrNull() ?: return Quadruple(Double.NaN, Prefix.NONE, ERROR_UNIT, Phase.ERROR)
            val unit = splitInput[1]

            // we round the exponent to the nearest multiple of 3 (if its absolute value is outside the range [1, 100])
            // for one that's because we don't want to have a prefix with an exponent of 0 or 1 (e.g. 5.2m instead of 0.052dam)
            // and for two, the SI prefixes are multiples of 3 after the first 3 (e.g. 10^3, 10^6, 10^9, etc.)
            val exponent =
                if (value.absoluteValue >= 1 && value.absoluteValue < 100) 0 else ceil(log10(value.absoluteValue)).toInt() / 3 * 3
            val prefix = Prefix.entries.find { it.exponent == exponent } ?: return Quadruple(
                Double.NaN, Prefix.NONE, ERROR_UNIT, Phase.ERROR
            )

            return Quadruple(value / (10.0.pow(exponent)), prefix, unit, Phase.DONE)
        }

        /**
         * Parses a string into a quadruple of a float value, a prefix, a unit and the final phase (indicating if there was an error).
         * @param input The string to parse.
         * @param prefixOnly Whether the string should be parsed as a prefix only (i.e. no unit).
         * @param stringValue The string value that is being parsed.
         * @param prefix The prefix that is being parsed.
         * @param unit The unit that is being parsed.
         * @param currentPhase The current phase of the parsing.
         * @return A quadruple of a float, a prefix, a unit and a phase.
         */
        fun parse(
            input: String,
            prefixOnly: Boolean = false,
            stringValue: String = "",
            prefix: Prefix = Prefix.NONE,
            unit: String = "",
            currentPhase: Phase = Phase.STARTING
        ): Quadruple<Double, Prefix, String, Phase> {
            when (val c = input.firstOrNull()) {
                is Char -> {
                    // skip whitespace or commas, wherever they are
                    if (canSkipChar(c)) return parse(
                        input.drop(1), prefixOnly, stringValue, prefix, unit, currentPhase
                    )

                    // if it's a minus sign, we need to be coming from the starting phase to be able to parse a negative value
                    if (c == '-' && currentPhase == Phase.STARTING) {
                        return parse(input.drop(1), prefixOnly, stringValue + c, prefix, unit, currentPhase)
                    }

                    // to accept digits, we can be from the starting phase or the quantity parsing phase only
                    if (c.isDigit() && (currentPhase == Phase.STARTING || currentPhase == Phase.IN_PROGRESS_QTY || currentPhase == Phase.IN_PROGRESS_QTY_AFTER_DOT)) {
                        val nextPhase = if (currentPhase == Phase.STARTING) Phase.IN_PROGRESS_QTY else currentPhase
                        return parse(input.drop(1), prefixOnly, stringValue + c, prefix, "", nextPhase)
                    }

                    // the same applies for the dot (except for after the dot, obviously)
                    if (c == '.' && (currentPhase == Phase.STARTING || currentPhase == Phase.IN_PROGRESS_QTY)) {
                        return parse(
                            input.drop(1), prefixOnly, stringValue + c, prefix, "", Phase.IN_PROGRESS_QTY_AFTER_DOT
                        )
                    }

                    // if it's not a letter at this point, the input is malformed
                    if (!c.isLetter()) return Quadruple(
                        Double.NaN, Prefix.NONE, ERROR_UNIT, Phase.ERROR
                    )

                    // we need to be coming from a quantity parsing phase to be able to parse a prefix
                    if (currentPhase == Phase.IN_PROGRESS_QTY || currentPhase == Phase.IN_PROGRESS_QTY_AFTER_DOT) {
                        val stringC = c.toString()
                        val lowerStringC = stringC.lowercase()

                        // special case where DECA is represented as da (the only SI prefix that is not a single letter, -.-)
                        if (lowerStringC == "d" && input.getOrNull(1)?.lowercase() == "a") {
                            val newPrefix = Prefix.entries.find { it.symbol.lowercase() == "da" }
                            return parse(
                                input.drop(2), prefixOnly, stringValue, newPrefix!!, "", Phase.IN_PROGRESS_PREFIX
                            )
                        }

                        // special case where the unit could be a prefix, e.g. 52m (meters, not milli)
                        if ((!prefixOnly && input.count() == 1) // if this is not just a value with a prefix & there's a single character left
                            || (input.count() > 1 && canSkipChar(input[1])) // if there's more than one character left and the next one is skippable
                        ) {
                            return parse(
                                input.drop(1), prefixOnly, stringValue, Prefix.UNIT, stringC, Phase.IN_PROGRESS_UNIT
                            )
                        }

                        val isCaseSensitive = caseSensitivePrefixSymbols.contains(stringC)
                        val singleLetterPrefix = prefixSymbols.find { it == stringC || (!isCaseSensitive && it.lowercase() == lowerStringC) } //for the cases where the prefix is not case sensitive (e.g. k, K for kilo)
                        if (singleLetterPrefix != null) {
                            val newPrefix = Prefix.entries.find { it.symbol == singleLetterPrefix }
                            return parse(
                                input.drop(1), prefixOnly, stringValue, newPrefix!!, "", Phase.IN_PROGRESS_PREFIX
                            )
                        }
                    }

                    // we need to be coming from a prefix or unit parsing phase to be able to parse a unit
                    if (currentPhase == Phase.IN_PROGRESS_PREFIX || currentPhase == Phase.IN_PROGRESS_UNIT) {
                        return parse(input.drop(1), prefixOnly, stringValue, prefix, unit + c, Phase.IN_PROGRESS_UNIT)
                    }

                    return Quadruple(Double.NaN, Prefix.NONE, ERROR_UNIT, Phase.ERROR)
                }

                null -> return Quadruple(stringValue.toDouble(), prefix, unit, Phase.DONE)
                else -> return Quadruple(Double.NaN, Prefix.NONE, ERROR_UNIT, Phase.ERROR) // should never happen
            }
        }

        private fun canSkipChar(c: Char): Boolean {
            return c.isWhitespace() || c == ','
        }
    }
}
package com.ieeeconcordia.quickinv.tools

import java.io.Serializable

/**
 * Creates a tuple of type [Triple] from this pair and [that].
 */
infix fun <A, B, C> Pair<A, B>.to(that: C): Triple<A, B, C> = Triple(first, second, that)

/**
 * Creates a tuple of type [Quadruple] from this triple and [that].
 */
infix fun <A, B, C, D> Triple<A, B, C>.to(that: D): Quadruple<A, B, C, D> = Quadruple(first, second, third, that)

/**
 * Represents a quadruple of values.
 *
 * There is no meaning attached to values in this class, it can be used for any purpose.
 * Quadruple exhibits value semantics, i.e. two quadruples are equal if all four components are equal.
 *
 * @param A type of the first value.
 * @param B type of the second value.
 * @param C type of the third value.
 * @param D type of the fourth value.
 * @property first First value.
 * @property second Second value.
 * @property third Third value.
 * @property fourth Fourth value.
 */
data class Quadruple<out A, out B, out C, out D>(val first: A, val second: B, val third: C, val fourth: D) : Serializable {
    override fun toString(): String = "($first, $second, $third, $fourth)"
}

/**
 * Returns a list containing all elements of the original quadruple.
 */
fun <T> Quadruple<T, T, T, T>.toList(): List<T> = listOf(first, second, third, fourth)
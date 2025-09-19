package com.ieeeconcordia.quickinv.tools

import android.util.Log

private const val TAG = "UnityTest"

fun testUnity() {
    Log.v(TAG, "Starting Unity test...")
    Log.v(TAG, "")

    //
    var r = Unity.parse("1.2kT")
    var n = Unity.normalizeToString("1.2kT")
    Log.v(TAG, "Parsed 1.2kT: ${r.first} ${r.second} ${r.third} ${r.fourth}")
    Log.v(TAG, "Normalized 1.2kT: $n")

    var d = Unity.extractFromString(n)
    Log.v(TAG, "Extracted from normalized string above: ${d.first} ${d.second} ${d.third} ${d.fourth}")
    Log.v(TAG, "")
    //

    //
    r = Unity.parse("100000.2kB")
    n = Unity.normalizeToString("100000.2kB")
    Log.v(TAG, "Parsed 100000.2kB: ${r.first} ${r.second} ${r.third} ${r.fourth}")
    Log.v(TAG, "Normalized 100000.2kB: $n")

    d = Unity.extractFromString(n)
    Log.v(TAG, "Extracted from normalized string above: ${d.first} ${d.second} ${d.third} ${d.fourth}")
    Log.v(TAG, "")
    //

    //
    r = Unity.parse("-5.12MV")
    n = Unity.normalizeToString("-5.12MV")
    Log.v(TAG, "Parsed -5.12MV: ${r.first} ${r.second} ${r.third} ${r.fourth}")
    Log.v(TAG, "Normalized -5.12MV: $n")

    d = Unity.extractFromString(n)
    Log.v(TAG, "Extracted from normalized string above: ${d.first} ${d.second} ${d.third} ${d.fourth}")
    Log.v(TAG, "")
    //

    //
    r = Unity.parse("5.1.2Mm")
    n = Unity.normalizeToString("5.1.2Mm")
    Log.v(TAG, "Parsed 5.1.2Mm (error): ${r.first} ${r.second} ${r.third} ${r.fourth}")
    Log.v(TAG, "Normalized 5.1.2Mm (error): $n")

    d = Unity.extractFromString(n)
    Log.v(TAG, "Extracted from normalized string above (error): ${d.first} ${d.second} ${d.third} ${d.fourth}")
    Log.v(TAG, "")
    //

    //
    r = Unity.parse("5.2k", prefixOnly = true)
    n = Unity.normalizeToString("5.2k", prefixOnly = true)
    Log.v(TAG, "Parsed 5.2k: ${r.first} ${r.second} ${r.third} ${r.fourth}")
    Log.v(TAG, "Normalized 5.2k: $n")

    d = Unity.extractFromString(n)
    Log.v(TAG, "Extracted from normalized string above: ${d.first} ${d.second} ${d.third} ${d.fourth}")
    Log.v(TAG, "")
    //

    //
    r = Unity.parse("5.2K", prefixOnly = true)
    n = Unity.normalizeToString("5.2K", prefixOnly = true)
    Log.v(TAG, "Parsed 5.2K: ${r.first} ${r.second} ${r.third} ${r.fourth}")
    Log.v(TAG, "Normalized 5.2K: $n")

    d = Unity.extractFromString(n)
    Log.v(TAG, "Extracted from normalized string above: ${d.first} ${d.second} ${d.third} ${d.fourth}")
    Log.v(TAG, "")
    //

    //
    r = Unity.parse("5.2m")
    n = Unity.normalizeToString("5.2m")
    Log.v(TAG, "Parsed 5.2m: ${r.first} ${r.second} ${r.third} ${r.fourth}")
    Log.v(TAG, "Normalized 5.2m: $n")

    d = Unity.extractFromString(n)
    Log.v(TAG, "Extracted from normalized string above: ${d.first} ${d.second} ${d.third} ${d.fourth}")
    Log.v(TAG, "")
    //

    //
    r = Unity.parse("-523mA")
    n = Unity.normalizeToString("-523mA")
    Log.v(TAG, "Parsed -523mA: ${r.first} ${r.second} ${r.third} ${r.fourth}")
    Log.v(TAG, "Normalized -523mA: $n")

    d = Unity.extractFromString(n)
    Log.v(TAG, "Extracted from normalized string above: ${d.first} ${d.second} ${d.third} ${d.fourth}")
    Log.v(TAG, "")
    //

    //
    r = Unity.parse(".523mH")
    n = Unity.normalizeToString(".523mH")
    Log.v(TAG, "Parsed .523mH: ${r.first} ${r.second} ${r.third} ${r.fourth}")
    Log.v(TAG, "Normalized .523mH: $n")

    d = Unity.extractFromString(n)
    Log.v(TAG, "Extracted from normalized string above: ${d.first} ${d.second} ${d.third} ${d.fourth}")
    Log.v(TAG, "")
    //

    //
    r = Unity.parse("523 125,41 21.321mPa")
    n = Unity.normalizeToString("523 125,41 21.321mPa")
    Log.v(TAG, "Parsed 523 125,41 21.321mPa: ${r.first} ${r.second} ${r.third} ${r.fourth}")
    Log.v(TAG, "Normalized 523 125,41 21.321mPa: $n")

    d = Unity.extractFromString(n)
    Log.v(TAG, "Extracted from normalized string above: ${d.first} ${d.second} ${d.third} ${d.fourth}")
    Log.v(TAG, "")
    //

    Log.v(TAG, "Unity test done!")
}
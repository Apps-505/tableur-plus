package com.leclaude.tableurplus.ui.format

import androidx.compose.runtime.Composable
import com.leclaude.tableurplus.resources.Res
import com.leclaude.tableurplus.resources.decimal_separator
import org.jetbrains.compose.resources.stringResource
import kotlin.Int
import kotlin.String
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Nombre avec un vrai signe moins (−10). */
fun score(value: Int): String = if (value < 0) "−${-value}" else value.toString()

/** Nombre à un chiffre après la virgule, avec un vrai signe moins : « 18,4 ». */
@Composable
fun decimal(value: Double): String = decimal(value, stringResource(Res.string.decimal_separator))

fun decimal(value: Double, separator: String): String {
    val tenths = (value * TEN).roundToLong()
    val sign = if (tenths < 0) "−" else ""
    return "$sign${abs(tenths) / TEN}$separator${abs(tenths) % TEN}"
}

/** Part arrondie, en pour cent ; 0 si [whole] est nul. */
fun percent(part: Int, whole: Int): Int = if (whole == 0) 0 else (part * HUNDRED / whole).roundToInt()

private const val TEN = 10L
private const val HUNDRED = 100.0

/** Nombre avec son signe (+12, −10, 0). */
fun signed(value: Int): String = if (value > 0) "+$value" else score(value)

package com.leclaude.tableurplus.ui.format

import kotlin.Int
import kotlin.String

/** Nombre avec un vrai signe moins (−10). */
fun score(value: Int): String = if (value < 0) "−${-value}" else value.toString()

/** Nombre avec son signe (+12, −10, 0). */
fun signed(value: Int): String = if (value > 0) "+$value" else score(value)

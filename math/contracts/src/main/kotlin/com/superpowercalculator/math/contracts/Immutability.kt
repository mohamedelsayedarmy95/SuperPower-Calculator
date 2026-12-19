package com.superpowercalculator.math.contracts

import java.util.Collections

/** Defensive copy that stays unmodifiable even when cast to a mutable Java collection. */
internal fun <T> List<T>.snapshot(): List<T> = Collections.unmodifiableList(ArrayList(this))

internal fun <K, V> Map<K, V>.snapshot(): Map<K, V> = Collections.unmodifiableMap(LinkedHashMap(this))

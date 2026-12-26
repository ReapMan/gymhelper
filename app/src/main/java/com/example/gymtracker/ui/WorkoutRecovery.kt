package com.example.gymtracker.ui

internal fun restorePlanIds(saved: List<Long>, current: List<Long>, recorded: List<Long>): List<Long> =
    (saved + current + recorded).distinct()

internal fun restoreBase(base: Long, sameBoot: Boolean, oldOffset: Long, offset: Long, now: Long): Long =
    minOf(now, if (sameBoot) base else base + oldOffset - offset)

internal fun elapsedSeconds(base: Long?, now: Long): Long =
    if (base == null) 0 else (now - base).coerceAtLeast(0) / 1000

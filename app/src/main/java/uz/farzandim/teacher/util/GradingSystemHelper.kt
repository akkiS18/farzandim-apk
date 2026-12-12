package uz.farzandim.teacher.util

import uz.farzandim.teacher.data.model.GradingSystemItem
import kotlin.math.roundToInt

enum class GradingInputKind {
    FIVE_POINT,
    SMALL_NUMERIC,
    LARGE_NUMERIC,
    LETTER
}

enum class GradeColorBucket {
    EMPTY,
    EMERALD,
    BLUE,
    AMBER,
    ROSE
}

val DEFAULT_FIVE_POINT_SYSTEM = GradingSystemItem(
    id = -1,
    name = "5 ballik sistema",
    type = "NUMERIC",
    minValue = 1.0,
    maxValue = 5.0,
    options = null,
    isActive = true
)

fun isMasteryGradingSystem(gs: GradingSystemItem): Boolean {
    val max = gs.maxValue
    if (max != null && max <= 0.0) return false
    return true
}

fun classifyGradingSystem(gs: GradingSystemItem?): GradingInputKind {
    if (gs == null) return GradingInputKind.FIVE_POINT
    if (gs.type.equals("LETTER", ignoreCase = true) && !gs.options.isNullOrEmpty()) {
        return GradingInputKind.LETTER
    }
    val min = gs.minValue ?: 1.0
    val max = gs.maxValue ?: 5.0
    if (max <= 5.0 && min >= 1.0) return GradingInputKind.FIVE_POINT
    if ((max - min) <= 12.0 && !gs.type.equals("PERCENTAGE", ignoreCase = true)) {
        return GradingInputKind.SMALL_NUMERIC
    }
    return GradingInputKind.LARGE_NUMERIC
}

fun formatGradingSystemRange(gs: GradingSystemItem): String {
    if (gs.type.equals("LETTER", ignoreCase = true) && !gs.options.isNullOrEmpty()) {
        return gs.options.take(5).joinToString(", ") { it.label }
    }
    val min = gs.minValue ?: 0.0
    val max = gs.maxValue ?: 5.0
    val minStr = if (min % 1.0 == 0.0) min.toInt().toString() else min.toString()
    val maxStr = if (max % 1.0 == 0.0) max.toInt().toString() else max.toString()
    return if (gs.type.equals("PERCENTAGE", ignoreCase = true)) {
        "$minStr–$maxStr%"
    } else {
        "$minStr–$maxStr"
    }
}

fun discreteValuesFor(gs: GradingSystemItem?): List<String> {
    val resolved = gs ?: DEFAULT_FIVE_POINT_SYSTEM
    return when (classifyGradingSystem(resolved)) {
        GradingInputKind.LETTER -> resolved.options.orEmpty().map { it.label }
        GradingInputKind.FIVE_POINT -> {
            val min = (resolved.minValue ?: 2.0).toInt().coerceAtLeast(2)
            val max = (resolved.maxValue ?: 5.0).toInt().coerceAtMost(5)
            (max downTo min).map { it.toString() }
        }
        GradingInputKind.SMALL_NUMERIC -> {
            val min = (resolved.minValue ?: 1.0).toInt()
            val max = (resolved.maxValue ?: 5.0).toInt()
            (max downTo min).map { it.toString() }
        }
        GradingInputKind.LARGE_NUMERIC -> numericPresetsFor(resolved)
    }
}

fun numericPresetsFor(gs: GradingSystemItem): List<String> {
    val min = (gs.minValue ?: 0.0).toInt()
    val max = (gs.maxValue ?: 100.0).toInt()
    if (min == 0 && max == 100) {
        return listOf("100", "95", "90", "85", "80", "75", "70", "60", "50")
    }
    if (max <= min) return listOf(max.toString())
    val span = max - min
    val stepCount = 7
    val rawLow = (min + span * 0.4).roundToInt().coerceIn(min, max)
    val values = LinkedHashSet<Int>()
    values.add(max)
    for (i in 1..stepCount) {
        val v = max - ((max - rawLow) * i) / stepCount
        values.add(v.coerceIn(min, max))
    }
    return values.sortedDescending().map { it.toString() }
}

fun validateGradeValue(gs: GradingSystemItem?, rawValue: String): String? {
    val clean = rawValue.trim()
    if (clean.isBlank()) return null
    val resolved = gs ?: DEFAULT_FIVE_POINT_SYSTEM
    if (resolved.type.equals("LETTER", ignoreCase = true) && !resolved.options.isNullOrEmpty()) {
        val allowed = resolved.options.map { it.label }
        return if (clean in allowed) null
        else "Ruxsat etilgan qiymatlar: ${allowed.joinToString(", ")}"
    }
    val num = clean.replace(",", ".").toDoubleOrNull()
        ?: return "Baho raqam ko'rinishida bo'lishi kerak"
    val min = resolved.minValue ?: 1.0
    val max = resolved.maxValue ?: 5.0
    val minLabel = if (min % 1.0 == 0.0) min.toInt().toString() else min.toString()
    val maxLabel = if (max % 1.0 == 0.0) max.toInt().toString() else max.toString()
    return if (num < min || num > max) {
        "Baho $minLabel dan $maxLabel gacha bo'lishi kerak"
    } else null
}

fun resolveGradeColorBucket(value: String, gs: GradingSystemItem?): GradeColorBucket {
    val clean = value.trim()
    if (clean.isBlank() || clean == "—") return GradeColorBucket.EMPTY
    if (clean == "+") return GradeColorBucket.EMERALD
    if (clean == "-") return GradeColorBucket.ROSE
    if (clean.equals("k", ignoreCase = true)) return GradeColorBucket.AMBER

    if (gs != null && gs.type.equals("LETTER", ignoreCase = true) && !gs.options.isNullOrEmpty()) {
        val idx = gs.options.indexOfFirst { it.label == clean }
        if (idx >= 0) {
            val opt = gs.options[idx]
            val maxNumeric = gs.options.mapNotNull { it.numericValue }.maxOrNull()
            if (opt.numericValue != null && maxNumeric != null && maxNumeric > 0.0) {
                val ratio = opt.numericValue / maxNumeric
                return when {
                    ratio >= 0.85 -> GradeColorBucket.EMERALD
                    ratio >= 0.70 -> GradeColorBucket.BLUE
                    ratio >= 0.55 -> GradeColorBucket.AMBER
                    else -> GradeColorBucket.ROSE
                }
            }
            val pct = idx.toDouble() / gs.options.size.coerceAtLeast(1)
            return when {
                pct < 0.25 -> GradeColorBucket.EMERALD
                pct < 0.50 -> GradeColorBucket.BLUE
                pct < 0.75 -> GradeColorBucket.AMBER
                else -> GradeColorBucket.ROSE
            }
        }
    }

    val numVal = clean.toDoubleOrNull() ?: return GradeColorBucket.AMBER
    val max = gs?.maxValue
    val min = gs?.minValue ?: 0.0
    return when {
        max != null && max > 5.0 -> {
            val ratio = (numVal - min) / (max - min).coerceAtLeast(1.0)
            when {
                ratio >= 0.85 -> GradeColorBucket.EMERALD
                ratio >= 0.70 -> GradeColorBucket.BLUE
                ratio >= 0.55 -> GradeColorBucket.AMBER
                else -> GradeColorBucket.ROSE
            }
        }
        gs == null && numVal > 5.0 -> when {
            numVal >= 85.0 -> GradeColorBucket.EMERALD
            numVal >= 70.0 -> GradeColorBucket.BLUE
            numVal >= 55.0 -> GradeColorBucket.AMBER
            else -> GradeColorBucket.ROSE
        }
        else -> when {
            numVal >= 4.5 -> GradeColorBucket.EMERALD
            numVal >= 3.5 -> GradeColorBucket.BLUE
            numVal >= 2.5 -> GradeColorBucket.AMBER
            else -> GradeColorBucket.ROSE
        }
    }
}

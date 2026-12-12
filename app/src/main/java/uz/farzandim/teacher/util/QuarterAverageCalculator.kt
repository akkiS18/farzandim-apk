package uz.farzandim.teacher.util

import uz.farzandim.teacher.data.model.GradeResponse
import kotlin.math.roundToInt

data class StudentQuarterStats(
    val studentId: Int,
    val count: Int,
    val average100: Double,
    val rounded100: Int,
    val average5: Double,
    val rounded5: Int,
    val hasGrades: Boolean
)

/**
 * Quarter average algorithm matching web `quarterAverage.ts`:
 * - Grades <= 5 are scaled by x20 to a 0..100 scale.
 * - Grades > 5 remain on the 0..100 scale.
 * - Attendance (+, -, k, nb), behavior, and exam categories are excluded.
 * - Mapping: 86..100 -> 5, 71..85 -> 4, 56..70 -> 3, <56 -> 2.
 */
object QuarterAverageCalculator {

    private val excludedCategories = setOf("QUARTERLY_EXAM", "SEMESTER_EXAM", "FINAL_EXAM", "EXAM")
    private val nonMasteryTokens = setOf("", "+", "-", "k", "nb", "sb", "—")

    fun normalizeGradeTo100(value: String?): Double? {
        if (value == null) return null
        val clean = value.trim()
        if (clean.lowercase() in nonMasteryTokens) return null
        val num = clean.replace(",", ".").toDoubleOrNull() ?: return null
        if (num.isNaN() || num < 0.0) return null
        return if (num <= 5.0) {
            (num * 20.0).coerceIn(0.0, 100.0)
        } else {
            num.coerceIn(0.0, 100.0)
        }
    }

    fun convert100To5Grade(avg100: Double): Int = when {
        avg100 >= 86.0 -> 5
        avg100 >= 71.0 -> 4
        avg100 >= 56.0 -> 3
        else -> 2
    }

    fun calculateQuarterStats(
        studentIds: List<Int>,
        grades: List<GradeResponse>,
        startDate: String,
        endDate: String
    ): Map<Int, StudentQuarterStats> {
        val grouped = HashMap<Int, MutableList<Double>>()
        for (g in grades) {
            val gType = g.gradeType?.uppercase() ?: "MASTERY"
            if (gType != "MASTERY" && gType != "DAILY") continue

            val gCat = g.gradeCategory?.uppercase() ?: "REGULAR"
            if (gCat in excludedCategories) continue

            val cleanDate = g.gradeDate.substringBefore('T').take(10)
            if (startDate.isNotBlank() && cleanDate < startDate) continue
            if (endDate.isNotBlank() && cleanDate > endDate) continue

            val norm = normalizeGradeTo100(g.value) ?: continue
            grouped.getOrPut(g.studentId) { mutableListOf() }.add(norm)
        }

        val result = LinkedHashMap<Int, StudentQuarterStats>(studentIds.size)
        for (sid in studentIds) {
            val list = grouped[sid]
            if (list.isNullOrEmpty()) {
                result[sid] = StudentQuarterStats(
                    studentId = sid,
                    count = 0,
                    average100 = 0.0,
                    rounded100 = 0,
                    average5 = 0.0,
                    rounded5 = 0,
                    hasGrades = false
                )
            } else {
                val avg100 = list.sum() / list.size
                val rounded100 = avg100.roundToInt()
                val avg5 = ((avg100 / 20.0) * 10.0).roundToInt() / 10.0
                val rounded5 = convert100To5Grade(avg100)
                result[sid] = StudentQuarterStats(
                    studentId = sid,
                    count = list.size,
                    average100 = avg100,
                    rounded100 = rounded100,
                    average5 = avg5,
                    rounded5 = rounded5,
                    hasGrades = true
                )
            }
        }
        return result
    }
}

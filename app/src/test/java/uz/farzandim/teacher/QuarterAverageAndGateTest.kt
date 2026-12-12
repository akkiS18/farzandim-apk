package uz.farzandim.teacher

import org.junit.Assert.*
import org.junit.Test
import uz.farzandim.teacher.data.model.GateAttendanceItemDto
import uz.farzandim.teacher.data.model.GradeResponse
import uz.farzandim.teacher.util.QuarterAverageCalculator

class QuarterAverageAndGateTest {

    private fun makeGrade(
        studentId: Int,
        value: String,
        date: String = "2026-11-15",
        type: String = "MASTERY",
        category: String = "DAILY"
    ) = GradeResponse(
        id = 1,
        studentId = studentId,
        subjectId = 10,
        value = value,
        gradeDate = date,
        gradeType = type,
        gradeCategory = category
    )

    @Test
    fun normalizeAndThresholdsMatchWebAlgorithm() {
        assertEquals(100.0, QuarterAverageCalculator.normalizeGradeTo100("5")!!, 0.001)
        assertEquals(80.0, QuarterAverageCalculator.normalizeGradeTo100("4")!!, 0.001)
        assertEquals(60.0, QuarterAverageCalculator.normalizeGradeTo100("3")!!, 0.001)
        assertEquals(40.0, QuarterAverageCalculator.normalizeGradeTo100("2")!!, 0.001)
        assertEquals(88.0, QuarterAverageCalculator.normalizeGradeTo100("88")!!, 0.001)

        assertNull(QuarterAverageCalculator.normalizeGradeTo100("+"))
        assertNull(QuarterAverageCalculator.normalizeGradeTo100("-"))
        assertNull(QuarterAverageCalculator.normalizeGradeTo100("k"))
        assertNull(QuarterAverageCalculator.normalizeGradeTo100(""))

        assertEquals(5, QuarterAverageCalculator.convert100To5Grade(86.0))
        assertEquals(4, QuarterAverageCalculator.convert100To5Grade(85.9))
        assertEquals(4, QuarterAverageCalculator.convert100To5Grade(71.0))
        assertEquals(3, QuarterAverageCalculator.convert100To5Grade(70.9))
        assertEquals(3, QuarterAverageCalculator.convert100To5Grade(56.0))
        assertEquals(2, QuarterAverageCalculator.convert100To5Grade(55.9))
    }

    @Test
    fun quarterStatsExcludesAttendanceBehaviorExamsAndOutOfRange() {
        val grades = listOf(
            makeGrade(1, "5", "2026-11-10", "MASTERY", "DAILY"),
            makeGrade(1, "4", "2026-11-12", "DAILY", "REGULAR"),
            makeGrade(1, "90", "2026-11-14", "MASTERY", "DAILY"), // avg = (100+80+90)/3 = 90 -> 5
            makeGrade(1, "+", "2026-11-12", "ATTENDANCE", "DAILY"),
            makeGrade(1, "0", "2026-11-12", "BEHAVIOR", "DAILY"),
            makeGrade(1, "2", "2026-11-12", "MASTERY", "QUARTERLY_EXAM"),
            makeGrade(1, "2", "2026-11-12", "MASTERY", "SEMESTER_EXAM"),
            makeGrade(1, "2", "2026-08-15", "MASTERY", "DAILY"), // out of range
            makeGrade(2, "3", "2026-11-15", "MASTERY", "DAILY") // 60 -> 3
        )
        val stats = QuarterAverageCalculator.calculateQuarterStats(
            studentIds = listOf(1, 2, 3),
            grades = grades,
            startDate = "2026-11-01",
            endDate = "2026-12-31"
        )

        val s1 = stats[1]!!
        assertTrue(s1.hasGrades)
        assertEquals(3, s1.count)
        assertEquals(90, s1.rounded100)
        assertEquals(5, s1.rounded5)

        val s2 = stats[2]!!
        assertTrue(s2.hasGrades)
        assertEquals(1, s2.count)
        assertEquals(3, s2.rounded5)

        val s3 = stats[3]!!
        assertFalse(s3.hasGrades)
        assertEquals(0, s3.count)
    }

    @Test
    fun turniketGateDecisionSkipsUnmappedAndLocked() {
        val items = mapOf(
            "1" to GateAttendanceItemDto(mapped = true, incomingTime = "07:50"),
            "2" to GateAttendanceItemDto(mapped = true, incomingTime = null),
            "3" to GateAttendanceItemDto(mapped = false, incomingTime = null)
        )
        val lockedStudentIds = setOf(2)
        val fills = items.mapNotNull { (sidStr, item) ->
            val sid = sidStr.toInt()
            if (!item.mapped || sid in lockedStudentIds) null
            else sid to (if (!item.incomingTime.isNullOrBlank()) "+" else "-")
        }.toMap()

        assertEquals(mapOf(1 to "+"), fills)
    }
}

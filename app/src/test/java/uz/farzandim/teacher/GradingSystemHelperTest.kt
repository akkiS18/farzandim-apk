package uz.farzandim.teacher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uz.farzandim.teacher.data.model.GradingSystemItem
import uz.farzandim.teacher.data.model.GradingSystemOption
import uz.farzandim.teacher.util.GradeColorBucket
import uz.farzandim.teacher.util.GradingInputKind
import uz.farzandim.teacher.util.classifyGradingSystem
import uz.farzandim.teacher.util.discreteValuesFor
import uz.farzandim.teacher.util.isMasteryGradingSystem
import uz.farzandim.teacher.util.resolveGradeColorBucket
import uz.farzandim.teacher.util.validateGradeValue

class GradingSystemHelperTest {

    private val fivePoint = GradingSystemItem(1, "5 ballik", "NUMERIC", 1.0, 5.0, null, true)
    private val hundredPoint = GradingSystemItem(2, "100 ballik", "NUMERIC", 0.0, 100.0, null, false)
    private val tenPoint = GradingSystemItem(3, "10 ballik", "NUMERIC", 1.0, 10.0, null, false)
    private val behaviorNegative = GradingSystemItem(4, "Xulq tizimi", "NUMERIC", -5.0, 0.0, null, false)
    private val letterSystem = GradingSystemItem(
        id = 5,
        name = "Harfli tizim",
        type = "LETTER",
        options = listOf(
            GradingSystemOption("A", 5.0),
            GradingSystemOption("B", 4.0),
            GradingSystemOption("C", 3.0),
            GradingSystemOption("D", 2.0)
        )
    )

    @Test
    fun isMasteryGradingSystem_filtersNegativeBehaviorSystems() {
        assertTrue(isMasteryGradingSystem(fivePoint))
        assertTrue(isMasteryGradingSystem(hundredPoint))
        assertTrue(isMasteryGradingSystem(letterSystem))
        assertFalse(isMasteryGradingSystem(behaviorNegative))
    }

    @Test
    fun classifyGradingSystem_distinguishesScales() {
        assertEquals(GradingInputKind.FIVE_POINT, classifyGradingSystem(fivePoint))
        assertEquals(GradingInputKind.SMALL_NUMERIC, classifyGradingSystem(tenPoint))
        assertEquals(GradingInputKind.LARGE_NUMERIC, classifyGradingSystem(hundredPoint))
        assertEquals(GradingInputKind.LETTER, classifyGradingSystem(letterSystem))
    }

    @Test
    fun validateGradeValue_validatesRangesAndLetters() {
        assertNull(validateGradeValue(fivePoint, ""))
        assertNull(validateGradeValue(fivePoint, "5"))
        assertNotNull(validateGradeValue(fivePoint, "6"))

        assertNull(validateGradeValue(hundredPoint, "88"))
        assertNull(validateGradeValue(hundredPoint, "0"))
        assertNotNull(validateGradeValue(hundredPoint, "101"))
        assertNotNull(validateGradeValue(hundredPoint, "abc"))

        assertNull(validateGradeValue(letterSystem, "A"))
        assertNotNull(validateGradeValue(letterSystem, "Z"))
        assertEquals(listOf("A", "B", "C", "D"), discreteValuesFor(letterSystem))
    }

    @Test
    fun resolveGradeColorBucket_scales100PointAndLetterGrades() {
        assertEquals(GradeColorBucket.EMERALD, resolveGradeColorBucket("92", hundredPoint))
        assertEquals(GradeColorBucket.BLUE, resolveGradeColorBucket("75", hundredPoint))
        assertEquals(GradeColorBucket.AMBER, resolveGradeColorBucket("60", hundredPoint))
        assertEquals(GradeColorBucket.ROSE, resolveGradeColorBucket("40", hundredPoint))

        assertEquals(GradeColorBucket.EMERALD, resolveGradeColorBucket("A", letterSystem))
        assertEquals(GradeColorBucket.BLUE, resolveGradeColorBucket("B", letterSystem))
        assertEquals(GradeColorBucket.ROSE, resolveGradeColorBucket("D", letterSystem))
    }
}

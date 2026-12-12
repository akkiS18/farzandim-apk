package uz.farzandim.parent

import org.junit.Assert.assertEquals
import org.junit.Test
import uz.farzandim.parent.data.model.ParentGateDayDto
import uz.farzandim.parent.data.model.normalizeAccessCode
import uz.farzandim.parent.ui.components.GateStatusKind
import uz.farzandim.parent.ui.components.resolveGateStatusLabel

class Phase4ParentV2LogicTest {

    @Test
    fun resolveGateStatusLabel_coversAllStates() {
        val absent = resolveGateStatusLabel(null)
        assertEquals(GateStatusKind.ABSENT_OR_NOT_YET, absent.kind)
        assertEquals("Hali kelmadi", absent.label)

        val inside = resolveGateStatusLabel(
            ParentGateDayDto(
                date = "2026-11-29",
                incomingTime = "08:12",
                outgoingTime = null,
                lateMinutes = 12,
                isInside = true
            )
        )
        assertEquals(GateStatusKind.INSIDE, inside.kind)
        assertEquals("Maktabda", inside.label)

        val left = resolveGateStatusLabel(
            ParentGateDayDto(
                date = "2026-11-29",
                incomingTime = "08:05",
                outgoingTime = "13:45",
                lateMinutes = 5,
                isInside = false
            )
        )
        assertEquals(GateStatusKind.LEFT, left.kind)
        assertEquals("Chiqib ketdi", left.label)
    }

    @Test
    fun normalizeAccessCode_trimsAndUppercases() {
        assertEquals("K7P9M2", normalizeAccessCode(" k7p 9m2 "))
        assertEquals("ABC123", normalizeAccessCode("abc123"))
    }
}

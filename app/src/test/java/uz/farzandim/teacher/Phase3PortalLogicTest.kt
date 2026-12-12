package uz.farzandim.teacher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import uz.farzandim.teacher.data.model.TenantUserDto
import uz.farzandim.teacher.ui.screens.portal.PhotoFilterMode
import uz.farzandim.teacher.ui.screens.portal.filterPhotoRosterStudents
import uz.farzandim.teacher.util.resolveMediaUrl

class Phase3PortalLogicTest {

    @Test
    fun resolveMediaUrl_handlesNullBlankAbsoluteAndRelative() {
        assertNull(resolveMediaUrl("https://api.akademx.uz", null))
        assertNull(resolveMediaUrl("https://api.akademx.uz", "   "))
        assertEquals(
            "https://cdn.example.com/photo.jpg",
            resolveMediaUrl("https://api.akademx.uz", "https://cdn.example.com/photo.jpg")
        )
        assertEquals(
            "http://local/img.png",
            resolveMediaUrl("https://api.akademx.uz/", "http://local/img.png")
        )
        assertEquals(
            "https://api.akademx.uz/uploads/students/12.jpg",
            resolveMediaUrl("https://api.akademx.uz/", "/uploads/students/12.jpg")
        )
        assertEquals(
            "https://api.akademx.uz/uploads/students/12.jpg",
            resolveMediaUrl("https://api.akademx.uz", "uploads/students/12.jpg")
        )
    }

    @Test
    fun filterPhotoRosterStudents_filtersAllWithAndWithoutPhoto() {
        val sample = listOf(
            TenantUserDto(id = 1, studentId = 10, firstName = "Ali", lastName = "Valiyev", photoUrl = "/uploads/10.jpg"),
            TenantUserDto(id = 2, studentId = 11, firstName = "Laylo", lastName = "Karimova", photoUrl = null),
            TenantUserDto(id = 3, studentId = 12, firstName = "Bekzod", lastName = "Tursunov", photoUrl = "   ")
        )

        assertEquals(3, filterPhotoRosterStudents(sample, PhotoFilterMode.ALL).size)

        val withPhoto = filterPhotoRosterStudents(sample, PhotoFilterMode.WITH_PHOTO)
        assertEquals(listOf(10), withPhoto.map { it.realStudentId })

        val withoutPhoto = filterPhotoRosterStudents(sample, PhotoFilterMode.WITHOUT_PHOTO)
        assertEquals(listOf(11, 12), withoutPhoto.map { it.realStudentId })
    }
}

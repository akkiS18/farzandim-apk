package uz.farzandim.parent

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import uz.farzandim.parent.data.local.SessionManager
import uz.farzandim.parent.data.local.entity.ClubEntity
import uz.farzandim.parent.data.model.CommentItemDto
import uz.farzandim.parent.data.model.DailyMenuResponse
import uz.farzandim.parent.data.model.GlobalAuthResponse
import uz.farzandim.parent.data.model.GlobalChildDto
import uz.farzandim.parent.data.model.SavedAccount
import uz.farzandim.parent.data.model.TransactionDto
import uz.farzandim.parent.data.model.normalizePublicUsername
import uz.farzandim.parent.data.repository.ParentRepository
import uz.farzandim.parent.ui.screens.balance.formatTransactionAmount
import uz.farzandim.parent.ui.screens.balance.isDepositTransaction
import uz.farzandim.parent.ui.screens.comments.groupCommentsIntoThreads
import uz.farzandim.parent.ui.screens.diary.holidayAppliesToChild
import uz.farzandim.parent.ui.screens.dynamics.QuarterFilter
import uz.farzandim.parent.ui.screens.dynamics.matchesQuarterDate
import uz.farzandim.parent.ui.screens.games.buildGamesSsoBundle
import uz.farzandim.parent.util.AppLogger
import uz.farzandim.parent.util.SecurityHelper
import com.google.gson.Gson
import java.net.URLDecoder
import java.text.NumberFormat
import java.util.Base64
import java.util.Locale

class ParentSecurityAndIsolationTest {

    @Before
    fun setUp() {
        SecurityHelper.resetAttempts()
    }

    @Test
    fun `SecurityHelper uses unique random salt per PIN and supports lockout`() {
        val h1 = SecurityHelper.hashPin("5678")
        val h2 = SecurityHelper.hashPin("5678")

        assertTrue(h1.startsWith("pbkdf2:"))
        assertNotEquals(h1, h2)
        assertTrue(SecurityHelper.verifyPin("5678", h1))
        assertTrue(SecurityHelper.verifyPin("5678", h2))
        assertFalse(SecurityHelper.verifyPin("9999", h1))

        val now = 5_000_000L
        repeat(4) { assertFalse(SecurityHelper.recordFailedAttempt(now)) }
        assertTrue(SecurityHelper.recordFailedAttempt(now))
        assertTrue(SecurityHelper.isLockedOut(now + 5000))
    }

    @Test
    fun `ClubEntity isolates club status per studentId`() {
        val child1Club = ClubEntity(
            id = 10,
            studentId = 101,
            name = "Robototexnika",
            description = "STEM",
            teacherName = "Aliyev A.",
            status = "APPROVED",
            scheduleText = "Du-Ch-Ju 14:00"
        )
        val child2Club = ClubEntity(
            id = 10,
            studentId = 102,
            name = "Robototexnika",
            description = "STEM",
            teacherName = "Aliyev A.",
            status = "PENDING",
            scheduleText = "Du-Ch-Ju 14:00"
        )

        val mapByCompositeKey = listOf(child1Club, child2Club).associateBy { Pair(it.id, it.studentId) }
        assertEquals(2, mapByCompositeKey.size)
        assertEquals("APPROVED", mapByCompositeKey[Pair(10, 101)]?.status)
        assertEquals("PENDING", mapByCompositeKey[Pair(10, 102)]?.status)
    }

    @Test
    fun `AppLogger redacts sensitive tokens and passwords`() {
        val body = """{"token":"secret-jwt","refresh_token":"secret-refresh","password":"pass"}"""
        val clean = AppLogger.redact(body) ?: ""
        assertFalse(clean.contains("secret-jwt"))
        assertFalse(clean.contains("secret-refresh"))
        assertTrue(clean.contains("[REDACTED]"))
    }

    @Test
    fun `mapDailyMenuToSections converts backend map keys into localized meal sections`() {
        val response = DailyMenuResponse(
            date = "2026-11-14",
            meals = mapOf(
                "lunch" to "Mastava\nOsh",
                "breakfast" to "Sutli bo'tqa",
                "snack" to "   "
            )
        )
        val sections = ParentRepository.mapDailyMenuToSections(response)
        assertEquals(2, sections.size)
        assertEquals("Nonushta", sections[0].intervalName)
        assertEquals(listOf("Sutli bo'tqa"), sections[0].dishes.map { it.name })
        assertEquals("Tushlik", sections[1].intervalName)
        assertEquals(listOf("Mastava", "Osh"), sections[1].dishes.map { it.name })
    }

    @Test
    fun `groupCommentsIntoThreads groups GRADE and MENU messages accurately`() {
        val comments = listOf(
            CommentItemDto(id = 1, gradeId = 55, parentId = 7, type = "GRADE", content = "Salom", createdAt = "2026-11-13T09:00:00Z"),
            CommentItemDto(id = 2, gradeId = 55, parentId = 7, type = "GRADE", content = "Yaxshi o'qiydi", createdAt = "2026-11-13T10:00:00Z"),
            CommentItemDto(id = 3, gradeId = null, parentId = 7, type = "MENU", menuDate = "2026-11-12", content = "Sho'rva zo'r", createdAt = "2026-11-12T12:00:00Z"),
            CommentItemDto(id = 4, gradeId = null, parentId = 7, type = "MENU", menuDate = "2026-11-12", content = "Rahmat!", createdAt = "2026-11-12T12:30:00Z")
        )
        val threads = groupCommentsIntoThreads(comments)
        assertEquals(2, threads.size)
        assertEquals("GRADE-55", threads[0].key)
        assertEquals(2, threads[0].messageCount)
        assertEquals("Yaxshi o'qiydi", threads[0].latestItem.content)
        assertEquals("MENU-7-2026-11-12", threads[1].key)
        assertEquals(2, threads[1].messageCount)
        assertEquals("Rahmat!", threads[1].latestItem.content)
    }

    @Test
    fun `transaction sign and deposit classification handles PAYMENT and negative CHARGE`() {
        val fmt = NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 0 }
        val paymentTx = TransactionDto(id = 1, amount = 500000.0, type = "PAYMENT")
        val chargeTx = TransactionDto(id = 2, amount = -500000.0, type = "CHARGE")

        assertTrue(isDepositTransaction(paymentTx))
        assertEquals("+500 000 so'm", formatTransactionAmount(paymentTx, fmt))

        assertFalse(isDepositTransaction(chargeTx))
        assertEquals("-500 000 so'm", formatTransactionAmount(chargeTx, fmt))
    }

    @Test
    fun `matchesQuarterDate filters academic quarters accurately`() {
        assertTrue(matchesQuarterDate("2026-09-15", QuarterFilter.Q1))
        assertTrue(matchesQuarterDate("2026-11-04", QuarterFilter.Q1))
        assertFalse(matchesQuarterDate("2026-11-05", QuarterFilter.Q1))

        assertTrue(matchesQuarterDate("2026-11-05", QuarterFilter.Q2))
        assertTrue(matchesQuarterDate("2026-12-31", QuarterFilter.Q2))

        assertTrue(matchesQuarterDate("2027-01-12", QuarterFilter.Q3))
        assertTrue(matchesQuarterDate("2027-03-20", QuarterFilter.Q3))

        assertTrue(matchesQuarterDate("2027-04-10", QuarterFilter.Q4))
        assertTrue(matchesQuarterDate("2027-06-30", QuarterFilter.ALL))
    }

    @Test
    fun `holidayAppliesToChild respects target classes and target levels`() {
        assertTrue(holidayAppliesToChild(null, "[]", classId = 5, classLevel = 3))
        assertTrue(holidayAppliesToChild("[5,6]", "[]", classId = 5, classLevel = 3))
        assertFalse(holidayAppliesToChild("[5,6]", "[]", classId = 7, classLevel = 3))
        assertTrue(holidayAppliesToChild(null, "[1,2,3]", classId = 9, classLevel = 3))
        assertFalse(holidayAppliesToChild(null, "[1,2]", classId = 9, classLevel = 3))
    }

    @Test
    fun `SavedAccount buildKey upsert and remove isolate and update accounts cleanly`() {
        val key1 = SavedAccount.buildKey("  School1 ", 42)
        val key2 = SavedAccount.buildKey("school2", 42)
        assertEquals("school1:42", key1)
        assertEquals("school2:42", key2)

        val acc1 = SavedAccount(
            accountKey = key1,
            userId = 42,
            firstName = "Ali",
            lastName = "Valiyev",
            role = "PARENT",
            passport = "AA1234567",
            schoolId = "sch-1",
            schoolName = "1-maktab",
            subdomain = "school1",
            token = "tok-1"
        )
        val acc2 = SavedAccount(
            accountKey = key2,
            userId = 42,
            firstName = "Dilnoza",
            lastName = "Karimova",
            role = "PARENT",
            passport = null,
            schoolId = "sch-2",
            schoolName = "2-maktab",
            subdomain = "school2",
            token = "tok-2"
        )

        var list = SavedAccount.upsert(emptyList(), acc1)
        list = SavedAccount.upsert(list, acc2)
        assertEquals(2, list.size)

        val updatedAcc1 = acc1.copy(token = "tok-1-refreshed", lastSeenAnnouncementId = 19)
        list = SavedAccount.upsert(list, updatedAcc1)
        assertEquals(2, list.size)
        assertEquals("tok-1-refreshed", list.first { it.accountKey == key1 }.token)
        assertEquals(19, list.first { it.accountKey == key1 }.lastSeenAnnouncementId)

        val afterRemove = SavedAccount.remove(list, key1)
        assertEquals(1, afterRemove.size)
        assertEquals(key2, afterRemove.single().accountKey)
    }

    @Test
    fun `buildGamesSsoBundle encodes valid SSO hash and localStorage script with JWT school_id fallback`() {
        val jwtHeader = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray(Charsets.UTF_8))
        val jwtPayload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("""{"user_id":42,"school_id":"uuid-from-jwt-99"}""".toByteArray(Charsets.UTF_8))
        val fakeJwt = "$jwtHeader.$jwtPayload.sig"

        assertEquals("uuid-from-jwt-99", SessionManager.extractSchoolIdFromJwt(fakeJwt))

        val account = SavedAccount(
            accountKey = "school1:42",
            userId = 42,
            firstName = "Ali",
            lastName = "Valiyev",
            role = "PARENT",
            passport = "AA1234567",
            schoolId = "",
            schoolName = "1-maktab",
            subdomain = "school1",
            token = fakeJwt,
            refreshToken = "refresh-tok-1"
        )

        val bundle = buildGamesSsoBundle(account = account, selectedChildId = 101)
        assertTrue(bundle.targetUrl.startsWith("https://games.farzandim-edu.uz/#sso="))

        val encodedHash = bundle.targetUrl.substringAfter("#sso=")
        val base64Str = URLDecoder.decode(encodedHash, "UTF-8")
        val decodedJson = String(Base64.getDecoder().decode(base64Str), Charsets.UTF_8)

        val map = Gson().fromJson<Map<String, Any>>(decodedJson, Map::class.java)
        assertEquals(fakeJwt, map["token"])
        assertEquals("refresh-tok-1", map["refresh_token"])
        assertEquals("uuid-from-jwt-99", map["school_id"])
        assertEquals("school1.farzandim-edu.uz", map["origin_host"])
        assertEquals(101.0, (map["child_id"] as Number).toDouble(), 0.001)

        @Suppress("UNCHECKED_CAST")
        val user = map["user"] as Map<String, Any>
        assertEquals("Ali", user["first_name"])
        assertEquals("Valiyev", user["last_name"])
        assertEquals("school1", user["school_subdomain"])

        assertTrue(bundle.localStorageScript.contains("games_token"))
        assertTrue(bundle.localStorageScript.contains("games_school_id"))
        assertTrue(bundle.localStorageScript.contains("uuid-from-jwt-99"))
        assertTrue(bundle.localStorageScript.contains("games_user"))
        assertTrue(bundle.localStorageScript.contains("games_selected_child_id"))
        assertTrue(bundle.localStorageScript.contains("101"))
    }

    @Test
    fun `normalizePublicUsername and buildGamesSsoBundle support public games-only account`() {
        assertEquals("ali_01", normalizePublicUsername("  Ali_01!@#  "))
        assertEquals("jasur.uz-7", normalizePublicUsername("JASUR.uz-7"))

        val publicAccount = SavedAccount(
            accountKey = SavedAccount.buildKey(SavedAccount.PUBLIC_SCHOOL_ID, 77),
            userId = 77,
            firstName = "Ali",
            lastName = "Valiyev",
            role = SavedAccount.PUBLIC_GAME_ROLE,
            passport = null,
            username = "ali_01",
            schoolId = SavedAccount.PUBLIC_SCHOOL_ID,
            schoolName = "Farzandim Games",
            subdomain = SavedAccount.PUBLIC_SCHOOL_ID,
            token = "pub-jwt-tok",
            refreshToken = "pub-ref-tok"
        )
        assertTrue(publicAccount.isPublicGamesOnly)
        assertEquals("public:77", publicAccount.accountKey)

        val bundle = buildGamesSsoBundle(
            account = publicAccount,
            selectedChildId = 77,
            fallbackSchoolId = SavedAccount.PUBLIC_SCHOOL_ID
        )
        val encodedHash = bundle.targetUrl.substringAfter("#sso=")
        val decodedJson = String(Base64.getDecoder().decode(URLDecoder.decode(encodedHash, "UTF-8")), Charsets.UTF_8)
        val map = Gson().fromJson<Map<String, Any>>(decodedJson, Map::class.java)
        assertEquals("public", map["school_id"])
        assertEquals("games.farzandim-edu.uz", map["origin_host"])
        assertEquals(77.0, (map["child_id"] as Number).toDouble(), 0.001)

        @Suppress("UNCHECKED_CAST")
        val user = map["user"] as Map<String, Any>
        assertEquals("PUBLIC_GAME", user["role"])
        assertEquals("ali_01", user["username"])
        assertEquals("Farzandim Games", user["school_name"])
    }

    @Test
    fun `GlobalChildDto isSchoolLinked and GlobalAuthResponse deserialize cleanly`() {
        val gamesOnly = GlobalChildDto(
            id = "gc-1",
            firstName = "Aziz",
            lastName = "Karimov",
            source = "PUBLIC_GAMES",
            publicGamesStudentId = 1001L,
            schoolId = null,
            schoolStudentId = null
        )
        assertFalse(gamesOnly.isSchoolLinked)

        val schoolLinked = GlobalChildDto(
            id = "gc-2",
            firstName = "Madina",
            lastName = "Karimova",
            source = "SCHOOL",
            schoolId = "school-uuid-1",
            schoolStudentId = 55
        )
        assertTrue(schoolLinked.isSchoolLinked)

        val rawJson = """
            {
              "token": "global-jwt",
              "refresh_token": "global-refresh",
              "user": {
                "id": "u-1",
                "email": "parent@gmail.com",
                "first_name": "Akmal",
                "last_name": "Karimov",
                "avatar_url": "https://example.com/a.png"
              },
              "children": [
                {
                  "id": "gc-1",
                  "first_name": "Aziz",
                  "last_name": "Karimov",
                  "full_name": "Aziz Karimov",
                  "grade_level": 4,
                  "source": "PUBLIC_GAMES",
                  "public_games_student_id": 1000001,
                  "share_key": "ABCD-2345"
                }
              ],
              "linked_schools": [
                {
                  "school_id": "sch-1",
                  "school_name": "1-maktab",
                  "subdomain": "maktab1",
                  "tenant_parent_id": 12
                }
              ],
              "pending_merge_suggestions": [
                {
                  "global_child_id": "gc-1",
                  "public_games_student_id": 1000001,
                  "child_full_name": "Aziz Karimov",
                  "child_grade_level": 4,
                  "child_xp": 240,
                  "child_level": 3,
                  "school_id": "sch-1",
                  "school_name": "1-maktab",
                  "school_student_id": 88,
                  "school_student_name": "Azizbek Karimov",
                  "school_class_name": "4-A",
                  "similarity": 0.92
                }
              ]
            }
        """.trimIndent()

        val parsed = Gson().fromJson(rawJson, GlobalAuthResponse::class.java)
        assertEquals("global-jwt", parsed.token)
        assertEquals("parent@gmail.com", parsed.user.email)
        assertEquals(1, parsed.children.size)
        assertFalse(parsed.children.first().isSchoolLinked)
        assertEquals("ABCD-2345", parsed.children.first().shareKey)
        assertEquals(1, parsed.linkedSchools.size)
        assertEquals("maktab1", parsed.linkedSchools.first().subdomain)
        assertEquals(1, parsed.pendingMergeSuggestions.size)
        assertEquals(240, parsed.pendingMergeSuggestions.first().childXp)
        assertEquals(0.92, parsed.pendingMergeSuggestions.first().similarity, 0.001)
    }
}

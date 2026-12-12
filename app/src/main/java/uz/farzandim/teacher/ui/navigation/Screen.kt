package uz.farzandim.teacher.ui.navigation

import android.net.Uri

sealed class Screen(val route: String) {
    object Main : Screen("main")
    object LessonPlans : Screen("lesson_plans")
    object UnapprovedGrades : Screen("unapproved_grades")
    object Students : Screen("students")
    object Parents : Screen("parents")
    object Feedback : Screen("feedback")
    object Announcements : Screen("announcements")
    object Clubs : Screen("clubs")
    object Reading : Screen("reading")
    object PhotoRoster : Screen("photo_roster")
    object Reports : Screen("reports")
    object Settings : Screen("settings")
    object Updates : Screen("updates")
    object ChangePassword : Screen("change_password")
    object ChangePin : Screen("change_pin")

    object Comment : Screen("comment/{gradeId}/{studentName}/{className}/{subjectName}/{date}") {
        fun createRoute(
            gradeId: String,
            studentName: String,
            className: String,
            subjectName: String,
            date: String
        ): String {
            val encStudent = Uri.encode(studentName)
            val encClass = Uri.encode(className)
            val encSubject = Uri.encode(subjectName)
            return "comment/$gradeId/$encStudent/$encClass/$encSubject/$date"
        }
    }

    object RemoteGradeChat : Screen("remote_grade_chat/{remoteGradeId}/{studentName}/{className}/{subjectName}/{gradeValue}/{date}") {
        fun createRoute(
            remoteGradeId: Int,
            studentName: String,
            className: String,
            subjectName: String,
            gradeValue: String,
            date: String
        ): String {
            return "remote_grade_chat/$remoteGradeId/${Uri.encode(studentName)}/${Uri.encode(className)}/${Uri.encode(subjectName)}/${Uri.encode(gradeValue)}/${Uri.encode(date)}"
        }
    }

    object MenuComment : Screen("menu_comment/{menuDate}/{parentId}/{parentName}") {
        fun createRoute(menuDate: String, parentId: Int, parentName: String): String {
            return "menu_comment/${Uri.encode(menuDate)}/$parentId/${Uri.encode(parentName)}"
        }
    }
}

package uz.farzandim.teacher.util

fun resolveMediaUrl(baseUrl: String, path: String?): String? {
    val clean = path?.trim()
    if (clean.isNullOrBlank()) return null
    if (clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true)) {
        return clean
    }
    return "${baseUrl.trimEnd('/')}/${clean.trimStart('/')}"
}

package com.example.util

/**
 * Keeps infrastructure identifiers and raw backend diagnostics out of user-visible UI.
 * Detailed exceptions should be logged locally/server-side, never rendered directly.
 */
fun safeUserErrorMessage(raw: String?, fallback: String = "Something went wrong. Please try again."): String {
    val value = raw?.trim().orEmpty()
    if (value.isBlank()) return fallback
    val lower = value.lowercase()
    val sensitiveMarkers = listOf(
        "firestore.googleapis.com", "firebaseio.com", "firebasestorage.googleapis.com",
        "projects/", "/databases/", "/documents/", "permission_denied",
        "com.google.firebase", "com.example.", "sumanraj", "vibeplay-anshu",
        "github.com/", "cloudflare", "stacktrace", "exception:"
    )
    if (sensitiveMarkers.any(lower::contains)) return fallback
    if (Regex("""https?://|(?:^|\s)[A-Za-z0-9_-]+/[A-Za-z0-9_.-]+(?:\s|$)""").containsMatchIn(value)) return fallback
    return value.take(220)
}

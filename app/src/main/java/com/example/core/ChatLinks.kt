package com.example.core

import java.net.URI
import java.net.URLEncoder

/**
 * Links for the chat button, the same rules as the website's chat widget (lib/chat-links.ts).
 * Plain Kotlin, so it can be unit tested without Android.
 */
object ChatLinks {

    /** Same result as JavaScript's encodeURIComponent for the text we send. */
    fun encode(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    /**
     * Digits only, in international form without "+" or "00", as wa.me expects.
     * Egyptian local numbers ("01012345678") get the country code added.
     */
    fun whatsappNumber(raw: String?): String {
        var digits = raw.orEmpty().filter { it in '0'..'9' }
        if (digits.startsWith("00")) digits = digits.drop(2)
        if (Regex("^0\\d{10}$").matches(digits)) digits = "2$digits"
        return digits
    }

    /** The wa.me link that opens a chat with the store, or null when no usable number is set. */
    fun whatsappUrl(number: String?, message: String, pageUrl: String, pageLabel: String): String? {
        val digits = whatsappNumber(number)
        if (digits.length < 8) return null
        val parts = mutableListOf(message.trim())
        if (pageUrl.isNotBlank()) parts += "$pageLabel $pageUrl"
        return "https://wa.me/$digits?text=${encode(parts.joinToString("\n\n"))}"
    }

    private val facebookHosts = setOf(
        "facebook.com", "www.facebook.com", "m.facebook.com", "web.facebook.com", "fb.com", "www.fb.com"
    )

    /** First path segments that are Facebook sections, not the page's own name. */
    private val facebookSections = setOf("pages", "people", "p", "profile.php", "share", "groups", "public")

    /**
     * The page name or numeric ID that m.me needs, taken from the Facebook page address saved in the
     * store settings. Null when the address is not a Facebook page link.
     */
    fun messengerHandle(facebookUrl: String?): String? {
        val raw = facebookUrl?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val uri = runCatching { URI(if (Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(raw)) raw else "https://$raw") }
            .getOrNull() ?: return null
        if (uri.host?.lowercase() !in facebookHosts) return null

        val idParam = uri.rawQuery.orEmpty().split("&")
            .firstOrNull { it.startsWith("id=") }?.removePrefix("id=")
        if (idParam != null && Regex("^\\d{5,}$").matches(idParam)) return idParam

        val segments = uri.path.orEmpty().split("/").filter { it.isNotEmpty() }
        if (segments.isEmpty()) return null

        if (segments[0].lowercase() in facebookSections) {
            // A numeric ID at the end of the path, on its own or after a dash.
            for (segment in segments.reversed()) {
                Regex("(?:^|-)(\\d{8,})$").find(segment)?.let { return it.groupValues[1] }
            }
            return null
        }
        return segments[0].takeIf { Regex("^[A-Za-z0-9.\\-_]+$").matches(it) }
    }

    fun messengerUrl(facebookUrl: String?): String? =
        messengerHandle(facebookUrl)?.let { "https://m.me/${encode(it)}" }
}

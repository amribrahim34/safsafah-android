package com.example.core

/**
 * Share links, the same ones the website's share buttons use (lib/share.ts).
 * Plain Kotlin, so it can be unit tested without Android.
 */
object ShareLinks {

    enum class Network { WHATSAPP, TELEGRAM, FACEBOOK, X }

    /** A link that opens the network's own share screen with the page already filled in. */
    fun href(network: Network, url: String, title: String): String {
        val u = ChatLinks.encode(url)
        val text = ChatLinks.encode(title)
        return when (network) {
            Network.WHATSAPP ->
                "https://wa.me/?text=${ChatLinks.encode(if (title.isNotBlank()) "$title\n$url" else url)}"
            Network.TELEGRAM -> "https://t.me/share/url?url=$u&text=$text"
            Network.FACEBOOK -> "https://www.facebook.com/sharer/sharer.php?u=$u"
            Network.X -> "https://twitter.com/intent/tweet?text=$text&url=$u"
        }
    }

    /** What goes in a plain "share via..." message: the title, then the link. */
    fun plainText(url: String, title: String): String = if (title.isNotBlank()) "$title\n$url" else url
}

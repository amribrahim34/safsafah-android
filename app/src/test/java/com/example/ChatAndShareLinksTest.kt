package com.example

import com.example.core.AppLanguage
import com.example.core.ChatLinks
import com.example.core.ShareLinks
import com.example.core.formatPrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The chat and share links must match what the website builds (lib/chat-links.ts, lib/share.ts). */
class ChatAndShareLinksTest {

    @Test
    fun `egyptian local numbers get the country code`() {
        assertEquals("201012345678", ChatLinks.whatsappNumber("01012345678"))
        assertEquals("201012345678", ChatLinks.whatsappNumber("+20 101 234 5678"))
        assertEquals("201012345678", ChatLinks.whatsappNumber("00201012345678"))
        assertEquals("", ChatLinks.whatsappNumber(null))
    }

    @Test
    fun `whatsapp link carries the message and the page`() {
        val url = ChatLinks.whatsappUrl("01012345678", "Hello", "https://safsafah.com/en/product/x", "Page link:")
        assertEquals(
            "https://wa.me/201012345678?text=Hello%0A%0APage%20link%3A%20https%3A%2F%2Fsafsafah.com%2Fen%2Fproduct%2Fx",
            url
        )
    }

    @Test
    fun `whatsapp link without a page sends only the message`() {
        assertEquals("https://wa.me/201012345678?text=Hi", ChatLinks.whatsappUrl("01012345678", " Hi ", "", "Page link:"))
    }

    @Test
    fun `no usable number gives no whatsapp link`() {
        assertNull(ChatLinks.whatsappUrl("123", "Hi", "", ""))
        assertNull(ChatLinks.whatsappUrl(null, "Hi", "", ""))
    }

    @Test
    fun `arabic text is percent encoded`() {
        val url = ChatLinks.whatsappUrl("01012345678", "مرحبا", "", "")!!
        assertTrue(url.endsWith("?text=%D9%85%D8%B1%D8%AD%D8%A8%D8%A7"))
    }

    @Test
    fun `messenger handle comes from the facebook page address`() {
        assertEquals("safsafah", ChatLinks.messengerHandle("https://www.facebook.com/safsafah"))
        assertEquals("safsafah", ChatLinks.messengerHandle("facebook.com/safsafah/"))
        assertEquals("1000123", ChatLinks.messengerHandle("https://facebook.com/profile.php?id=1000123"))
        assertEquals("615512345", ChatLinks.messengerHandle("https://facebook.com/people/Safsafah/615512345"))
        assertEquals("615512345", ChatLinks.messengerHandle("https://facebook.com/p/Safsafah-615512345/"))
        assertNull(ChatLinks.messengerHandle("https://instagram.com/safsafah"))
        assertNull(ChatLinks.messengerHandle("https://facebook.com/groups/"))
        assertNull(ChatLinks.messengerHandle(""))
        assertNull(ChatLinks.messengerHandle(null))
    }

    @Test
    fun `messenger link`() {
        assertEquals("https://m.me/safsafah", ChatLinks.messengerUrl("https://facebook.com/safsafah"))
        assertNull(ChatLinks.messengerUrl("https://example.com/safsafah"))
    }

    @Test
    fun `share links open each network's share screen`() {
        val url = "https://safsafah.com/ar/product/x"
        assertEquals(
            "https://wa.me/?text=Title%0Ahttps%3A%2F%2Fsafsafah.com%2Far%2Fproduct%2Fx",
            ShareLinks.href(ShareLinks.Network.WHATSAPP, url, "Title")
        )
        assertEquals(
            "https://t.me/share/url?url=https%3A%2F%2Fsafsafah.com%2Far%2Fproduct%2Fx&text=Title",
            ShareLinks.href(ShareLinks.Network.TELEGRAM, url, "Title")
        )
        assertEquals(
            "https://www.facebook.com/sharer/sharer.php?u=https%3A%2F%2Fsafsafah.com%2Far%2Fproduct%2Fx",
            ShareLinks.href(ShareLinks.Network.FACEBOOK, url, "Title")
        )
        assertEquals(
            "https://twitter.com/intent/tweet?text=Title&url=https%3A%2F%2Fsafsafah.com%2Far%2Fproduct%2Fx",
            ShareLinks.href(ShareLinks.Network.X, url, "Title")
        )
        assertEquals("https://wa.me/?text=https%3A%2F%2Fa.b", ShareLinks.href(ShareLinks.Network.WHATSAPP, "https://a.b", ""))
    }

    @Test
    fun `plain share text is the title then the link`() {
        assertEquals("Title\nhttps://a.b", ShareLinks.plainText("https://a.b", "Title"))
        assertEquals("https://a.b", ShareLinks.plainText("https://a.b", ""))
    }

    @Test
    fun `prices use the digits 0 to 9 in both languages`() {
        val before = AppLanguage.isArabic
        try {
            for (arabic in listOf(true, false)) {
                AppLanguage.isArabic = arabic
                val price = formatPrice(1250.0)
                assertTrue("$price has 0-9 digits", price.any { it in '0'..'9' })
                assertFalse("$price has Arabic-Indic digits", price.any { it in '٠'..'٩' })
            }
        } finally {
            AppLanguage.isArabic = before
        }
    }
}

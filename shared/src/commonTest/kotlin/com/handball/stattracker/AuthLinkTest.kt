package com.handball.stattracker

import com.handball.stattracker.repository.AuthLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthLinkTest {

    private val base = "https://mbramekamp.github.io/harzlytics/"

    @Test
    fun recoveryLinkFromFragment() {
        val link = assertIs<AuthLink.Session>(
            AuthLink.parse("$base#access_token=abc.def&expires_at=1700000000&expires_in=3600&refresh_token=r1&token_type=bearer&type=recovery")
        )
        assertTrue(link.isRecovery)
        assertEquals("abc.def", link.accessToken)
        assertEquals("r1", link.refreshToken)
        assertEquals(1_700_000_000L, link.expiresAtEpochSeconds)
        assertEquals(3600L, link.expiresInSeconds)
    }

    @Test
    fun signupLinkIsNoRecovery() {
        val link = assertIs<AuthLink.Session>(AuthLink.parse("$base#access_token=a&refresh_token=r&type=signup"))
        assertEquals("signup", link.type)
        assertEquals(false, link.isRecovery)
    }

    @Test
    fun expiredLinkFromFragmentOrQuery() {
        val fragment = AuthLink.parse("$base#error=access_denied&error_code=otp_expired&error_description=Email+link+is+invalid+or+has+expired")
        assertEquals(AuthLink.Failed("otp_expired"), fragment)
        assertTrue(assertIs<AuthLink.Failed>(fragment).message.contains("abgelaufen"))
        assertEquals(AuthLink.Failed("access_denied"), AuthLink.parse("$base?error=access_denied"))
        assertTrue(AuthLink.Failed("access_denied").message.contains("neuen"))
    }

    @Test
    fun percentEncodedValues() {
        val link = assertIs<AuthLink.Session>(AuthLink.parse("$base#access_token=a%2Bb%3D&refresh_token=%C3%A4&type=recovery"))
        assertEquals("a+b=", link.accessToken)
        assertEquals("ä", link.refreshToken)
    }

    @Test
    fun normalAddressesHaveNoLink() {
        assertNull(AuthLink.parse(base))
        assertNull(AuthLink.parse("$base#"))
        assertNull(AuthLink.parse("$base?utm_source=x"))
        assertNull(AuthLink.parse("$base#access_token=only"))
    }

    @Test
    fun pageAddressDropsQueryAndFragment() {
        assertEquals(base, AuthLink.pageAddress("$base?x=1#access_token=a"))
        assertEquals(base, AuthLink.pageAddress(base))
    }

    @Test
    fun codeLinksFromMailTemplate() {
        assertEquals(AuthLink.Code("email", "abc123"), AuthLink.parse("$base?token_hash=abc123&type=email"))
        val reset = assertIs<AuthLink.Code>(AuthLink.parse("$base?token_hash=xyz&type=recovery"))
        assertTrue(reset.isRecovery)
        assertEquals(AuthLink.Code("email", "h"), AuthLink.parse("$base?token_hash=h"))
    }
}

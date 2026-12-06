package com.handball.stattracker

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.handball.stattracker.repository.AuthLink
import com.handball.stattracker.ui.HandballApp

private fun currentAddress(): String = js("window.location.href")
private fun replaceAddress(address: String): Unit = js("window.history.replaceState(null, '', address)")

/** Einstieg der Web-Version: zeichnet die App in die ganze Browserseite (index.html). */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val address = currentAddress()
    // Token aus Mail-Links nicht in Adresszeile und Verlauf stehen lassen
    if (AuthLink.parse(address) != null) replaceAddress(AuthLink.pageAddress(address))
    ComposeViewport {
        HandballApp(webAddress = address)
    }
}

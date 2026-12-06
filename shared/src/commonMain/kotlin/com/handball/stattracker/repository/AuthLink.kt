package com.handball.stattracker.repository

/**
 * Was ein Link aus einer Supabase-Mail (E-Mail-Bestätigung, Passwort-Reset) beim Öffnen der
 * Web-App mitbringt: Supabase hängt Token oder Fehler hinter `#` (manchmal auch `?`) an.
 */
sealed interface AuthLink {
    data class Session(
        val type: String,
        val accessToken: String,
        val refreshToken: String,
        val expiresAtEpochSeconds: Long?,
        val expiresInSeconds: Long?
    ) : AuthLink {
        val isRecovery: Boolean get() = type == "recovery"
    }

    /**
     * Link aus einer Mail-Vorlage mit `{{ .TokenHash }}`: Erst die App löst den Code bei Supabase
     * ein. So verbrauchen Link-Vorschauen und Mail-Scanner ihn nicht, und `redirect_to` spielt keine Rolle.
     */
    data class Code(val type: String, val tokenHash: String) : AuthLink {
        val isRecovery: Boolean get() = type == "recovery"
    }

    data class Failed(val code: String) : AuthLink {
        val message: String
            get() = if (code == "otp_expired") {
                "Der Link ist abgelaufen oder wurde schon benutzt. Bitte fordere einen neuen an."
            } else {
                "Der Link konnte nicht verwendet werden. Bitte fordere einen neuen an."
            }
    }

    companion object {
        /** Liest einen Auth-Link aus der Adresse; null, wenn die Adresse keinen enthält. */
        fun parse(url: String): AuthLink? {
            val query = url.substringBefore('#').substringAfter('?', "")
            val fragment = url.substringAfter('#', "")
            val params = decodeParams(query) + decodeParams(fragment)
            val error = params["error_code"] ?: params["error"]
            if (!error.isNullOrBlank()) return Failed(error)
            params["token_hash"]?.takeIf { it.isNotBlank() }?.let { hash ->
                return Code(type = params["type"]?.takeIf { it.isNotBlank() } ?: "email", tokenHash = hash)
            }
            val access = params["access_token"]?.takeIf { it.isNotBlank() } ?: return null
            val refresh = params["refresh_token"]?.takeIf { it.isNotBlank() } ?: return null
            return Session(
                type = params["type"].orEmpty(),
                accessToken = access,
                refreshToken = refresh,
                expiresAtEpochSeconds = params["expires_at"]?.toLongOrNull(),
                expiresInSeconds = params["expires_in"]?.toLongOrNull()
            )
        }

        /** Adresse der Seite ohne `?…` und `#…` (Ziel für die Links in den Mails). */
        fun pageAddress(url: String): String = url.substringBefore('#').substringBefore('?')

        private fun decodeParams(part: String): Map<String, String> =
            part.split('&').filter { '=' in it }.associate {
                percentDecode(it.substringBefore('=')) to percentDecode(it.substringAfter('='))
            }

        private fun percentDecode(text: String): String {
            val bytes = ArrayList<Byte>(text.length)
            var i = 0
            while (i < text.length) {
                val c = text[i]
                when {
                    c == '+' -> { bytes.add(' '.code.toByte()); i++ }
                    c == '%' && i + 2 < text.length && text.substring(i + 1, i + 3).toIntOrNull(16) != null -> {
                        bytes.add(text.substring(i + 1, i + 3).toInt(16).toByte()); i += 3
                    }
                    else -> { c.toString().encodeToByteArray().forEach(bytes::add); i++ }
                }
            }
            return bytes.toByteArray().decodeToString()
        }
    }
}

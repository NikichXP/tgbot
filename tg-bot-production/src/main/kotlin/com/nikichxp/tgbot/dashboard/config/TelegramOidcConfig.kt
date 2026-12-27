package com.nikichxp.tgbot.dashboard.config

import com.nimbusds.jose.jwk.source.JWKSource
import com.nimbusds.jose.jwk.source.JWKSourceBuilder
import com.nimbusds.jose.proc.SecurityContext
import com.nimbusds.jose.util.Resource
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.zip.GZIPInputStream

@Configuration
class TelegramOidcConfig {

    @Bean
    fun telegramJwkSource(): JWKSource<SecurityContext> =
        JWKSourceBuilder.create<SecurityContext>(
            URI(JWKS_URL).toURL(),
            ::fetchJwkSet
        )
            .retrying(true)
            .build()

    companion object {
        const val ISSUER = "https://oauth.telegram.org"
        const val JWKS_URL = "https://oauth.telegram.org/.well-known/jwks.json"
        private const val TIMEOUT_MS = 5_000
        private const val MAX_SIZE_BYTES = 64 * 1024

        internal fun fetchJwkSet(url: URL): Resource {
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            return connection.inputStream.use { raw ->
                val body = if (connection.contentEncoding.equals("gzip", ignoreCase = true)) GZIPInputStream(raw) else raw
                val bytes = body.readNBytes(MAX_SIZE_BYTES + 1)
                if (bytes.size > MAX_SIZE_BYTES) throw IOException("JWK set is larger than $MAX_SIZE_BYTES bytes")
                Resource(bytes.decodeToString(), connection.contentType)
            }
        }
    }
}

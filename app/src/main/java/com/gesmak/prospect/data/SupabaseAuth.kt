package com.gesmak.prospect.data

import com.gesmak.prospect.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class SupabaseAuth(
    private val baseUrl: String = BuildConfig.SUPABASE_URL,
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    data class AuthResult(
        val ok: Boolean,
        val session: SessionData? = null,
        val error: String? = null,
    )

    fun signIn(login: String, password: String): AuthResult {
        if (login.isBlank() || password.isBlank()) {
            return AuthResult(false, error = "Identifiant et mot de passe requis.")
        }
        val email = toAuthEmail(login)
        val body = JSONObject()
            .put("email", email)
            .put("password", password)
            .toString()
            .toRequestBody("application/json".toMediaType())

        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/auth/v1/token?grant_type=password")
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $anonKey")
            .addHeader("Content-Type", "application/json")
            .post(body)
            .build()

        return try {
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return AuthResult(false, error = parseError(text, resp.code))
                }
                val json = JSONObject(text)
                val access = json.optString("access_token")
                if (access.isBlank()) return AuthResult(false, error = "Réponse d'authentification invalide.")
                val user = json.optJSONObject("user")
                AuthResult(
                    ok = true,
                    session = SessionData(
                        accessToken = access,
                        refreshToken = json.optString("refresh_token"),
                        email = user?.optString("email").orEmpty().ifBlank { email },
                        userId = user?.optString("id").orEmpty(),
                    ),
                )
            }
        } catch (e: Exception) {
            AuthResult(false, error = friendlyNetworkError(e))
        }
    }

    fun signUp(login: String, password: String, fullName: String): AuthResult {
        if (login.isBlank() || password.length < 6 || fullName.isBlank()) {
            return AuthResult(false, error = "Nom, téléphone/e-mail et mot de passe (6+ car.) requis.")
        }
        val email = toAuthEmail(login)
        val meta = JSONObject()
            .put("full_name", fullName.trim())
            .put("login", login.trim())
            .put("app", "gesmak_prospect")
        val body = JSONObject()
            .put("email", email)
            .put("password", password)
            .put("data", meta)
            .toString()
            .toRequestBody("application/json".toMediaType())

        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/auth/v1/signup")
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $anonKey")
            .addHeader("Content-Type", "application/json")
            .post(body)
            .build()

        return try {
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return AuthResult(false, error = parseError(text, resp.code))
                }
                val json = JSONObject(text)
                val access = json.optString("access_token")
                if (access.isNotBlank()) {
                    val user = json.optJSONObject("user")
                    return AuthResult(
                        ok = true,
                        session = SessionData(
                            accessToken = access,
                            refreshToken = json.optString("refresh_token"),
                            email = user?.optString("email").orEmpty().ifBlank { email },
                            userId = user?.optString("id").orEmpty(),
                        ),
                    )
                }
                // Si la session n'est pas renvoyée directement, tenter la connexion immédiate
                signIn(login, password)
            }
        } catch (e: Exception) {
            AuthResult(false, error = friendlyNetworkError(e))
        }
    }

    fun refreshSession(refreshToken: String): AuthResult {
        if (refreshToken.isBlank()) return AuthResult(false, error = "Session expirée")
        val body = JSONObject().put("refresh_token", refreshToken).toString()
            .toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/auth/v1/token?grant_type=refresh_token")
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $anonKey")
            .addHeader("Content-Type", "application/json")
            .post(body)
            .build()
        return try {
            client.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return AuthResult(false, error = "Session expirée")
                val json = JSONObject(text)
                val access = json.optString("access_token")
                if (access.isBlank()) return AuthResult(false, error = "Session expirée")
                val user = json.optJSONObject("user")
                AuthResult(
                    ok = true,
                    session = SessionData(
                        accessToken = access,
                        refreshToken = json.optString("refresh_token").ifBlank { refreshToken },
                        email = user?.optString("email").orEmpty(),
                        userId = user?.optString("id").orEmpty(),
                    ),
                )
            }
        } catch (e: Exception) {
            AuthResult(false, error = friendlyNetworkError(e))
        }
    }

    companion object {
        fun toAuthEmail(login: String): String {
            val v = login.trim().lowercase()
            if (v.contains("@")) return v
            val digits = v.filter { it.isDigit() }
            if (digits.length >= 8) {
                var d = digits
                if (d.startsWith("00")) d = d.drop(2)
                if (d.startsWith("225") && d.length >= 12) d = d.drop(3)
                if (d.length == 9) d = "0$d"
                return "$d@maquis.local"
            }
            return "${v.replace(Regex("[^a-z0-9._-]"), "")}@maquis.local"
        }

        fun isNetworkError(e: Throwable?): Boolean {
            var cur = e
            var depth = 0
            while (cur != null && depth < 5) {
                if (cur is UnknownHostException || cur is ConnectException ||
                    cur is SocketTimeoutException || cur is java.net.SocketException ||
                    cur is javax.net.ssl.SSLException
                ) return true
                cur = cur.cause
                depth++
            }
            return false
        }

        fun friendlyNetworkError(e: Throwable?): String {
            if (isNetworkError(e)) return "Connexion Internet indisponible — mode hors-ligne actif."
            return e?.message?.takeIf { it.isNotBlank() } ?: "Erreur réseau."
        }

        private fun parseError(text: String, code: Int): String {
            return try {
                val o = JSONObject(text)
                val raw = o.optString("error_description")
                    .ifBlank { o.optString("msg") }
                    .ifBlank { o.optString("message") }
                    .ifBlank { o.optString("error") }
                when {
                    raw.contains("Invalid login", true) -> "Identifiant ou mot de passe incorrect."
                    raw.contains("already", true) -> "Ce compte existe déjà. Connectez-vous."
                    raw.isNotBlank() -> raw
                    else -> "Erreur ($code)"
                }
            } catch (_: Exception) {
                "Erreur ($code)"
            }
        }
    }
}

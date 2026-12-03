package com.phishless.app.data

import com.phishless.app.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class PairingCodeResult(
    val code: String,
    val expiresAt: String,
    val expiresInMinutes: Int,
)

data class PairingPreviewResult(
    val supervisorName: String,
    val summary: String,
    val whatIsShared: List<String>,
    val whatIsNotShared: List<String>,
    val visibilityAndControl: String,
)

data class FamilyLinkItem(
    val linkId: String,
    val myRoleInLink: String,
    val otherUserName: String,
    val status: String,
    val consentType: String,
    val consentAt: String,
    val revokedAt: String?,
)

data class AnalyzeResult(
    val verdict: String,
    val confidence: Int,
    val scamType: String?,
    val redFlags: List<String>,
    val explanationEn: String,
    val explanationHi: String,
    val advice: String,
    val eventSaved: Boolean,
    val eventId: String?,
)

class ApiClient {

    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    /**
     * 1) Signs in with Supabase Auth using the public anon key.
     * 2) Calls our FastAPI GET /me endpoint with the access token to fetch the verified role.
     */
    fun signIn(email: String, password: String, backendUrl: String): Result<UserSession> {
        val supabaseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()

        if (supabaseUrl.isBlank() || anonKey.isBlank()) {
            return Result.failure(
                IllegalStateException("SUPABASE_URL or SUPABASE_ANON_KEY missing in android/local.properties")
            )
        }

        return try {
            val authBody = JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .toString()
                .toRequestBody(jsonMedia)

            val authReq = Request.Builder()
                .url("$supabaseUrl/auth/v1/token?grant_type=password")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(authBody)
                .build()

            val (accessToken, refreshToken) = http.newCall(authReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = parseErrorMessage(raw) ?: "Sign-in failed (${resp.code})"
                    return Result.failure(IllegalArgumentException(msg))
                }
                val json = JSONObject(raw)
                val access = json.optString("access_token", "")
                val refresh = json.optString("refresh_token", "")
                if (access.isBlank()) {
                    return Result.failure(IllegalStateException("No access token returned by Supabase."))
                }
                access to refresh
            }

            fetchProfile(accessToken, refreshToken, backendUrl)
        } catch (e: IOException) {
            Result.failure(
                IOException("Network error. Check internet and backend URL ($backendUrl).", e)
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun fetchProfile(
        accessToken: String,
        refreshToken: String,
        backendUrl: String,
    ): Result<UserSession> = try {
        val meReq = Request.Builder()
            .url("${backendUrl.trimEnd('/')}/me")
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()

        http.newCall(meReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val msg = parseErrorMessage(raw) ?: "Backend /me failed (${resp.code})"
                return Result.failure(IllegalStateException(msg))
            }
            val json = JSONObject(raw)
            Result.success(
                UserSession(
                    accessToken = accessToken,
                    refreshToken = refreshToken,
                    userId = json.getString("id"),
                    email = json.optString("email", ""),
                    name = json.optString("name", ""),
                    role = json.getString("role"),
                    preferredLanguage = json.optString("preferred_language", "English"),
                )
            )
        }
    } catch (e: IOException) {
        Result.failure(
            IOException("Could not reach backend at $backendUrl. Check server & Settings.", e)
        )
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun checkHealth(backendUrl: String): Result<String> = try {
        val req = Request.Builder()
            .url("${backendUrl.trimEnd('/')}/health")
            .get()
            .build()
        http.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                Result.failure(IllegalStateException("HTTP ${resp.code}"))
            } else {
                val status = runCatching { JSONObject(raw).optString("status", raw) }.getOrDefault(raw)
                Result.success("Connected! /health -> $status")
            }
        }
    } catch (e: Exception) {
        Result.failure(IllegalStateException("Could not reach $backendUrl (${e.javaClass.simpleName})"))
    }

    // ── Pairing endpoints (Stage 3, Part 2) ─────────────────────────────────

    fun createPairingCode(accessToken: String, backendUrl: String): Result<PairingCodeResult> =
        try {
            val req = Request.Builder()
                .url("${backendUrl.trimEnd('/')}/pairing/code")
                .addHeader("Authorization", "Bearer $accessToken")
                .post("{}".toRequestBody(jsonMedia))
                .build()

            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return Result.failure(
                        IllegalStateException(parseErrorMessage(raw) ?: "Error (${resp.code})")
                    )
                }
                val json = JSONObject(raw)
                Result.success(
                    PairingCodeResult(
                        code = json.getString("code"),
                        expiresAt = json.getString("expires_at"),
                        expiresInMinutes = json.optInt("expires_in_minutes", 10),
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }

    fun previewPairingCode(
        accessToken: String,
        backendUrl: String,
        code: String,
    ): Result<PairingPreviewResult> = try {
        val body = JSONObject().put("code", code.trim()).toString().toRequestBody(jsonMedia)
        val req = Request.Builder()
            .url("${backendUrl.trimEnd('/')}/pairing/preview")
            .addHeader("Authorization", "Bearer $accessToken")
            .post(body)
            .build()

        http.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return Result.failure(
                    IllegalStateException(parseErrorMessage(raw) ?: "Error (${resp.code})")
                )
            }
            val json = JSONObject(raw)
            val consent = json.optJSONObject("consent")
            Result.success(
                PairingPreviewResult(
                    supervisorName = json.optString("supervisor_name", "Family Supervisor"),
                    summary = consent?.optString("summary")?.ifBlank { ConsentText.SUMMARY }
                        ?: ConsentText.SUMMARY,
                    whatIsShared = jsonArrayToList(consent?.optJSONArray("what_is_shared"))
                        .ifEmpty { ConsentText.WHAT_IS_SHARED },
                    whatIsNotShared = jsonArrayToList(consent?.optJSONArray("what_is_not_shared"))
                        .ifEmpty { ConsentText.WHAT_IS_NOT_SHARED },
                    visibilityAndControl = consent?.optString("visibility_and_control")
                        ?.ifBlank { ConsentText.VISIBILITY_AND_CONTROL }
                        ?: ConsentText.VISIBILITY_AND_CONTROL,
                )
            )
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun acceptPairingCode(
        accessToken: String,
        backendUrl: String,
        code: String,
        consentType: String,
    ): Result<String> = try {
        val body = JSONObject()
            .put("code", code.trim())
            .put("agreed", true)
            .put("consent_type", consentType)
            .toString()
            .toRequestBody(jsonMedia)

        val req = Request.Builder()
            .url("${backendUrl.trimEnd('/')}/pairing/accept")
            .addHeader("Authorization", "Bearer $accessToken")
            .post(body)
            .build()

        http.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return Result.failure(
                    IllegalStateException(parseErrorMessage(raw) ?: "Error (${resp.code})")
                )
            }
            val json = JSONObject(raw)
            Result.success(json.getString("link_id"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun listFamilyLinks(accessToken: String, backendUrl: String): Result<List<FamilyLinkItem>> =
        try {
            val req = Request.Builder()
                .url("${backendUrl.trimEnd('/')}/pairing/links")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()

            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return Result.failure(
                        IllegalStateException(parseErrorMessage(raw) ?: "Error (${resp.code})")
                    )
                }
                val arr = JSONObject(raw).optJSONArray("links") ?: JSONArray()
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            FamilyLinkItem(
                                linkId = o.getString("link_id"),
                                myRoleInLink = o.optString("my_role_in_link", ""),
                                otherUserName = o.optString("other_user_name", ""),
                                status = o.optString("status", ""),
                                consentType = o.optString("consent_type", "self"),
                                consentAt = o.optString("consent_at", ""),
                                revokedAt = if (o.isNull("revoked_at")) null else o.optString("revoked_at"),
                            )
                        )
                    }
                }
                Result.success(items)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }

    fun revokeLink(accessToken: String, backendUrl: String, linkId: String): Result<Unit> =
        try {
            val req = Request.Builder()
                .url("${backendUrl.trimEnd('/')}/pairing/links/$linkId/revoke")
                .addHeader("Authorization", "Bearer $accessToken")
                .post("{}".toRequestBody(jsonMedia))
                .build()

            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    Result.failure(
                        IllegalStateException(parseErrorMessage(raw) ?: "Error (${resp.code})")
                    )
                } else {
                    Result.success(Unit)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }

    // ── SMS Analysis & Session Refresh (Stage 3, Part 3) ────────────────────

    fun refreshSession(current: UserSession, backendUrl: String): Result<UserSession> {
        val supabaseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()
        if (supabaseUrl.isBlank() || anonKey.isBlank() || current.refreshToken.isBlank()) {
            return Result.failure(IllegalStateException("Missing refresh credentials"))
        }

        return try {
            val body = JSONObject()
                .put("refresh_token", current.refreshToken)
                .toString()
                .toRequestBody(jsonMedia)

            val req = Request.Builder()
                .url("$supabaseUrl/auth/v1/token?grant_type=refresh_token")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build()

            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return Result.failure(IllegalStateException("Token refresh failed (${resp.code})"))
                }
                val json = JSONObject(raw)
                val access = json.optString("access_token", "")
                val refresh = json.optString("refresh_token", current.refreshToken)
                if (access.isBlank()) {
                    return Result.failure(IllegalStateException("Empty refreshed token"))
                }
                Result.success(current.copy(accessToken = access, refreshToken = refresh))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun analyzeSms(
        accessToken: String,
        backendUrl: String,
        message: String,
        sender: String,
    ): Result<AnalyzeResult> = try {
        val body = JSONObject()
            .put("message", message)
            .put("sender", sender)
            .put("kind", "sms")
            .toString()
            .toRequestBody(jsonMedia)

        val req = Request.Builder()
            .url("${backendUrl.trimEnd('/')}/analyze")
            .addHeader("Authorization", "Bearer $accessToken")
            .post(body)
            .build()

        http.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return Result.failure(
                    IllegalStateException("HTTP ${resp.code}: ${parseErrorMessage(raw) ?: "Analyze failed"}")
                )
            }
            val json = JSONObject(raw)
            Result.success(
                AnalyzeResult(
                    verdict = json.optString("verdict", "suspicious"),
                    confidence = json.optInt("confidence", 50),
                    scamType = if (json.isNull("scam_type")) null else json.optString("scam_type"),
                    redFlags = jsonArrayToList(json.optJSONArray("red_flags")),
                    explanationEn = json.optString("explanation_en", ""),
                    explanationHi = json.optString("explanation_hi", ""),
                    advice = json.optString("advice", ""),
                    eventSaved = json.optBoolean("event_saved", false),
                    eventId = if (json.isNull("event_id")) null else json.optString("event_id"),
                )
            )
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i, "").trim()
                if (item.isNotBlank()) add(item)
            }
        }
    }

    private fun parseErrorMessage(raw: String): String? = runCatching {
        val obj = JSONObject(raw)
        obj.optString("error_description")
            .ifBlank { obj.optString("msg") }
            .ifBlank { obj.optString("detail") }
            .ifBlank { null }
    }.getOrNull()
}

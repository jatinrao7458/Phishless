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

data class EventItem(
    val id: String,
    val memberId: String,
    val memberName: String,
    val kind: String,
    val verdict: String,
    val originalVerdict: String?,
    val confidence: Int,
    val scamType: String?,
    val redFlags: List<String>,
    val explanationEn: String,
    val explanationHi: String,
    val reviewedAt: String?,
    val reviewNote: String?,
    val createdAt: String,
)

class ApiClient(
    private val sessionStore: SessionStore? = null,
    private val onSessionRefreshed: ((UserSession) -> Unit)? = null,
) {

    companion object {
        private val refreshLock = Any()
    }

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(55, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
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

    /**
     * Registers a new account in Supabase Auth with public anon key ONLY and signs in immediately.
     * Requires "Confirm email" to be OFF in Supabase Auth (Authentication -> Providers -> Email).
     */
    fun signUp(
        name: String,
        email: String,
        password: String,
        preferredLanguage: String,
        backendUrl: String,
    ): Result<UserSession> {
        val supabaseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
        val anonKey = BuildConfig.SUPABASE_ANON_KEY.trim()

        if (supabaseUrl.isBlank() || anonKey.isBlank()) {
            return Result.failure(
                IllegalStateException("SUPABASE_URL or SUPABASE_ANON_KEY missing in android/local.properties")
            )
        }

        return try {
            val cleanEmail = email.trim()
            val meta = JSONObject()
                .put("name", name.trim())
                .put("role", "member")
                .put("preferred_language", if (preferredLanguage.equals("Hindi", true)) "Hindi" else "English")

            val payload = JSONObject()
                .put("email", cleanEmail)
                .put("password", password)
                .put("data", meta)
                .toString()
                .toRequestBody(jsonMedia)

            val req = Request.Builder()
                .url("$supabaseUrl/auth/v1/signup")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload)
                .build()

            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = parseErrorMessage(raw) ?: "Sign-up failed (${resp.code})"
                    return Result.failure(IllegalArgumentException(msg))
                }

                val json = JSONObject(raw)
                val access = json.optString("access_token", "")
                val refresh = json.optString("refresh_token", "")
                if (access.isNotBlank()) {
                    return fetchProfile(access, refresh, backendUrl)
                }
                Result.failure(
                    IllegalStateException("Confirm email is still enabled on Supabase Auth.")
                )
            }
        } catch (e: IOException) {
            Result.failure(
                IOException("Network error while creating account.", e)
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
        runAuthenticated(
            accessToken = accessToken,
            backendUrl = backendUrl,
            buildRequest = { token ->
                Request.Builder()
                    .url("${backendUrl.trimEnd('/')}/pairing/code")
                    .addHeader("Authorization", "Bearer $token")
                    .post("{}".toRequestBody(jsonMedia))
                    .build()
            },
        ) { raw ->
            val json = JSONObject(raw)
            PairingCodeResult(
                code = json.getString("code"),
                expiresAt = json.getString("expires_at"),
                expiresInMinutes = json.optInt("expires_in_minutes", 10),
            )
        }

    fun previewPairingCode(
        accessToken: String,
        backendUrl: String,
        code: String,
    ): Result<PairingPreviewResult> = runAuthenticated(
        accessToken = accessToken,
        backendUrl = backendUrl,
        buildRequest = { token ->
            val body = JSONObject().put("code", code.trim()).toString().toRequestBody(jsonMedia)
            Request.Builder()
                .url("${backendUrl.trimEnd('/')}/pairing/preview")
                .addHeader("Authorization", "Bearer $token")
                .post(body)
                .build()
        },
    ) { raw ->
        val json = JSONObject(raw)
        val consent = json.optJSONObject("consent")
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
    }

    fun acceptPairingCode(
        accessToken: String,
        backendUrl: String,
        code: String,
        consentType: String,
    ): Result<String> = runAuthenticated(
        accessToken = accessToken,
        backendUrl = backendUrl,
        buildRequest = { token ->
            val body = JSONObject()
                .put("code", code.trim())
                .put("agreed", true)
                .put("consent_type", consentType)
                .toString()
                .toRequestBody(jsonMedia)

            Request.Builder()
                .url("${backendUrl.trimEnd('/')}/pairing/accept")
                .addHeader("Authorization", "Bearer $token")
                .post(body)
                .build()
        },
    ) { raw ->
        JSONObject(raw).getString("link_id")
    }

    fun listFamilyLinks(accessToken: String, backendUrl: String): Result<List<FamilyLinkItem>> =
        runAuthenticated(
            accessToken = accessToken,
            backendUrl = backendUrl,
            buildRequest = { token ->
                Request.Builder()
                    .url("${backendUrl.trimEnd('/')}/pairing/links")
                    .addHeader("Authorization", "Bearer $token")
                    .get()
                    .build()
            },
        ) { raw ->
            val arr = JSONObject(raw).optJSONArray("links") ?: JSONArray()
            buildList {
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
        }

    fun revokeLink(accessToken: String, backendUrl: String, linkId: String): Result<Unit> =
        runAuthenticated(
            accessToken = accessToken,
            backendUrl = backendUrl,
            buildRequest = { token ->
                Request.Builder()
                    .url("${backendUrl.trimEnd('/')}/pairing/links/$linkId/revoke")
                    .addHeader("Authorization", "Bearer $token")
                    .post("{}".toRequestBody(jsonMedia))
                    .build()
            },
        ) { }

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
    ): Result<AnalyzeResult> = runAuthenticated(
        accessToken = accessToken,
        backendUrl = backendUrl,
        defaultError = { code -> "HTTP $code: Analyze failed" },
        buildRequest = { token ->
            val body = JSONObject()
                .put("message", message)
                .put("sender", sender)
                .put("kind", "sms")
                .toString()
                .toRequestBody(jsonMedia)

            Request.Builder()
                .url("${backendUrl.trimEnd('/')}/analyze")
                .addHeader("Authorization", "Bearer $token")
                .post(body)
                .build()
        },
    ) { raw ->
        val json = JSONObject(raw)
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
    }

    // ── Device Tokens & Events (Parts 5 & 6) ────────────────────────────────

    fun registerDeviceToken(
        accessToken: String,
        backendUrl: String,
        fcmToken: String,
    ): Result<Unit> = runAuthenticated(
        accessToken = accessToken,
        backendUrl = backendUrl,
        defaultError = { code -> "Register token failed ($code)" },
        buildRequest = { token ->
            val body = JSONObject()
                .put("fcm_token", fcmToken)
                .put("platform", "android")
                .toString()
                .toRequestBody(jsonMedia)
            Request.Builder()
                .url("${backendUrl.trimEnd('/')}/devices/register-token")
                .addHeader("Authorization", "Bearer $token")
                .post(body)
                .build()
        },
    ) { }

    fun unregisterDeviceToken(
        accessToken: String,
        backendUrl: String,
        fcmToken: String,
    ): Result<Unit> = runAuthenticated(
        accessToken = accessToken,
        backendUrl = backendUrl,
        defaultError = { code -> "Unregister token failed ($code)" },
        buildRequest = { token ->
            val body = JSONObject()
                .put("fcm_token", fcmToken)
                .toString()
                .toRequestBody(jsonMedia)
            Request.Builder()
                .url("${backendUrl.trimEnd('/')}/devices/unregister-token")
                .addHeader("Authorization", "Bearer $token")
                .post(body)
                .build()
        },
    ) { }

    fun listEvents(
        accessToken: String,
        backendUrl: String,
        memberId: String? = null,
        verdict: String? = null,
        limit: Int = 30,
        offset: Int = 0,
    ): Result<List<EventItem>> = runAuthenticated(
        accessToken = accessToken,
        backendUrl = backendUrl,
        defaultError = { code -> "Failed to load events ($code)" },
        buildRequest = { token ->
            val params = buildList {
                add("limit=$limit")
                add("offset=$offset")
                if (!memberId.isNullOrBlank()) add("member_id=$memberId")
                if (!verdict.isNullOrBlank()) add("verdict=$verdict")
            }.joinToString("&")

            Request.Builder()
                .url("${backendUrl.trimEnd('/')}/events?$params")
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
        },
    ) { raw ->
        val arr = JSONObject(raw).optJSONArray("events") ?: JSONArray()
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    EventItem(
                        id = o.getString("id"),
                        memberId = o.getString("member_id"),
                        memberName = o.optString("member_name", ""),
                        kind = o.optString("kind", "sms"),
                        verdict = o.optString("verdict", "suspicious"),
                        originalVerdict = if (o.isNull("original_verdict")) null else o.optString("original_verdict"),
                        confidence = o.optInt("confidence", 50),
                        scamType = if (o.isNull("scam_type")) null else o.optString("scam_type"),
                        redFlags = jsonArrayToList(o.optJSONArray("red_flags")),
                        explanationEn = o.optString("explanation_en", ""),
                        explanationHi = o.optString("explanation_hi", ""),
                        reviewedAt = if (o.isNull("reviewed_at")) null else o.optString("reviewed_at"),
                        reviewNote = if (o.isNull("review_note")) null else o.optString("review_note"),
                        createdAt = o.optString("created_at", ""),
                    )
                )
            }
        }
    }

    fun markEventSafe(
        accessToken: String,
        backendUrl: String,
        eventId: String,
        note: String? = null,
    ): Result<Unit> = runAuthenticated(
        accessToken = accessToken,
        backendUrl = backendUrl,
        defaultError = { code -> "Failed ($code)" },
        buildRequest = { token ->
            val obj = JSONObject()
            if (!note.isNullOrBlank()) obj.put("note", note.trim())
            Request.Builder()
                .url("${backendUrl.trimEnd('/')}/events/$eventId/mark-safe")
                .addHeader("Authorization", "Bearer $token")
                .post(obj.toString().toRequestBody(jsonMedia))
                .build()
        },
    ) { }

    fun deleteEvent(
        accessToken: String,
        backendUrl: String,
        eventId: String,
    ): Result<Unit> = runAuthenticated(
        accessToken = accessToken,
        backendUrl = backendUrl,
        defaultError = { code -> "Failed ($code)" },
        buildRequest = { token ->
            Request.Builder()
                .url("${backendUrl.trimEnd('/')}/events/$eventId")
                .addHeader("Authorization", "Bearer $token")
                .delete()
                .build()
        },
    ) { }

    /**
     * Executes an authenticated request and automatically refreshes the Supabase token once on HTTP 401.
     */
    private inline fun <T> runAuthenticated(
        accessToken: String,
        backendUrl: String,
        crossinline buildRequest: (String) -> Request,
        defaultError: (Int) -> String = { code -> "Error ($code)" },
        parseSuccess: (String) -> T,
    ): Result<T> = try {
        val initialToken = sessionStore?.getSession()?.accessToken?.ifBlank { null } ?: accessToken
        http.newCall(buildRequest(initialToken)).execute().use { firstResp ->
            val firstRaw = firstResp.body?.string().orEmpty()
            if (firstResp.code == 401 && sessionStore != null) {
                val refreshedToken = refreshStoredToken(initialToken, backendUrl)
                if (refreshedToken != null) {
                    http.newCall(buildRequest(refreshedToken)).execute().use { retryResp ->
                        val retryRaw = retryResp.body?.string().orEmpty()
                        return if (retryResp.isSuccessful) {
                            Result.success(parseSuccess(retryRaw))
                        } else {
                            Result.failure(
                                IllegalStateException(
                                    parseErrorMessage(retryRaw) ?: defaultError(retryResp.code)
                                )
                            )
                        }
                    }
                }
            }

            if (firstResp.isSuccessful) {
                Result.success(parseSuccess(firstRaw))
            } else {
                Result.failure(
                    IllegalStateException(
                        parseErrorMessage(firstRaw) ?: defaultError(firstResp.code)
                    )
                )
            }
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun refreshStoredToken(failedAccessToken: String, backendUrl: String): String? {
        val store = sessionStore ?: return null
        synchronized(refreshLock) {
            val latest = store.getSession() ?: return null
            if (latest.accessToken.isNotBlank() && latest.accessToken != failedAccessToken) {
                onSessionRefreshed?.invoke(latest)
                return latest.accessToken
            }
            val refreshed = refreshSession(latest, backendUrl).getOrNull() ?: return null
            store.saveSession(refreshed)
            onSessionRefreshed?.invoke(refreshed)
            return refreshed.accessToken
        }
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

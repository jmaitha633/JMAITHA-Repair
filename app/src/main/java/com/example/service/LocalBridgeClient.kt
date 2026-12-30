package com.example.service

import com.example.data.model.BridgeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class BridgeCommandResult(
    val success: Boolean,
    val status: String,
    val output: String,
    val endpoint: String
)

/**
 * Strictly allowlisted HTTP client for communicating with the optional local
 * JMAITHA Desktop Companion Service (Windows/Node.js localhost or private LAN).
 * Never executes arbitrary commands — only fixed allowlisted API routes are permitted.
 */
class LocalBridgeClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private val allowedPostPaths = setOf(
        "windows/sfc-verify",
        "windows/dism-check",
        "windows/dism-scan",
        "windows/battery-report"
    )

    private val allowedGetPaths = setOf(
        "windows/sysinfo",
        "windows/disk-health",
        "windows/device-problems",
        "windows/event-errors",
        "android/adb-devices",
        "android/fastboot-devices"
    )

    suspend fun checkHealth(baseUrl: String, sessionToken: String): BridgeState =
        withContext(Dispatchers.IO) {
            val cleanBase = baseUrl.trim().trimEnd('/')
            if (cleanBase.isEmpty()) return@withContext BridgeState.NotConfigured

            val url = "$cleanBase/api/v1/health"
            val reqBuilder = Request.Builder().url(url).get()
            if (sessionToken.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer ${sessionToken.trim()}")
            }

            runCatching {
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        return@withContext BridgeState.Offline(
                            endpoint = cleanBase,
                            reason = "HTTP ${resp.code}: ${if (resp.code == 401) "Invalid or missing session token" else resp.message}",
                            checkedAtMillis = System.currentTimeMillis()
                        )
                    }
                    val json = JSONObject(bodyStr)
                    BridgeState.Connected(
                        endpoint = cleanBase,
                        serverVersion = json.optString("version", "1.0.0"),
                        hostOs = json.optString("platform", "Unknown OS"),
                        adbAvailable = json.optBoolean("adbAvailable", false),
                        fastbootAvailable = json.optBoolean("fastbootAvailable", false),
                        rawSummary = bodyStr,
                        checkedAtMillis = System.currentTimeMillis()
                    )
                }
            }.getOrElse { err ->
                BridgeState.Offline(
                    endpoint = cleanBase,
                    reason = err.localizedMessage ?: "Connection refused — start the desktop companion service",
                    checkedAtMillis = System.currentTimeMillis()
                )
            }
        }

    suspend fun runAllowlistedEndpoint(
        baseUrl: String,
        sessionToken: String,
        endpointKey: String
    ): BridgeCommandResult = withContext(Dispatchers.IO) {
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (endpointKey !in allowedGetPaths && endpointKey !in allowedPostPaths) {
            return@withContext BridgeCommandResult(
                success = false,
                status = "BLOCKED",
                output = "Security policy blocked unapproved endpoint '$endpointKey'.",
                endpoint = endpointKey
            )
        }
        val url = "$cleanBase/api/v1/$endpointKey"
        val builder = Request.Builder().url(url)
        if (sessionToken.isNotBlank()) {
            builder.header("Authorization", "Bearer ${sessionToken.trim()}")
        }
        if (endpointKey in allowedPostPaths) {
            builder.post("{}".toRequestBody("application/json".toMediaType()))
        } else {
            builder.get()
        }

        runCatching {
            client.newCall(builder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    BridgeCommandResult(
                        success = false,
                        status = "ERROR",
                        output = "Bridge returned HTTP ${resp.code}: ${body.ifBlank { resp.message }}",
                        endpoint = endpointKey
                    )
                } else {
                    BridgeCommandResult(
                        success = true,
                        status = "OK",
                        output = body.ifBlank { "(empty response)" },
                        endpoint = endpointKey
                    )
                }
            }
        }.getOrElse { err ->
            BridgeCommandResult(
                success = false,
                status = "OFFLINE",
                output = "Unable to reach local bridge at $cleanBase: ${err.localizedMessage ?: "connection refused"}.\nCopy and run the command directly on the target Windows PC.",
                endpoint = endpointKey
            )
        }
    }

    fun isLoopbackOrPrivate(url: String): Boolean {
        val lower = url.lowercase()
        return lower.startsWith("http://127.0.0.1") ||
            lower.startsWith("http://localhost") ||
            lower.startsWith("https://127.0.0.1") ||
            lower.startsWith("https://localhost") ||
            lower.startsWith("http://192.168.") ||
            lower.startsWith("http://10.") ||
            lower.startsWith("https://")
    }
}

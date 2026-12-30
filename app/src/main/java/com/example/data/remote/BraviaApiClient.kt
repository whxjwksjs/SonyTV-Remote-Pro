package com.example.data.remote

import com.example.data.local.SavedTvEntity
import com.example.data.model.BraviaIrcc
import com.example.data.model.ExternalInputInfo
import com.example.data.model.InstalledTvApp
import com.example.data.model.TvStatusSnapshot
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed class BraviaResult<out T> {
    data class Success<T>(val data: T, val latencyMs: Long = 0L) : BraviaResult<T>()
    data class AuthError(val httpCode: Int, val message: String) : BraviaResult<Nothing>()
    data class NetworkError(val message: String, val cause: Throwable? = null) : BraviaResult<Nothing>()
    data class ApiError(val code: Int, val message: String) : BraviaResult<Nothing>()
}

/**
 * Real Sony Bravia IP Control REST JSON-RPC and IRCC SOAP client.
 */
class BraviaApiClient(
    private val httpClient: OkHttpClient = defaultClient()
) {

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val xmlMedia = "text/xml; charset=utf-8".toMediaType()

    private fun baseUrl(tv: SavedTvEntity): String = "http://${tv.ipAddress.trim()}:${tv.port}"

    private suspend fun postJsonRpc(
        tv: SavedTvEntity,
        servicePath: String,
        method: String,
        params: JSONArray = JSONArray(),
        version: String = "1.0"
    ): BraviaResult<JSONObject> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("method", method)
            put("id", 1)
            put("params", params)
            put("version", version)
        }

        val requestBuilder = Request.Builder()
            .url("${baseUrl(tv)}$servicePath")
            .post(payload.toString().toRequestBody(jsonMedia))
            .header("Content-Type", "application/json")
        if (tv.psk.isNotBlank()) {
            requestBuilder.header("X-Auth-PSK", tv.psk.trim())
        } else if (tv.authCookie.isNotBlank()) {
            requestBuilder.header("Cookie", "auth=${tv.authCookie.trim()}")
        }

        val start = System.currentTimeMillis()
        try {
            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                val latency = System.currentTimeMillis() - start
                val bodyStr = response.body?.string().orEmpty()

                if (response.code == 401 || response.code == 403) {
                    val hint = when {
                        tv.psk.isBlank() && tv.authCookie.isBlank() -> "Auth required (no PSK or PIN paired)"
                        tv.authCookie.isNotBlank() -> "PIN cookie expired or PSK mismatch"
                        else -> "PSK rejected"
                    }
                    DebugLogStore.error("API", "$servicePath/$method HTTP ${response.code}", "host=${tv.ipAddress}:${tv.port} ${latency}ms $hint")
                    return@withContext BraviaResult.AuthError(
                        httpCode = response.code,
                        message = "$hint (HTTP ${response.code})"
                    )
                }
                if (!response.isSuccessful) {
                    DebugLogStore.error("API", "$servicePath/$method HTTP ${response.code}", "host=${tv.ipAddress}:${tv.port} ${latency}ms ${response.message}")
                    return@withContext BraviaResult.NetworkError("HTTP ${response.code}: ${response.message}")
                }

                val json = JSONObject(bodyStr.ifBlank { "{}" })
                if (json.has("error")) {
                    val errArr = json.optJSONArray("error")
                    val code = errArr?.optInt(0, -1) ?: -1
                    val msg = errArr?.optString(1, "Unknown Bravia API error") ?: "API error"
                    DebugLogStore.warn("API", "$servicePath/$method error $code", "host=${tv.ipAddress} ${latency}ms $msg")
                    return@withContext BraviaResult.ApiError(code, msg)
                }
                DebugLogStore.api("API", "$servicePath/$method OK", "host=${tv.ipAddress} ${latency}ms")
                BraviaResult.Success(json, latency)
            }
        } catch (e: IOException) {
            DebugLogStore.error("NETWORK", "$servicePath/$method failed", "host=${tv.ipAddress}:${tv.port} ${e.javaClass.simpleName}: ${e.message}")
            BraviaResult.NetworkError(e.message ?: "Unable to reach TV on Wi-Fi", e)
        } catch (e: Exception) {
            DebugLogStore.error("API", "$servicePath/$method parse error", e.message ?: e.javaClass.simpleName)
            BraviaResult.NetworkError(e.message ?: "Unexpected response from TV", e)
        }
    }

    suspend fun getPowerStatus(tv: SavedTvEntity): BraviaResult<Boolean> {
        val res = postJsonRpc(tv, "/sony/system", "getPowerStatus")
        return when (res) {
            is BraviaResult.Success -> {
                val arr = res.data.optJSONArray("result")
                val status = arr?.optJSONObject(0)?.optString("status") ?: "standby"
                BraviaResult.Success(status.equals("active", ignoreCase = true), res.latencyMs)
            }
            is BraviaResult.AuthError -> res
            is BraviaResult.NetworkError -> res
            is BraviaResult.ApiError -> res
        }
    }

    suspend fun setPowerStatus(tv: SavedTvEntity, turnOn: Boolean): BraviaResult<Unit> {
        val params = JSONArray().put(JSONObject().put("status", turnOn))
        return when (val res = postJsonRpc(tv, "/sony/system", "setPowerStatus", params)) {
            is BraviaResult.Success -> BraviaResult.Success(Unit, res.latencyMs)
            is BraviaResult.AuthError -> res
            is BraviaResult.NetworkError -> res
            is BraviaResult.ApiError -> res
        }
    }

    suspend fun getSystemInfo(tv: SavedTvEntity): BraviaResult<String> =
        when (val res = getSystemDetails(tv)) {
            is BraviaResult.Success -> BraviaResult.Success(res.data.first, res.latencyMs)
            is BraviaResult.AuthError -> res
            is BraviaResult.NetworkError -> res
            is BraviaResult.ApiError -> res
        }

    /**
     * Fetches display model name and MAC address (`macAddr`) from /sony/system getSystemInformation.
     */
    suspend fun getSystemDetails(tv: SavedTvEntity): BraviaResult<Pair<String, String>> {
        val res = postJsonRpc(tv, "/sony/system", "getSystemInformation")
        return when (res) {
            is BraviaResult.Success -> {
                val info = res.data.optJSONArray("result")?.optJSONObject(0)
                val model = info?.optString("model").orEmpty().ifBlank { "Sony Bravia TV" }
                val name = info?.optString("name").orEmpty()
                val mac = info?.optString("macAddr").orEmpty().trim()
                val display = if (name.isNotBlank() && name != model) "$model ($name)" else model
                BraviaResult.Success(display to mac, res.latencyMs)
            }
            is BraviaResult.AuthError -> res
            is BraviaResult.NetworkError -> res
            is BraviaResult.ApiError -> res
        }
    }

    /**
     * Queries `/sony/system` `getRemoteControllerInfo` so DeckRemote uses each TV's exact
     * model-specific IRCC Base64 command codes (supports both older KDL and newer XBR Android TVs).
     */
    suspend fun getRemoteControllerInfo(tv: SavedTvEntity): BraviaResult<Map<String, String>> {
        val res = postJsonRpc(tv, "/sony/system", "getRemoteControllerInfo")
        return when (res) {
            is BraviaResult.Success -> {
                val map = mutableMapOf<String, String>()
                val list = res.data.optJSONArray("result")?.optJSONArray(1)
                if (list != null) {
                    for (i in 0 until list.length()) {
                        val obj = list.optJSONObject(i) ?: continue
                        val name = obj.optString("name").trim()
                        val value = obj.optString("value").trim()
                        if (name.isNotBlank() && value.isNotBlank()) {
                            map[name.lowercase()] = value
                        }
                    }
                }
                DebugLogStore.info("API", "Loaded TV remote codes", "host=${tv.ipAddress} count=${map.size}")
                BraviaResult.Success(map, res.latencyMs)
            }
            is BraviaResult.AuthError -> res
            is BraviaResult.NetworkError -> res
            is BraviaResult.ApiError -> res
        }
    }

    suspend fun getVolumeInfo(tv: SavedTvEntity): BraviaResult<Triple<Int, Int, Boolean>> {
        val res = postJsonRpc(tv, "/sony/audio", "getVolumeInformation")
        return when (res) {
            is BraviaResult.Success -> {
                val targets = res.data.optJSONArray("result")?.optJSONArray(0)
                var chosen: JSONObject? = null
                if (targets != null) {
                    for (i in 0 until targets.length()) {
                        val obj = targets.optJSONObject(i) ?: continue
                        if (obj.optString("target") == "speaker") {
                            chosen = obj
                            break
                        }
                        if (chosen == null) chosen = obj
                    }
                }
                val vol = chosen?.optInt("volume", 0) ?: 0
                val max = chosen?.optInt("maxVolume", 100) ?: 100
                val muted = chosen?.optBoolean("mute", false) ?: false
                BraviaResult.Success(Triple(vol, max, muted), res.latencyMs)
            }
            is BraviaResult.AuthError -> res
            is BraviaResult.NetworkError -> res
            is BraviaResult.ApiError -> res
        }
    }

    suspend fun setVolume(tv: SavedTvEntity, volume: Int, target: String = "speaker"): BraviaResult<Unit> {
        val clamped = volume.coerceIn(0, 100)
        val params = JSONArray().put(
            JSONObject()
                .put("volume", clamped.toString())
                .put("target", target)
                .put("ui", "on")
        )
        return when (val res = postJsonRpc(tv, "/sony/audio", "setAudioVolume", params, version = "1.2")) {
            is BraviaResult.Success -> BraviaResult.Success(Unit, res.latencyMs)
            is BraviaResult.AuthError -> res
            is BraviaResult.NetworkError -> res
            is BraviaResult.ApiError -> res
        }
    }

    suspend fun stepVolume(tv: SavedTvEntity, delta: Int, target: String = "speaker"): BraviaResult<Unit> {
        val step = if (delta >= 0) "+$delta" else "$delta"
        val params = JSONArray().put(
            JSONObject()
                .put("volume", step)
                .put("target", target)
                .put("ui", "on")
        )
        return when (val res = postJsonRpc(tv, "/sony/audio", "setAudioVolume", params, version = "1.2")) {
            is BraviaResult.Success -> BraviaResult.Success(Unit, res.latencyMs)
            is BraviaResult.AuthError -> res
            is BraviaResult.NetworkError -> res
            is BraviaResult.ApiError -> res
        }
    }

    suspend fun setMute(tv: SavedTvEntity, mute: Boolean): BraviaResult<Unit> {
        val params = JSONArray().put(JSONObject().put("status", mute))
        return when (val res = postJsonRpc(tv, "/sony/audio", "setAudioMute", params)) {
            is BraviaResult.Success -> BraviaResult.Success(Unit, res.latencyMs)
            is BraviaResult.AuthError -> res
            is BraviaResult.NetworkError -> res
            is BraviaResult.ApiError -> res
        }
    }

    suspend fun getExternalInputs(tv: SavedTvEntity): BraviaResult<List<ExternalInputInfo>> {
        val res = postJsonRpc(tv, "/sony/avContent", "getCurrentExternalInputsStatus", version = "1.1")
        return when (res) {
            is BraviaResult.Success -> {
                val list = mutableListOf<ExternalInputInfo>()
                val arr = res.data.optJSONArray("result")?.optJSONArray(0)
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        list.add(
                            ExternalInputInfo(
                                uri = obj.optString("uri"),
                                title = obj.optString("title"),
                                label = obj.optString("label"),
                                connection = obj.optBoolean("connection", false)
                            )
                        )
                    }
                }
                BraviaResult.Success(list, res.latencyMs)
            }
            is BraviaResult.AuthError -> res
            is BraviaResult.NetworkError -> res
            is BraviaResult.ApiError -> res
        }
    }

    suspend fun setPlayContent(tv: SavedTvEntity, uri: String): BraviaResult<Unit> {
        val params = JSONArray().put(JSONObject().put("uri", uri))
        return when (val res = postJsonRpc(tv, "/sony/avContent", "setPlayContent", params)) {
            is BraviaResult.Success -> BraviaResult.Success(Unit, res.latencyMs)
            is BraviaResult.AuthError -> res
            is BraviaResult.NetworkError -> res
            is BraviaResult.ApiError -> res
        }
    }

    suspend fun getInstalledApps(tv: SavedTvEntity): BraviaResult<List<InstalledTvApp>> {
        val res = postJsonRpc(tv, "/sony/appControl", "getApplicationList")
        return when (res) {
            is BraviaResult.Success -> {
                val apps = mutableListOf<InstalledTvApp>()
                val arr = res.data.optJSONArray("result")?.optJSONArray(0)
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val title = obj.optString("title")
                        val uri = obj.optString("uri")
                        if (title.isNotBlank() && uri.isNotBlank()) {
                            apps.add(InstalledTvApp(title, uri))
                        }
                    }
                }
                BraviaResult.Success(apps, res.latencyMs)
            }
            is BraviaResult.AuthError -> res
            is BraviaResult.NetworkError -> res
            is BraviaResult.ApiError -> res
        }
    }

    suspend fun launchAppByUri(tv: SavedTvEntity, uri: String): BraviaResult<Unit> {
        val params = JSONArray().put(JSONObject().put("uri", uri))
        return when (val res = postJsonRpc(tv, "/sony/appControl", "setActiveApp", params)) {
            is BraviaResult.Success -> BraviaResult.Success(Unit, res.latencyMs)
            is BraviaResult.AuthError -> res
            is BraviaResult.NetworkError -> res
            is BraviaResult.ApiError -> res
        }
    }

    /**
     * Finds and launches a Sony TV app matching [keyword] (e.g. "Netflix", "YouTube", "Prime", "Disney").
     */
    suspend fun launchAppByName(tv: SavedTvEntity, keyword: String): BraviaResult<Unit> {
        return when (val appsRes = getInstalledApps(tv)) {
            is BraviaResult.Success -> {
                val match = appsRes.data.firstOrNull {
                    it.title.contains(keyword, ignoreCase = true)
                }
                if (match != null) {
                    launchAppByUri(tv, match.uri)
                } else {
                    // Fallback to IRCC button if available
                    when {
                        keyword.contains("netflix", true) -> sendIrcc(tv, BraviaIrcc.NETFLIX)
                        keyword.contains("youtube", true) -> sendIrcc(tv, BraviaIrcc.YOUTUBE)
                        else -> BraviaResult.ApiError(404, "App '$keyword' not found on TV")
                    }
                }
            }
            is BraviaResult.AuthError -> appsRes
            is BraviaResult.NetworkError -> appsRes
            is BraviaResult.ApiError -> appsRes
        }
    }

    /**
     * Sends text directly into the currently focused TV input field via Sony Bravia setTextForm.
     */
    suspend fun sendTextForm(tv: SavedTvEntity, text: String): BraviaResult<Unit> {
        val params = JSONArray().put(text)
        return when (val res = postJsonRpc(tv, "/sony/appControl", "setTextForm", params)) {
            is BraviaResult.Success -> BraviaResult.Success(Unit, res.latencyMs)
            is BraviaResult.AuthError -> res
            is BraviaResult.NetworkError -> res
            is BraviaResult.ApiError -> res
        }
    }

    /**
     * Fetches current power, volume, mute, and model snapshot in one fast probe.
     */
    suspend fun fetchSnapshot(tv: SavedTvEntity): BraviaResult<TvStatusSnapshot> {
        val powerRes = getPowerStatus(tv)
        when (powerRes) {
            is BraviaResult.AuthError -> return powerRes
            is BraviaResult.NetworkError -> return powerRes
            is BraviaResult.ApiError -> return powerRes
            is BraviaResult.Success -> {
                if (!powerRes.data) {
                    return BraviaResult.Success(
                        TvStatusSnapshot(
                            isPoweredOn = false,
                            modelName = tv.modelName,
                            latencyMs = powerRes.latencyMs,
                            lastUpdatedMs = System.currentTimeMillis()
                        ),
                        powerRes.latencyMs
                    )
                }
                val volRes = getVolumeInfo(tv)
                val (vol, maxVol, muted) = if (volRes is BraviaResult.Success) volRes.data else Triple(0, 100, false)
                val hasAuth = tv.psk.isNotBlank() || tv.authCookie.isNotBlank()
                val model = if (hasAuth) {
                    when (val sysRes = getSystemInfo(tv)) {
                        is BraviaResult.Success -> sysRes.data
                        is BraviaResult.AuthError -> return sysRes
                        else -> tv.modelName
                    }
                } else {
                    tv.modelName
                }
                return BraviaResult.Success(
                    TvStatusSnapshot(
                        isPoweredOn = true,
                        volume = vol,
                        maxVolume = maxVol,
                        isMuted = muted,
                        modelName = model,
                        latencyMs = powerRes.latencyMs,
                        lastUpdatedMs = System.currentTimeMillis()
                    ),
                    powerRes.latencyMs
                )
            }
        }
    }

    /**
     * Sends a Sony Bravia IRCC-IP remote button command via SOAP XML.
     */
    suspend fun sendIrcc(tv: SavedTvEntity, ircc: BraviaIrcc): BraviaResult<Unit> =
        sendIrccCode(tv, ircc.code)

    suspend fun sendIrccCode(tv: SavedTvEntity, code: String): BraviaResult<Unit> =
        withContext(Dispatchers.IO) {
            val soapBody =
                "<?xml version=\"1.0\" encoding=\"utf-8\"?>" +
                    "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">" +
                    "<s:Body>" +
                    "<u:X_SendIRCC xmlns:u=\"urn:schemas-sony-com:service:IRCC:1\">" +
                    "<IRCCCode>$code</IRCCCode>" +
                    "</u:X_SendIRCC>" +
                    "</s:Body>" +
                    "</s:Envelope>"

            val requestBuilder = Request.Builder()
                .url("${baseUrl(tv)}/sony/IRCC")
                .post(soapBody.toRequestBody(xmlMedia))
                .header("Content-Type", "text/xml; charset=\"utf-8\"")
                .header("SOAPACTION", "\"urn:schemas-sony-com:service:IRCC:1#X_SendIRCC\"")

            if (tv.psk.isNotBlank()) {
                requestBuilder.header("X-Auth-PSK", tv.psk.trim())
            } else if (tv.authCookie.isNotBlank()) {
                requestBuilder.header("Cookie", "auth=${tv.authCookie.trim()}")
            }

            val start = System.currentTimeMillis()
            try {
                httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    val latency = System.currentTimeMillis() - start
                    val errBody = if (!response.isSuccessful) {
                        response.body?.string().orEmpty().replace(Regex("\\s+"), " ").take(180)
                    } else ""
                    if (response.code == 401 || response.code == 403) {
                        DebugLogStore.error("IRCC", "HTTP ${response.code} (auth required)", "host=${tv.ipAddress}:${tv.port} ${latency}ms")
                        return@withContext BraviaResult.AuthError(
                            httpCode = response.code,
                            message = if (tv.psk.isBlank() && tv.authCookie.isBlank()) {
                                "TV requires PSK or PIN pairing (HTTP ${response.code})"
                            } else {
                                "Pre-Shared Key or PIN rejected (HTTP ${response.code})"
                            }
                        )
                    }
                    if (!response.isSuccessful) {
                        val noAuth = tv.psk.isBlank() && tv.authCookie.isBlank()
                        DebugLogStore.error(
                            "IRCC",
                            "HTTP ${response.code}",
                            "host=${tv.ipAddress}:${tv.port} ${latency}ms body=${errBody.ifBlank { "empty" }}"
                        )
                        return@withContext if (response.code == 500 && noAuth) {
                            BraviaResult.AuthError(
                                httpCode = 500,
                                message = "TV rejected button (no PSK or PIN saved). Enter your TV PSK or tap Pair PIN."
                            )
                        } else {
                            BraviaResult.ApiError(response.code, "IRCC HTTP ${response.code}${if (errBody.isNotBlank()) ": $errBody" else ""}")
                        }
                    }
                    DebugLogStore.api("IRCC", "Sent OK", "host=${tv.ipAddress} ${latency}ms")
                    BraviaResult.Success(Unit, latency)
                }
            } catch (e: IOException) {
                DebugLogStore.error("IRCC", "Send failed", "host=${tv.ipAddress}:${tv.port} ${e.javaClass.simpleName}: ${e.message}")
                BraviaResult.NetworkError(e.message ?: "TV unreachable on Wi-Fi", e)
            }
        }

    /**
     * Probes the best working Sony Bravia IP Control port for an IP (always preferring port 80).
     * Returns the port if it responds with Sony Bravia JSON or 401/403 auth challenge, else null.
     */
    suspend fun probeBestApiPort(ip: String, currentPort: Int): Int? = withContext(Dispatchers.IO) {
        val candidates = linkedSetOf(80)
        if (currentPort in 1..65535 && currentPort != 80) candidates.add(currentPort)
        val probeBody = """{"method":"getPowerStatus","id":1,"params":[],"version":"1.0"}"""

        for (port in candidates) {
            val req = Request.Builder()
                .url("http://${ip.trim()}:$port/sony/system")
                .post(probeBody.toRequestBody(jsonMedia))
                .header("Content-Type", "application/json")
                .build()
            val hit = runCatching {
                httpClient.newCall(req).execute().use { res ->
                    val code = res.code
                    val contentType = res.header("Content-Type").orEmpty()
                    val isBraviaAuth = code == 401 || code == 403
                    val isBraviaJson = res.isSuccessful && contentType.contains("json", true)
                    if (isBraviaAuth || isBraviaJson) {
                        DebugLogStore.info("API", "Detected Bravia IP Control on port $port", "ip=$ip http=$code")
                        true
                    } else {
                        DebugLogStore.warn("API", "Port $port is not Bravia JSON-RPC", "ip=$ip http=$code ct=$contentType")
                        false
                    }
                }
            }.getOrDefault(false)
            if (hit) return@withContext port
        }
        null
    }

    /**
     * Step 1 of Sony Bravia PIN pairing (Normal authentication):
     * Calls /sony/accessControl actRegister so the TV displays a 4-digit PIN on screen.
     */
    suspend fun requestPinPairing(tv: SavedTvEntity, clientId: String, nickname: String): BraviaResult<String?> =
        submitActRegister(tv, clientId, nickname, pin = null)

    /**
     * Step 2 of Sony Bravia PIN pairing:
     * Submits the 4-digit PIN using HTTP Basic auth and returns the persistent `auth` cookie token.
     */
    suspend fun completePinPairing(tv: SavedTvEntity, clientId: String, nickname: String, pin: String): BraviaResult<String?> =
        submitActRegister(tv, clientId, nickname, pin = pin.trim())

    private suspend fun submitActRegister(
        tv: SavedTvEntity,
        clientId: String,
        nickname: String,
        pin: String?
    ): BraviaResult<String?> = withContext(Dispatchers.IO) {
        val clientObj = JSONObject().apply {
            put("clientid", clientId)
            put("nickname", nickname)
            put("level", "private")
        }
        val wolObj = JSONObject().apply {
            put("value", "yes")
            put("function", "WOL")
        }
        val payload = JSONObject().apply {
            put("method", "actRegister")
            put("id", 1)
            put("version", "1.0")
            put("params", JSONArray().put(clientObj).put(JSONArray().put(wolObj)))
        }

        val reqBuilder = Request.Builder()
            .url("${baseUrl(tv)}/sony/accessControl")
            .post(payload.toString().toRequestBody(jsonMedia))
            .header("Content-Type", "application/json")

        if (!pin.isNullOrBlank()) {
            val encoded = Base64.encodeToString(":$pin".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            reqBuilder.header("Authorization", "Basic $encoded")
        }

        try {
            httpClient.newCall(reqBuilder.build()).execute().use { response ->
                val code = response.code
                val wwwAuth = response.header("WWW-Authenticate").orEmpty()
                val bodyStr = response.body?.string().orEmpty().replace(Regex("\\s+"), " ").take(200)
                val cookies = response.headers("Set-Cookie")
                val authToken = cookies.firstNotNullOfOrNull { header ->
                    val part = header.split(";").firstOrNull()?.trim().orEmpty()
                    if (part.startsWith("auth=")) part.removePrefix("auth=") else null
                }
                if (response.isSuccessful) {
                    DebugLogStore.info(
                        "AUTH",
                        "PIN pairing succeeded",
                        "host=${tv.ipAddress}:${tv.port} cookieReceived=${authToken != null}"
                    )
                    return@withContext BraviaResult.Success(authToken)
                }
                val isBasicChallenge = wwwAuth.contains("Basic", ignoreCase = true)
                val isForbidden = code == 403 || (code != 401 && bodyStr.contains("Forbidden", ignoreCase = true))
                if (code == 401 && !isForbidden) {
                    DebugLogStore.info(
                        "AUTH",
                        if (pin == null) "TV displayed 4-digit PIN prompt (HTTP 401)" else "Entered PIN was rejected (HTTP 401)",
                        "host=${tv.ipAddress}:${tv.port} basic=$isBasicChallenge wwwAuth=${wwwAuth.ifBlank { "none" }} body=${bodyStr.ifBlank { "empty" }}"
                    )
                    return@withContext BraviaResult.AuthError(
                        httpCode = 401,
                        message = if (pin == null) {
                            "Look at your TV screen and enter the 4-digit device registration code below."
                        } else {
                            "Wrong code — double-check the 4 digits shown on your TV and try again."
                        }
                    )
                }
                if (code == 503) {
                    DebugLogStore.warn(
                        "AUTH",
                        "PIN popup already active or busy (HTTP 503)",
                        "host=${tv.ipAddress}:${tv.port} body=${bodyStr.ifBlank { "empty" }}"
                    )
                    return@withContext BraviaResult.AuthError(
                        httpCode = 503,
                        message = "A registration code popup is already open on your TV — enter that 4-digit code below (or dismiss it on the TV and wait ~10s before tapping Resend)."
                    )
                }
                if (isForbidden) {
                    DebugLogStore.warn(
                        "AUTH",
                        "TV refused PIN pairing (HTTP $code)",
                        "host=${tv.ipAddress}:${tv.port} wwwAuth=${wwwAuth.ifBlank { "none" }} body=${bodyStr.ifBlank { "empty" }}"
                    )
                    return@withContext BraviaResult.ApiError(
                        code = code,
                        message = "Your TV blocked PIN pairing (likely set to Pre-Shared Key only). Use the PSK tab instead, or change TV IP Control Authentication to 'Normal and Pre-Shared Key'."
                    )
                }
                val detail = "HTTP $code ${response.message}${if (bodyStr.isNotBlank()) " · $bodyStr" else ""}"
                DebugLogStore.error("AUTH", "PIN pairing failed", "host=${tv.ipAddress}:${tv.port} $detail")
                BraviaResult.NetworkError(detail)
            }
        } catch (e: IOException) {
            DebugLogStore.error("AUTH", "PIN pairing network error", "host=${tv.ipAddress}:${tv.port} ${e.message}")
            BraviaResult.NetworkError(e.message ?: "Unable to reach TV for PIN pairing", e)
        }
    }

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectionPool(ConnectionPool(4, 30, TimeUnit.SECONDS))
            .connectTimeout(5000, TimeUnit.MILLISECONDS)
            .readTimeout(8000, TimeUnit.MILLISECONDS)
            .writeTimeout(5000, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}

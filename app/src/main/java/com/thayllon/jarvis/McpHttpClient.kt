package com.thayllon.jarvis

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicInteger

class McpHttpClient(
    private val endpoint: String,
    private val bearerToken: String = ""
) {
    private val ids = AtomicInteger(1)

    fun initialize(): JSONObject = request("initialize", JSONObject()
        .put("protocolVersion", "2025-03-26")
        .put("capabilities", JSONObject())
        .put("clientInfo", JSONObject().put("name", "Jarvis V2 Android").put("version", "2.0.0")))

    fun listTools(): JSONArray {
        val result = request("tools/list", JSONObject())
        return result.optJSONArray("tools") ?: JSONArray()
    }

    fun callTool(name: String, arguments: JSONObject, userApproved: Boolean): JSONObject {
        require(userApproved) { "A execução de ferramentas MCP exige confirmação explícita do usuário." }
        require(name.isNotBlank() && name.length <= 120) { "Nome de ferramenta inválido." }
        return request("tools/call", JSONObject()
            .put("name", name)
            .put("arguments", arguments))
    }

    private fun request(method: String, params: JSONObject): JSONObject {
        val uri = URL(endpoint)
        require(uri.protocol == "https") { "Servidores MCP remotos devem usar HTTPS." }
        var connection: HttpURLConnection? = null
        try {
            connection = (uri.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10000
                readTimeout = 20000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json, text/event-stream")
                if (bearerToken.isNotBlank()) setRequestProperty("Authorization", "Bearer $bearerToken")
            }
            val body = JSONObject()
                .put("jsonrpc", "2.0")
                .put("id", ids.getAndIncrement())
                .put("method", method)
                .put("params", params)
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream.bufferedReader().use { it.readText() }
            if (code !in 200..299) throw IllegalStateException("MCP HTTP $code: ${response.take(300)}")
            val jsonText = if (response.trimStart().startsWith("data:")) {
                response.lineSequence().firstOrNull { it.startsWith("data:") }?.removePrefix("data:")?.trim().orEmpty()
            } else response
            val json = JSONObject(jsonText)
            if (json.has("error")) throw IllegalStateException(json.getJSONObject("error").optString("message", "Erro MCP"))
            return json.optJSONObject("result") ?: JSONObject()
        } finally {
            connection?.disconnect()
        }
    }
}

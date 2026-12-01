package com.viluong.trolyai.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiBrainClient {

    suspend fun ask(apiKey: String, userQuestion: String): String = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext "Bạn chưa nhập mã API AI trong phần Cài đặt."
        }
        try {
            val endpoint = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                doOutput = true
                connectTimeout = 15000
                readTimeout = 20000
            }

            val prompt = "Trả lời ngắn gọn, tự nhiên bằng tiếng Việt để đọc thành tiếng qua loa: $userQuestion"
            val payload = JSONObject().apply {
                put("contents", JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(
                        JSONObject().put("text", prompt)
                    ))
                ))
            }

            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

            val responseCode = conn.responseCode
            val stream = if (responseCode in 200..299) conn.inputStream else conn.errorStream
            val body = stream.bufferedReader().use { it.readText() }

            if (responseCode !in 200..299) {
                return@withContext "Không kết nối được máy chủ AI (mã $responseCode)."
            }

            val json = JSONObject(body)
            val answer = json
                .getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            answer.trim()
        } catch (e: Exception) {
            "Lỗi kết nối mạng khi hỏi trợ lý AI."
        }
    }
}

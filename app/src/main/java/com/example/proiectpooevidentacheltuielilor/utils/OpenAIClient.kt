package com.example.proiectpooevidentacheltuielilor.utils

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import org.json.JSONArray
import org.json.JSONObject
import android.graphics.Bitmap
import android.util.Log
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

class OpenAIClient(private val apiKey: String) {

    private val client = OkHttpClient()

    suspend fun sendReceiptForParsing(receiptText: String, categoriesString: String): String =
        suspendCancellableCoroutine { cont ->
            val prompt = buildPrompt35(receiptText, categoriesString)

            val messagesArray = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", "You are a helpful assistant that extracts structured expenses from receipts. Respond ONLY with a valid JSON array. If no items found, respond with []."))
                put(JSONObject().put("role", "user").put("content", prompt))
            }

            val requestBodyJson = JSONObject()
                .put("model", "gpt-3.5-turbo-0125")
                .put("messages", messagesArray)
                .put("temperature", 0.3)
                .toString()

            val requestBody = RequestBody.create("application/json".toMediaTypeOrNull(), requestBodyJson)

            val request = Request.Builder()
                .url("https://api.openai.com/v1/chat/completions")
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .post(requestBody)
                .build()

            val call = client.newCall(request)
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use {
                        if (!response.isSuccessful) {
                            if (cont.isActive) cont.resumeWithException(IOException("HTTP error ${response.code}: ${response.message}"))
                            return
                        }

                        try {
                            val bodyString = response.body?.string()
                                ?: throw IOException("Empty response body")

                            val json = JSONObject(bodyString)
                            val content = json.getJSONArray("choices")
                                .getJSONObject(0)
                                .getJSONObject("message")
                                .getString("content")
                                .trim()

                            if (content.startsWith("[")) {
                                JSONArray(content)
                                if (cont.isActive) cont.resume(content)
                            } else {
                                if (cont.isActive) cont.resumeWithException(
                                    IOException("Unexpected GPT response (not JSON array): $content")
                                )
                            }
                        } catch (e: Exception) {
                            if (cont.isActive) cont.resumeWithException(e)
                        }
                    }
                }
            })

            cont.invokeOnCancellation {
                call.cancel()
            }
        }
    //ok lets do some spaghettiiiii
    suspend fun sendReceiptImageForParsing(imageUrl: String, categoriesString: String): String =
        suspendCancellableCoroutine { cont ->
            val prompt = buildPromptImage(URL(imageUrl), categoriesString)
            Log.d("OPENAICLIENT", "Trying to build request, URL : $imageUrl")

            val messagesArray = JSONArray().apply {
                put(JSONObject().put("role", "system").put("content",
                    "You are a helpful assistant that extracts structured expenses from receipts. " +
                            "Respond ONLY with a valid JSON array. If no items found, respond with []. No markdown, don't start with ```json. Response ONLY with a valid JSON."
                ))
                put(JSONObject()
                    .put("role", "user")
                    .put("content", JSONArray().apply {
                        put(JSONObject().put("type", "text").put("text", prompt))
                        put(JSONObject().put("type", "image_url").put("image_url", JSONObject()
                            .put("url", imageUrl)
                            .put("detail", "auto")
                        ))
                    })
                )
            }

            Log.d("OPENAICLIENT", "messagesArray builded, build requestBody")

            val requestBodyJson = JSONObject()
                .put("model", "gpt-4o")
                .put("messages", messagesArray)
                .put("max_tokens", 10000)
                .put("temperature", 0.3)
                .toString()


            Log.d("OPENAICLIENT", "requestBody builded, sending request")
            val requestBody = RequestBody.create("application/json".toMediaTypeOrNull(), requestBodyJson)

            val request = Request.Builder()
                .url("https://api.openai.com/v1/chat/completions")
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .post(requestBody)
                .build()

            val call = client.newCall(request)
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use {
                        if (!response.isSuccessful) {
                            if (cont.isActive) cont.resumeWithException(IOException("HTTP error ${response.code}: ${response.message}"))
                            return
                        }
                        try {
                            val bodyString = response.body?.string() ?: throw IOException("Empty response body")
                            val json = JSONObject(bodyString)
                            val content = json.getJSONArray("choices")
                                .getJSONObject(0)
                                .getJSONObject("message")
                                .getString("content")
                                .trim()
                            Log.d("OPENAICLIENT", "succesful response: $content")
                            if (content.startsWith("[")) {
                                JSONArray(content) // validate
                                if (cont.isActive) cont.resume(content)
                            } else {
                                if (cont.isActive) cont.resumeWithException(IOException("Unexpected GPT response: $content"))
                            }
                        } catch (e: Exception) {
                            if (cont.isActive) cont.resumeWithException(e)
                        }
                    }
                }
            })

            cont.invokeOnCancellation {
                call.cancel()
            }
        }


    suspend fun postImage(image: Bitmap): String {
        val byteArrayOutputStream = ByteArrayOutputStream()
        image.compress(Bitmap.CompressFormat.JPEG, 85, byteArrayOutputStream)
        val byteArray = byteArrayOutputStream.toByteArray()

        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "image",
                "image_${System.currentTimeMillis()}.jpg",
                byteArray.toRequestBody("image/jpeg".toMediaTypeOrNull(), 0, byteArray.size)
            )
            .build()
        Log.d("postImage", "Starting request")
        val client = OkHttpClient()
        val request = Request.Builder()
            .url("https://api.imgbb.com/1/upload?key=1a2d9e93212b453993866b1ce2089072&expiration=60")
            .post(requestBody)
            .build()

        return suspendCoroutine { continuation ->
            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    continuation.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use {
                        if (!response.isSuccessful) {
                            continuation.resumeWithException(
                                IOException("Request failed: ${response.code} - ${response.message}")
                            )
                            return
                        }
                        Log.d("postImage", "Succesful request to imgBB")
                        val responseBody = response.body?.string()
                        try {
                            val jsonResponse = JSONObject(responseBody ?: "")
                            if (jsonResponse.has("data")) {
                                val data = jsonResponse.getJSONObject("data")
                                val imageInfo = data.getJSONObject("image")
                                val imageUrl = imageInfo.getString("url")
                                continuation.resume(imageUrl)
                            } else {
                                continuation.resumeWithException(
                                    IOException("Invalid response from server: ${responseBody ?: "empty body"}")
                                )
                            }
                        } catch (e: Exception) {
                            continuation.resumeWithException(
                                IOException("Failed to parse response: ${e.message}")
                            )
                        }
                    }
                }
            })
        }
    }


    private fun buildPromptImage(imageURL: URL, categories: String): String {
        return """
            I scanned a store receipt. Please extract a structured list of purchased items from the image provided. Text is actually on Romanian, you have given imageURL:${imageURL}
            Available categories: $categories
            Rules:
        - Respond ONLY with a JSON array. No Markdown. No explanations.
        - If no items can be found, respond with an empty array: []
        - Each item MUST have: "name", "price" and "category"
        - "category" MUST be one of the categories listed above. If unsure, use "Altele".
        - Analyze expenses, assign them corrected names, not exact as in receipt. You can specify in name details about volume/nr of pieces.
            Format:
             [
              {
                "name": "string",
                "price": float,
                "category": "one of the categories from above",
              }
            ]
            
            """.trimIndent()
    }

//let it be here anyway idc bout this project
    private fun buildPrompt35(receipt: String, categories: String): String {
        return """
            
            I scanned a store receipt. Please extract a structured list of purchased items from the text below. Text is actually on Romanian, but it was scanned by OCR, so it may contain errors.Correct them. Dont include EcoTaxes like other expense 
            Analyse expenses and estimative price for them, to prevent wrong scans/errors.Fix names if scanned wrong like: QUA CATEGOR1A 2 -> OUA CATEGORIA 2
            Use one of the following categories for each item: $categories
            Rules:
        - Respond ONLY with a JSON array. No Markdown. No explanations. No ``` or other symbols.
        - If no items can be found, respond with an empty array: []
        - Each item MUST have: "name", "price" and "category"
        - "category" MUST be one of the categories listed above. If unsure, use "Altele".
        price can be before or after name of the item, analise receipt to give correct answer. Warranties for bottles are not included(include if possible to drink's price)
            Format:
            [
              {
                "name": "string",
                "price": float,
                "category": "one of the categories from above",
              }
            ]

            Receipt:
            $receipt
        """.trimIndent()
    }
}
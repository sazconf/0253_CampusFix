package com.sazconf.campusfix.data.remote

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser

data class ParsedApiError(
    val message: String,
    val fieldErrors: Map<String, String> = emptyMap()
)

object ApiErrorParser {
    private val gson = Gson()

    fun parse(httpCode: Int, rawErrorBody: String?): ParsedApiError {
        if (!rawErrorBody.isNullOrBlank()) {
            runCatching {
                val root = JsonParser.parseString(rawErrorBody)
                if (root.isJsonObject) {
                    val obj = root.asJsonObject
                    val message = obj.get("message")
                        ?.takeIf { !it.isJsonNull }
                        ?.asString
                        ?.takeIf { it.isNotBlank() }

                    val fieldErrors = extractFieldErrors(obj)
                    val firstFieldError = fieldErrors.values.firstOrNull()
                    val resolvedMessage = when {
                        !firstFieldError.isNullOrBlank() && (message == null || message.equals("Validation failed.", ignoreCase = true)) ->
                            firstFieldError
                        !message.isNullOrBlank() -> message
                        else -> defaultMessageForCode(httpCode)
                    }

                    return ParsedApiError(
                        message = resolvedMessage,
                        fieldErrors = fieldErrors
                    )
                }
            }
        }

        return ParsedApiError(message = defaultMessageForCode(httpCode))
    }

    private fun extractFieldErrors(root: JsonObject): Map<String, String> {
        val errorsElement = root.get("errors") ?: return emptyMap()
        if (!errorsElement.isJsonObject) return emptyMap()

        val result = linkedMapOf<String, String>()
        for ((field, element) in errorsElement.asJsonObject.entrySet()) {
            val firstMessage = when {
                element.isJsonArray && element.asJsonArray.size() > 0 ->
                    element.asJsonArray[0]?.takeIf { !it.isJsonNull }?.asString
                element.isJsonPrimitive -> element.asString
                else -> gson.toJson(element)
            }
            if (!firstMessage.isNullOrBlank()) {
                result[field] = firstMessage
            }
        }
        return result
    }

    fun defaultMessageForCode(httpCode: Int): String = when (httpCode) {
        400 -> "Invalid request. Please check your input."
        401 -> "Invalid credentials or session expired. Please sign in again."
        403 -> "Access denied or account is inactive."
        404 -> "Requested resource was not found."
        409 -> "This email address is already registered."
        422 -> "Please check your input fields and try again."
        in 500..599 -> "Server error occurred. Please try again later."
        else -> "Request failed (HTTP $httpCode)."
    }
}

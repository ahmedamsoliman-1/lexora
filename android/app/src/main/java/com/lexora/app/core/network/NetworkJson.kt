package com.lexora.app.core.network

import kotlinx.serialization.json.Json

val NetworkJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = false
    coerceInputValues = true
}

fun String.asBaseUrl(): String = if (endsWith("/")) this else "$this/"

val EmptyBaseUrl: String = "http://127.0.0.1/"

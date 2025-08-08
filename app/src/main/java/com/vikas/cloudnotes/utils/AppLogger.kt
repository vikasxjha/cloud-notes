package com.vikas.cloudnotes.utils

import android.util.Log

/**
 * Centralized logging utility for the Cloud Notes application.
 * Provides standardized logging with consistent formatting and debug/release behavior.
 */
object AppLogger {

    private const val APP_TAG_PREFIX = "CloudNotes"
    private var isDebugMode: Boolean = true

    fun init(debugMode: Boolean) {
        isDebugMode = debugMode
        i("AppLogger", "🔧 Logger initialized - Debug mode: $debugMode")
    }

    /**
     * Log a verbose message
     */
    fun v(tag: String, message: String, throwable: Throwable? = null) {
        if (isDebugMode) {
            val formattedTag = formatTag(tag)
            if (throwable != null) {
                Log.v(formattedTag, message, throwable)
            } else {
                Log.v(formattedTag, message)
            }
        }
    }

    /**
     * Log a debug message
     */
    fun d(tag: String, message: String, throwable: Throwable? = null) {
        if (isDebugMode) {
            val formattedTag = formatTag(tag)
            if (throwable != null) {
                Log.d(formattedTag, message, throwable)
            } else {
                Log.d(formattedTag, message)
            }
        }
    }

    /**
     * Log an info message
     */
    fun i(tag: String, message: String, throwable: Throwable? = null) {
        val formattedTag = formatTag(tag)
        if (throwable != null) {
            Log.i(formattedTag, message, throwable)
        } else {
            Log.i(formattedTag, message)
        }
    }

    /**
     * Log a warning message
     */
    fun w(tag: String, message: String, throwable: Throwable? = null) {
        val formattedTag = formatTag(tag)
        if (throwable != null) {
            Log.w(formattedTag, message, throwable)
        } else {
            Log.w(formattedTag, message)
        }
    }

    /**
     * Log an error message
     */
    fun e(tag: String, message: String, throwable: Throwable? = null) {
        val formattedTag = formatTag(tag)
        if (throwable != null) {
            Log.e(formattedTag, message, throwable)
        } else {
            Log.e(formattedTag, message)
        }
    }

    /**
     * Log what-a-terrible-failure message
     */
    fun wtf(tag: String, message: String, throwable: Throwable? = null) {
        val formattedTag = formatTag(tag)
        if (throwable != null) {
            Log.wtf(formattedTag, message, throwable)
        } else {
            Log.wtf(formattedTag, message)
        }
    }

    /**
     * Log method entry with optional parameters
     */
    fun logMethodEntry(tag: String, methodName: String, vararg params: Pair<String, Any?>) {
        if (isDebugMode) {
            val paramString = if (params.isNotEmpty()) {
                params.joinToString(", ") { "${it.first}=${it.second}" }
            } else {
                ""
            }
            val paramText = if (paramString.isNotEmpty()) " with params: $paramString" else ""
            d(tag, "🔵 Entering $methodName$paramText")
        }
    }

    /**
     * Log method exit with optional return value
     */
    fun logMethodExit(tag: String, methodName: String, returnValue: Any? = null) {
        if (isDebugMode) {
            val returnString = returnValue?.let { " returning: $it" } ?: ""
            d(tag, "🔴 Exiting $methodName$returnString")
        }
    }

    /**
     * Log a network request
     */
    fun logNetworkRequest(tag: String, method: String, url: String, headers: Map<String, String>? = null) {
        i(tag, "🌐 $method request to: $url")
        headers?.let { h ->
            if (isDebugMode && h.isNotEmpty()) {
                d(tag, "📋 Headers: ${h.entries.joinToString(", ") { "${it.key}: ${it.value}" }}")
            }
        }
    }

    /**
     * Log a network response
     */
    fun logNetworkResponse(tag: String, url: String, statusCode: Int, responseTime: Long? = null) {
        val timeString = responseTime?.let { " in ${it}ms" } ?: ""
        when {
            statusCode in 200..299 -> i(tag, "✅ Response from $url: $statusCode$timeString")
            statusCode in 400..499 -> w(tag, "⚠️ Client error from $url: $statusCode$timeString")
            statusCode >= 500 -> e(tag, "❌ Server error from $url: $statusCode$timeString")
            else -> i(tag, "📡 Response from $url: $statusCode$timeString")
        }
    }

    /**
     * Log user action for analytics/debugging
     */
    fun logUserAction(tag: String, action: String, details: Map<String, Any>? = null) {
        val detailsString = details?.let { d ->
            if (d.isNotEmpty()) {
                " - ${d.entries.joinToString(", ") { "${it.key}: ${it.value}" }}"
            } else ""
        } ?: ""
        i(tag, "👤 User action: $action$detailsString")
    }

    /**
     * Log Firebase operation
     */
    fun logFirebaseOperation(tag: String, operation: String, collection: String? = null, documentId: String? = null) {
        val location = buildString {
            collection?.let { append("collection: $it") }
            if (collection != null && documentId != null) append(", ")
            documentId?.let { append("document: $it") }
        }
        val locationString = if (location.isNotEmpty()) " ($location)" else ""
        i(tag, "🔥 Firebase $operation$locationString")
    }

    /**
     * Log performance metric
     */
    fun logPerformance(tag: String, operation: String, duration: Long, unit: String = "ms") {
        val emoji = when {
            duration < 100 -> "⚡"
            duration < 500 -> "🐎"
            duration < 1000 -> "🐌"
            else -> "🐢"
        }
        i(tag, "$emoji Performance: $operation took $duration$unit")
    }

    /**
     * Format tag with app prefix
     */
    private fun formatTag(tag: String): String {
        return "$APP_TAG_PREFIX-$tag"
    }

    /**
     * Log app lifecycle events
     */
    fun logLifecycle(tag: String, event: String, details: String? = null) {
        val detailsString = details?.let { " - $it" } ?: ""
        i(tag, "🔄 Lifecycle: $event$detailsString")
    }

    /**
     * Log authentication events
     */
    fun logAuth(tag: String, event: String, userId: String? = null, isSuccess: Boolean = true) {
        val emoji = if (isSuccess) "🔐" else "🚫"
        val userString = userId?.let { " (user: $it)" } ?: ""
        i(tag, "$emoji Auth: $event$userString")
    }

    /**
     * Log data operation
     */
    fun logDataOperation(tag: String, operation: String, dataType: String, count: Int? = null, isSuccess: Boolean = true) {
        val emoji = if (isSuccess) "💾" else "❌"
        val countString = count?.let { " ($it items)" } ?: ""
        i(tag, "$emoji Data: $operation $dataType$countString")
    }

    /**
     * Log database operation (alias for logDataOperation)
     */
    fun logDatabase(tag: String, operation: String, details: String? = null) {
        val detailsString = details?.let { " - $it" } ?: ""
        i(tag, "🗄️ Database: $operation$detailsString")
    }

    /**
     * Log file operation
     */
    fun logFile(tag: String, operation: String, fileName: String? = null, isSuccess: Boolean = true) {
        val emoji = if (isSuccess) "📁" else "❌"
        val fileString = fileName?.let { " ($it)" } ?: ""
        i(tag, "$emoji File: $operation$fileString")
    }

    /**
     * Log UI operation
     */
    fun logUI(tag: String, operation: String, component: String? = null) {
        val componentString = component?.let { " ($it)" } ?: ""
        i(tag, "🎨 UI: $operation$componentString")
    }
}

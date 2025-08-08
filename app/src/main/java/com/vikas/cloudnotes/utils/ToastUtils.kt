package com.vikas.cloudnotes.utils

import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes

/**
 * Utility class for displaying toast messages with consistent styling and logging
 */
object ToastUtils {

    private const val TAG = "ToastUtils"

    /**
     * Show a short success toast message
     */
    fun showSuccess(context: Context, message: String) {
        AppLogger.logUI(TAG, "Showing success toast", "message=$message")
        Toast.makeText(context, "✅ $message", Toast.LENGTH_SHORT).show()
    }

    /**
     * Show a short success toast message from string resource
     */
    fun showSuccess(context: Context, @StringRes messageRes: Int) {
        val message = context.getString(messageRes)
        showSuccess(context, message)
    }

    /**
     * Show a short error toast message
     */
    fun showError(context: Context, message: String) {
        AppLogger.logUI(TAG, "Showing error toast", "message=$message")
        AppLogger.w(TAG, "Error toast displayed: $message")
        Toast.makeText(context, "❌ $message", Toast.LENGTH_LONG).show()
    }

    /**
     * Show a short error toast message from string resource
     */
    fun showError(context: Context, @StringRes messageRes: Int) {
        val message = context.getString(messageRes)
        showError(context, message)
    }

    /**
     * Show a short warning toast message
     */
    fun showWarning(context: Context, message: String) {
        AppLogger.logUI(TAG, "Showing warning toast", "message=$message")
        AppLogger.w(TAG, "Warning toast displayed: $message")
        Toast.makeText(context, "⚠️ $message", Toast.LENGTH_SHORT).show()
    }

    /**
     * Show a short warning toast message from string resource
     */
    fun showWarning(context: Context, @StringRes messageRes: Int) {
        val message = context.getString(messageRes)
        showWarning(context, message)
    }

    /**
     * Show a short info toast message
     */
    fun showInfo(context: Context, message: String) {
        AppLogger.logUI(TAG, "Showing info toast", "message=$message")
        Toast.makeText(context, "ℹ️ $message", Toast.LENGTH_SHORT).show()
    }

    /**
     * Show a short info toast message from string resource
     */
    fun showInfo(context: Context, @StringRes messageRes: Int) {
        val message = context.getString(messageRes)
        showInfo(context, message)
    }

    /**
     * Show a long toast message
     */
    fun showLong(context: Context, message: String) {
        AppLogger.logUI(TAG, "Showing long toast", "message=$message")
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    /**
     * Show a short toast message
     */
    fun showShort(context: Context, message: String) {
        AppLogger.logUI(TAG, "Showing short toast", "message=$message")
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    /**
     * Show an authentication-related toast message
     */
    fun showAuthMessage(context: Context, message: String, isSuccess: Boolean = true) {
        AppLogger.logAuth(TAG, "Auth toast displayed", "message=$message, isSuccess=$isSuccess")
        val emoji = if (isSuccess) "🔐" else "🚫"
        val duration = if (isSuccess) Toast.LENGTH_SHORT else Toast.LENGTH_LONG
        Toast.makeText(context, "$emoji $message", duration).show()
    }

    /**
     * Show a note operation toast message
     */
    fun showNoteMessage(context: Context, operation: String, isSuccess: Boolean = true) {
        val emoji = if (isSuccess) "📝" else "❌"
        val message = if (isSuccess) {
            when (operation.lowercase()) {
                "create", "created" -> "Note created successfully"
                "update", "updated" -> "Note updated successfully"
                "delete", "deleted" -> "Note deleted successfully"
                "save", "saved" -> "Note saved successfully"
                else -> "Note operation completed"
            }
        } else {
            "Failed to $operation note"
        }

        AppLogger.logDataOperation(TAG, "Note toast displayed", operation, isSuccess = isSuccess)
        Toast.makeText(context, "$emoji $message", Toast.LENGTH_SHORT).show()
    }

    /**
     * Show a network-related toast message
     */
    fun showNetworkMessage(context: Context, message: String, isOnline: Boolean = true) {
        val emoji = if (isOnline) "🌐" else "📡"
        AppLogger.logUI(TAG, "Network toast displayed", "message=$message, isOnline=$isOnline")
        Toast.makeText(context, "$emoji $message", Toast.LENGTH_SHORT).show()
    }
}

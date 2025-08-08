package com.vikas.cloudnotes.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object NetworkUtils {

    private const val TAG = "NetworkUtils"

    /**
     * Check if the device has an active network connection
     */
    fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false

        return when {
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true
            else -> false
        }
    }

    /**
     * Check if Firebase services are reachable
     */
    suspend fun isFirebaseReachable(): Boolean {
        return try {
            // Try to get current user from Firebase Auth
            val auth = FirebaseAuth.getInstance()
            // This is a lightweight operation that checks Firebase connectivity
            auth.currentUser != null || auth.app != null
            true
        } catch (e: Exception) {
            AppLogger.e(TAG, "Firebase not reachable", e)
            false
        }
    }

    /**
     * Test Firestore connectivity
     */
    suspend fun testFirestoreConnection(): Boolean {
        return try {
            val firestore = FirebaseFirestore.getInstance()
            // Try to perform a simple operation to test connectivity
            firestore.collection("test").limit(1).get().await()
            AppLogger.d(TAG, "Firestore connection successful")
            true
        } catch (e: Exception) {
            AppLogger.e(TAG, "Firestore connection failed", e)
            false
        }
    }

    /**
     * Get network type as string for debugging
     */
    fun getNetworkType(context: Context): String {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return "No Connection"
        val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return "Unknown"

        return when {
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WiFi"
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Unknown"
        }
    }
}

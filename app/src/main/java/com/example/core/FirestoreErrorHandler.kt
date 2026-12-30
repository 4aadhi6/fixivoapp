package com.example.core

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val errorCode = (rootError as? FirebaseFirestoreException)?.code?.name ?: rootError.javaClass.simpleName

    val summaryJson = if (BuildConfig.DEBUG) {
        val currentUser = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        }

        val providerInfoList = currentUser?.providerData?.map { provider ->
            JSONObject().apply {
                put("providerId", provider.providerId)
                put("email", provider.email)
            }
        } ?: emptyList()

        val authInfoJson = JSONObject().apply {
            put("userId", currentUser?.uid)
            put("email", currentUser?.email)
            put("emailVerified", currentUser?.isEmailVerified)
            put("tenantId", currentUser?.tenantId)
            put("providerInfo", JSONArray(providerInfoList))
        }

        JSONObject().apply {
            put("code", errorCode)
            put("error", rootError.message ?: rootError.toString())
            put("operationType", operationType.value)
            put("path", path)
            put("authInfo", authInfoJson)
        }.toString()
    } else {
        JSONObject().apply {
            put("code", errorCode)
            put("operationType", operationType.value)
            put("path", path.orEmpty())
        }.toString()
    }

    Log.e("FirestoreError", "Firestore Error: $summaryJson")
    return summaryJson
}

fun userFriendlyErrorMessage(error: Throwable, fallback: String): String {
    val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError != null) {
        return when (firestoreError.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "You don't have permission to perform this action."
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Please sign in again to continue."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Service temporarily unavailable. Check your internet connection."
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "The request timed out. Please try again."
            FirebaseFirestoreException.Code.NOT_FOUND ->
                "The requested record could not be found."
            FirebaseFirestoreException.Code.ALREADY_EXISTS ->
                "This record already exists."
            FirebaseFirestoreException.Code.ABORTED ->
                "This update conflicted with another change. Please retry."
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                "Too many requests right now. Please wait a moment and retry."
            FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                "This action can't be completed in the current state."
            FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
                "Some details look invalid. Please review and try again."
            else -> fallback
        }
    }
    if (error is IllegalArgumentException || error is IllegalStateException) {
        val msg = error.message?.trim()
        if (!msg.isNullOrEmpty() && msg.length <= 160 && !msg.contains("com.google.") && !msg.contains("Exception")) {
            return msg
        }
    }
    return fallback
}

fun unwrapFlowErrorMessage(error: Throwable, fallback: String): String {
    val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) {
        throw error
    }
    return userFriendlyErrorMessage(firestoreError ?: error, fallback)
}


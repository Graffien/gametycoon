package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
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

internal fun buildSanitizedFirestoreErrorPayload(
    errorMessage: String,
    operationType: OperationType,
    path: String?,
    userId: String?,
    emailVerified: Boolean?,
    tenantId: String?,
    providerIds: List<String>
): String {
    val providerInfoList = providerIds.map { providerId ->
        JSONObject().apply {
            put("providerId", providerId)
        }
    }

    val authInfoJson = JSONObject().apply {
        put("userId", userId)
        put("emailVerified", emailVerified)
        put("tenantId", tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", errorMessage)
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    return errorInfoJson.toString()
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

    val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
    val providerIds = currentUser?.providerData?.map { it.providerId } ?: emptyList()

    val jsonString = buildSanitizedFirestoreErrorPayload(
        errorMessage = rootError.message ?: rootError.toString(),
        operationType = operationType,
        path = path,
        userId = currentUser?.uid,
        emailVerified = currentUser?.isEmailVerified,
        tenantId = currentUser?.tenantId,
        providerIds = providerIds
    )

    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

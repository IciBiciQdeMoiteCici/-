package com.example.data.remote

import android.util.Log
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
    WRITE("write")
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

    val currentUser = Firebase.auth.currentUser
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

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun friendlyFirestoreMessage(error: Throwable): String {
    val root = generateSequence(error) { it.cause }.lastOrNull() ?: error
    val msg = (error.message.orEmpty() + " " + root.message.orEmpty()).lowercase()
    return when {
        "permission_denied" in msg -> "Нямате права за тази операция или данните са невалидни."
        "deadline_exceeded" in msg || "timeout" in msg || root is java.net.SocketTimeoutException ->
            "Връзката със сървъра отне твърде дълго време. Проверете интернет сигнала и опитайте отново."
        "unavailable" in msg ||
            "network" in msg ||
            "unable to resolve host" in msg ||
            "failed to connect" in msg ||
            root is java.net.UnknownHostException ||
            root is java.net.ConnectException ->
            "Няма стабилна интернет връзка. Проверете мрежата и опитайте отново."
        "quota exceeded" in msg -> "Дневният лимит на базата данни е достигнат. Опитайте по-късно."
        else -> error.localizedMessage ?: "Възникна грешка при връзка със сървъра."
    }
}

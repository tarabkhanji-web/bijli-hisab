package com.example.data.remote

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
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

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = FirebaseAuth.getInstance().currentUser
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

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val cnicMasked: String = "",
    val cnicDistrict: String = "",
    val cnicProvince: String = "",
    val selectedDisco: String = "LESCO",
    val selectedZoneLabel: String = "",
    val languageCode: String = "ur",
    val referenceNumber: String = "",
    val meterLocation: String = "",
    val lastReadingDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class CloudProfileRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeUserProfile(uid: String): Flow<CloudUserProfile?> = flow {
        require(uid.isNotBlank() && auth.currentUser?.uid == uid) {
            "Authenticated UID mismatch while observing profile."
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        CloudUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(
        email: String,
        displayName: String,
        cnicMasked: String,
        cnicDistrict: String,
        cnicProvince: String,
        selectedDisco: String,
        selectedZoneLabel: String,
        languageCode: String,
        referenceNumber: String,
        meterLocation: String,
        lastReadingDateMillis: Long
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val cleanLang = if (languageCode == "en") "en" else "ur"
            val cleanDisco = selectedDisco.take(16).ifBlank { "LESCO" }
            val safeDate = lastReadingDateMillis.coerceAtLeast(0L)

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createPayload = mapOf<String, Any?>(
                    "uid" to uid,
                    "email" to email.take(160),
                    "displayName" to displayName.take(120),
                    "cnicMasked" to cnicMasked.take(32),
                    "cnicDistrict" to cnicDistrict.take(80),
                    "cnicProvince" to cnicProvince.take(60),
                    "selectedDisco" to cleanDisco,
                    "selectedZoneLabel" to selectedZoneLabel.take(100),
                    "languageCode" to cleanLang,
                    "referenceNumber" to referenceNumber.take(32),
                    "meterLocation" to meterLocation.take(160),
                    "lastReadingDateMillis" to safeDate,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            } else {
                // Partial update: preserve immutable uid & createdAt
                val updatePayload = mapOf<String, Any?>(
                    "email" to email.take(160),
                    "displayName" to displayName.take(120),
                    "cnicMasked" to cnicMasked.take(32),
                    "cnicDistrict" to cnicDistrict.take(80),
                    "cnicProvince" to cnicProvince.take(60),
                    "selectedDisco" to cleanDisco,
                    "selectedZoneLabel" to selectedZoneLabel.take(100),
                    "languageCode" to cleanLang,
                    "referenceNumber" to referenceNumber.take(32),
                    "meterLocation" to meterLocation.take(160),
                    "lastReadingDateMillis" to safeDate,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}

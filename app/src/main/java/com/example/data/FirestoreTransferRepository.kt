package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    GET("get"),
    LIST("list"),
    WRITE("write")
}

fun handleFirestoreError(
    exception: Exception,
    operationType: OperationType,
    path: String?
) {
    val auth = try {
        FirebaseAuth.getInstance()
    } catch (_: Throwable) {
        null
    }
    val currentUser = auth?.currentUser

    val providerInfoArray = JSONArray()
    currentUser?.providerData?.forEach { profile ->
        val providerObj = JSONObject().apply {
            put("providerId", profile.providerId)
            put("displayName", profile.displayName ?: JSONObject.NULL)
            put("email", profile.email ?: JSONObject.NULL)
            put("photoUrl", profile.photoUrl?.toString() ?: JSONObject.NULL)
        }
        providerInfoArray.put(providerObj)
    }

    val authInfo = JSONObject().apply {
        put("userId", currentUser?.uid ?: JSONObject.NULL)
        put("email", currentUser?.email ?: JSONObject.NULL)
        put("emailVerified", currentUser?.isEmailVerified ?: JSONObject.NULL)
        put("isAnonymous", currentUser?.isAnonymous ?: JSONObject.NULL)
        put("tenantId", currentUser?.tenantId ?: JSONObject.NULL)
        put("providerInfo", providerInfoArray)
    }

    val errInfo = JSONObject().apply {
        put("error", exception.message ?: "Unknown Firestore exception")
        put("operationType", operationType.value)
        put("path", path ?: JSONObject.NULL)
        put("authInfo", authInfo)
    }

    val jsonString = errInfo.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString", exception)
}

@Keep
@IgnoreExtraProperties
data class CloudTransferRecord(
    @DocumentId val docId: String = "",
    val userId: String = "",
    val transferId: Long = 0L,
    val fileName: String = "",
    val mimeType: String = "",
    val sizeBytes: Int = 0,
    val sha256: String = "",
    val channel: String = "",
    val direction: String = "SENT",
    val chunkSize: Int = 512,
    val totalChunks: Int = 1,
    val generationSize: Int = 32,
    val packetsProcessed: Int = 1,
    val overheadPercent: Double = 0.0,
    val throughputBytesPerSec: Double = 0.0,
    val encrypted: Boolean = false,
    val verifiedSha256: Boolean = true,
    val durationMs: Long = 0L,
    val payloadPreviewText: String = "",
    val payloadHexSnippet: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toTransferRecordEntity(): TransferRecordEntity {
        val tsMillis = createdAt?.toDate()?.time
            ?: updatedAt?.toDate()?.time
            ?: System.currentTimeMillis()
        return TransferRecordEntity(
            id = transferId,
            transferId = transferId,
            fileName = fileName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            sha256 = sha256,
            channel = channel,
            direction = direction,
            chunkSize = chunkSize,
            totalChunks = totalChunks,
            generationSize = generationSize,
            packetsProcessed = packetsProcessed,
            overheadPercent = overheadPercent.toFloat(),
            throughputBytesPerSec = throughputBytesPerSec.toFloat(),
            encrypted = encrypted,
            verifiedSha256 = verifiedSha256,
            durationMs = durationMs,
            payloadPreviewText = payloadPreviewText,
            payloadHexSnippet = payloadHexSnippet,
            timestamp = tsMillis
        )
    }
}

class FirestoreTransferRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(
            appContext.getString(R.string.firestore_database_id)
        )
    }

    fun observeUserTransfers(userId: String): Flow<List<TransferRecordEntity>> {
        val path = "users/$userId/transfers"
        return db.collection(path)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CloudTransferRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toTransferRecordEntity()
                }
            }
            .catch { e ->
                if (e is Exception) {
                    handleFirestoreError(e, OperationType.LIST, path)
                }
                emit(emptyList())
            }
    }

    suspend fun saveTransferToCloud(
        userId: String,
        record: TransferRecordEntity
    ): Result<Unit> {
        val docId = "tx_${record.transferId}"
        val path = "users/$userId/transfers/$docId"
        return try {
            val payload = mapOf(
                "userId" to userId,
                "transferId" to record.transferId,
                "fileName" to record.fileName.take(256).ifBlank { "omnishare_payload.bin" },
                "mimeType" to record.mimeType.take(128).ifBlank { "application/octet-stream" },
                "sizeBytes" to record.sizeBytes.coerceIn(0, 104857600),
                "sha256" to record.sha256.take(128).padEnd(8, '0'),
                "channel" to record.channel.take(64).ifBlank { "OPTICAL QR" },
                "direction" to if (record.direction in listOf("SENT", "RECEIVED", "LAB_BENCHMARK")) {
                    record.direction
                } else {
                    "SENT"
                },
                "chunkSize" to record.chunkSize.coerceIn(16, 4096),
                "totalChunks" to record.totalChunks.coerceIn(1, 1000000),
                "generationSize" to record.generationSize.coerceIn(1, 1024),
                "packetsProcessed" to record.packetsProcessed.coerceIn(0, 10000000),
                "overheadPercent" to record.overheadPercent.coerceAtLeast(0f).toDouble(),
                "throughputBytesPerSec" to record.throughputBytesPerSec.coerceAtLeast(0f).toDouble(),
                "encrypted" to record.encrypted,
                "verifiedSha256" to record.verifiedSha256,
                "durationMs" to record.durationMs.coerceAtLeast(0L),
                "payloadPreviewText" to record.payloadPreviewText.take(1800),
                "payloadHexSnippet" to record.payloadHexSnippet.take(1800),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransferFromCloud(
        userId: String,
        transferId: Long
    ): Result<Unit> {
        val docId = "tx_$transferId"
        val path = "users/$userId/transfers/$docId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

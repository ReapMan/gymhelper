package com.example.gymtracker.data.cloud

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.example.gymtracker.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

data class CloudUser(
    val uid: String,
    val email: String?,
    val displayName: String?
)

data class CloudBackupMeta(
    val id: String = "latest",
    val updatedAt: Long,
    val sizeBytes: Int,
    val sessionsCount: Int = 0,
    val setsCount: Int = 0,
    val appVersion: String = ""
)

sealed class CloudUploadResult {
    data class Success(val updatedAt: Long) : CloudUploadResult()
    data class BlockedByRicherCloud(
        val cloudSessions: Int,
        val cloudSets: Int,
        val localSessions: Int,
        val localSets: Int
    ) : CloudUploadResult()
    data class Failure(val error: Throwable) : CloudUploadResult()
}

object FirebaseCloudBackupManager {

    private const val MAX_FIRESTORE_JSON_BYTES = 950_000
    private const val MAX_HISTORY_SNAPSHOTS = 7

    fun currentUser(): CloudUser? = runCatching {
        FirebaseAuth.getInstance().currentUser?.let {
            CloudUser(uid = it.uid, email = it.email, displayName = it.displayName)
        }
    }.getOrNull()

    suspend fun signInWithGoogle(activityContext: Context, webClientId: String): Result<CloudUser> {
        return runCatching {
            val credentialManager = CredentialManager.create(activityContext)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(
                request = request,
                context = activityContext
            )

            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = FirebaseAuth.getInstance().signInWithCredential(firebaseCred).await()
            val user = authResult.user ?: error("Не удалось получить профиль пользователя")

            CloudUser(
                uid = user.uid,
                email = user.email,
                displayName = user.displayName
            )
        }
    }

    fun signOut() {
        runCatching { FirebaseAuth.getInstance().signOut() }
    }

    suspend fun uploadBackup(
        json: String,
        sessionsCount: Int,
        setsCount: Int,
        forceOverwrite: Boolean = false
    ): CloudUploadResult {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
            ?: return CloudUploadResult.Failure(IllegalStateException("Не выполнен вход в аккаунт"))

        val bytes = json.toByteArray(Charsets.UTF_8)
        if (bytes.size > MAX_FIRESTORE_JSON_BYTES) {
            return CloudUploadResult.Failure(
                IllegalStateException("Размер бэкапа (${bytes.size} Б) превышает лимит документа Firestore")
            )
        }

        return try {
            val db = FirebaseFirestore.getInstance()
            val userDoc = db.collection("users").document(uid)
            val latestRef = userDoc.collection("backups").document("latest")

            if (!forceOverwrite) {
                val existing = latestRef.get().await()
                if (existing.exists()) {
                    val cloudSessions = existing.getLong("sessionsCount")?.toInt() ?: 0
                    val cloudSets = existing.getLong("setsCount")?.toInt() ?: 0
                    val isLocalEmptyOrSmaller = cloudSessions > 0 && (
                        sessionsCount == 0 ||
                            sessionsCount < cloudSessions ||
                            (sessionsCount == cloudSessions && setsCount < cloudSets)
                        )
                    if (isLocalEmptyOrSmaller) {
                        return CloudUploadResult.BlockedByRicherCloud(
                            cloudSessions = cloudSessions,
                            cloudSets = cloudSets,
                            localSessions = sessionsCount,
                            localSets = setsCount
                        )
                    }
                }
            }

            val now = System.currentTimeMillis()
            val payload = mapOf(
                "json" to json,
                "updatedAt" to now,
                "sizeBytes" to bytes.size,
                "sessionsCount" to sessionsCount,
                "setsCount" to setsCount,
                "appVersion" to BuildConfig.VERSION_NAME
            )

            latestRef.set(payload).await()

            runCatching {
                val historyRef = userDoc.collection("backup_history")
                historyRef.document(now.toString()).set(payload).await()
                val snapshots = historyRef
                    .orderBy("updatedAt", Query.Direction.DESCENDING)
                    .get()
                    .await()
                snapshots.documents.drop(MAX_HISTORY_SNAPSHOTS).forEach { oldDoc ->
                    oldDoc.reference.delete().await()
                }
            }

            CloudUploadResult.Success(now)
        } catch (t: Throwable) {
            CloudUploadResult.Failure(t)
        }
    }

    suspend fun fetchBackupMeta(): Result<CloudBackupMeta?> {
        return runCatching {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
                ?: error("Не выполнен вход в аккаунт")

            val snapshot = FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .collection("backups")
                .document("latest")
                .get()
                .await()

            if (!snapshot.exists()) return@runCatching null

            CloudBackupMeta(
                id = snapshot.id,
                updatedAt = snapshot.getLong("updatedAt") ?: 0L,
                sizeBytes = snapshot.getLong("sizeBytes")?.toInt() ?: 0,
                sessionsCount = snapshot.getLong("sessionsCount")?.toInt() ?: 0,
                setsCount = snapshot.getLong("setsCount")?.toInt() ?: 0,
                appVersion = snapshot.getString("appVersion") ?: ""
            )
        }
    }

    suspend fun fetchBackupHistory(limit: Long = MAX_HISTORY_SNAPSHOTS.toLong()): Result<List<CloudBackupMeta>> {
        return runCatching {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
                ?: error("Не выполнен вход в аккаунт")

            val querySnapshot = FirebaseFirestore.getInstance()
                .collection("users")
                .document(uid)
                .collection("backup_history")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .await()

            querySnapshot.documents.map { doc ->
                CloudBackupMeta(
                    id = doc.id,
                    updatedAt = doc.getLong("updatedAt") ?: 0L,
                    sizeBytes = doc.getLong("sizeBytes")?.toInt() ?: 0,
                    sessionsCount = doc.getLong("sessionsCount")?.toInt() ?: 0,
                    setsCount = doc.getLong("setsCount")?.toInt() ?: 0,
                    appVersion = doc.getString("appVersion") ?: ""
                )
            }
        }
    }

    suspend fun downloadBackupJson(snapshotId: String? = null): Result<String> {
        return runCatching {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
                ?: error("Не выполнен вход в аккаунт")

            val userDoc = FirebaseFirestore.getInstance().collection("users").document(uid)
            val ref = if (snapshotId.isNullOrBlank() || snapshotId == "latest") {
                userDoc.collection("backups").document("latest")
            } else {
                userDoc.collection("backup_history").document(snapshotId)
            }

            val snapshot = ref.get().await()
            if (!snapshot.exists()) {
                error("В облаке пока нет сохранённого бэкапа")
            }

            snapshot.getString("json")
                ?: error("Повреждённый бэкап в облаке: отсутствует поле json")
        }
    }
}

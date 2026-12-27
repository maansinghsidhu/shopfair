package com.northfield.shopfair.data.remote

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.northfield.shopfair.BuildConfig
import com.northfield.shopfair.domain.RepairEstimate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

data class CloudSyncState(
    val isFirebaseConfigured: Boolean = false,
    val signedInEmail: String? = null,
    val signedInUid: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncedCount: Int = 0,
    val lastStatus: String? = null,
)

class CloudSyncRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val mutableState = MutableStateFlow(CloudSyncState())
    val state: StateFlow<CloudSyncState> = mutableState.asStateFlow()

    fun refreshAuthState() {
        if (FirebaseApp.getApps(context).isEmpty()) {
            mutableState.value = CloudSyncState(isFirebaseConfigured = false)
            return
        }
        val auth = getTenantAuth()
        val user = auth?.currentUser
        mutableState.value = mutableState.value.copy(
            isFirebaseConfigured = true,
            signedInEmail = user?.email,
            signedInUid = user?.uid,
        )
    }

    suspend fun signInWithGoogle(activity: Activity): Result<String> = withContext(Dispatchers.IO) {
        if (FirebaseApp.getApps(context).isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Cloud sync unavailable in offline preview build."))
        }
        val webClientIdRes = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName,
        )
        if (webClientIdRes == 0) {
            return@withContext Result.failure(IllegalStateException("Missing default_web_client_id configuration."))
        }
        val serverClientId = context.getString(webClientIdRes)

        return@withContext runCatching {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(serverClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(activity)
            val result = credentialManager.getCredential(activity, request)
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(result.credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)

            val auth = requireNotNull(getTenantAuth())
            val authResult = auth.signInWithCredential(firebaseCredential).await()
            val user = requireNotNull(authResult.user)
            mutableState.value = mutableState.value.copy(
                isFirebaseConfigured = true,
                signedInEmail = user.email,
                signedInUid = user.uid,
                lastStatus = "Signed in as ${user.email ?: user.uid}",
            )
            user.email ?: user.uid
        }
    }

    fun signOut() {
        getTenantAuth()?.signOut()
        mutableState.value = mutableState.value.copy(
            signedInEmail = null,
            signedInUid = null,
            lastStatus = "Signed out",
        )
    }

    suspend fun syncEstimates(estimates: List<RepairEstimate>): Result<Int> = withContext(Dispatchers.IO) {
        if (FirebaseApp.getApps(context).isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Firebase not configured."))
        }
        val auth = getTenantAuth() ?: return@withContext Result.failure(IllegalStateException("Auth unavailable."))
        val uid = auth.currentUser?.uid
            ?: return@withContext Result.failure(IllegalStateException("Sign in to sync quotes to cloud."))
        val db = getNamedFirestore()
            ?: return@withContext Result.failure(IllegalStateException("Firestore unavailable."))

        mutableState.value = mutableState.value.copy(isSyncing = true)
        return@withContext runCatching {
            for (estimate in estimates) {
                val payload = mapOf(
                    "id" to estimate.id,
                    "title" to estimate.title,
                    "vehicleLabel" to estimate.vehicleLabel,
                    "shopName" to estimate.shopName,
                    "updatedAtMillis" to estimate.updatedAtMillis,
                    "json" to json.encodeToString(RepairEstimate.serializer(), estimate),
                )
                db.collection("users").document(uid)
                    .collection("records").document("repair_estimates")
                    .collection("items").document(estimate.id)
                    .set(payload, SetOptions.merge())
                    .await()

                for (line in estimate.lines) {
                    val lineDoc = mapOf(
                        "id" to line.id,
                        "estimateId" to estimate.id,
                        "description" to line.description,
                        "laborHoursCharged" to line.laborHoursCharged,
                        "partCostQuoted" to line.partCostQuoted,
                        "partType" to line.partType.name,
                    )
                    db.collection("users").document(uid)
                        .collection("records").document("estimate_lines")
                        .collection("items").document(line.id)
                        .set(lineDoc, SetOptions.merge())
                        .await()
                }
            }
            mutableState.value = mutableState.value.copy(
                isSyncing = false,
                lastSyncedCount = estimates.size,
                lastStatus = "Synced ${estimates.size} quotes",
            )
            estimates.size
        }.onFailure { err ->
            mutableState.value = mutableState.value.copy(
                isSyncing = false,
                lastStatus = err.localizedMessage,
            )
        }
    }

    private fun getTenantAuth(): FirebaseAuth? {
        return runCatching {
            FirebaseAuth.getInstance().apply {
                setTenantId(BuildConfig.FIREBASE_TENANT_ID)
            }
        }.getOrNull()
    }

    private fun getNamedFirestore(): FirebaseFirestore? {
        return runCatching {
            FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)
        }.getOrNull()
    }
}

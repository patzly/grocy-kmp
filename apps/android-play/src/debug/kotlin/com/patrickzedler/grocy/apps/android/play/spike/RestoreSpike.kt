package com.patrickzedler.grocy.apps.android.play.spike

import android.content.Context
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CreateRestoreCredentialRequest
import androidx.credentials.CreateRestoreCredentialResponse
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetRestoreCredentialOption
import androidx.credentials.RestoreCredential
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.restorecredential.E2eeUnavailableException
import java.io.File
import java.security.SecureRandom
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

/**
 * Temporary experiment: can a Restore Credential carry a secret of the app (its user id) to a new
 * device, without a WebAuthn server? Debug builds only, see plan-play-anforderungen.md, step 1.
 */
internal class RestoreSpike(private val context: Context, private val log: (String) -> Unit) {

    private val credentialManager = CredentialManager.create(context)

    // Backed up with the app's files, so a restored device can compare the user id it gets back
    private val secretFile = File(context.filesDir, SECRET_FILE)

    fun logDevice() {
        val gms = runCatching {
            context.packageManager.getPackageInfo(GMS_PACKAGE, 0).longVersionCodeCompat()
        }.getOrNull()
        log("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), Play services $gms")
        log("Secret file: ${if (secretFile.exists()) secretFile.readText() else "none"}")
    }

    /** The rpId the key was created with, kept with the secret. */
    fun storedRpId(): String? =
        if (secretFile.exists()) secretFile.readText().substringBefore(' ') else null

    /** Tries every candidate rpId: create, then get with the same rpId. */
    suspend fun probe() {
        for (rpId in PROBE_RP_IDS) {
            log("--- rpId $rpId")
            if (create(rpId)) get(rpId)
        }
        log("--- get with another rpId than the last key was created with")
        get(PROBE_RP_IDS.first())
    }

    /** Creates the key that a backup should carry over, cloud first, else device to device. */
    suspend fun create(rpId: String): Boolean {
        val secret = randomBase64Url(SECRET_BYTES)
        val requestJson = creationOptions(rpId, secret)
        val response = try {
            try {
                createWith(requestJson, cloudBackup = true)
            } catch (e: E2eeUnavailableException) {
                log("Cloud backup unavailable (${e.message}), retrying device to device only")
                createWith(requestJson, cloudBackup = false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: CreateCredentialException) {
            log("CREATE FAILED ${e.javaClass.name} type=${e.type} message=${e.message}")
            return false
        } catch (e: Exception) {
            log("CREATE FAILED ${e.javaClass.name} message=${e.message}")
            return false
        }
        secretFile.writeText("$rpId $secret")
        log("CREATED rpId=$rpId secret=$secret")
        log("response=${response.responseJson}")
        return true
    }

    private suspend fun createWith(
        requestJson: String,
        cloudBackup: Boolean,
    ): CreateRestoreCredentialResponse {
        val response = credentialManager.createCredential(
            context,
            CreateRestoreCredentialRequest(requestJson, isCloudBackupEnabled = cloudBackup),
        )
        log("cloudBackup=$cloudBackup")
        return response as CreateRestoreCredentialResponse
    }

    /** Gets the key and compares its user id with the secret the key was created with. */
    suspend fun get(rpId: String) {
        val requestJson = JSONObject()
            .put("challenge", randomBase64Url(CHALLENGE_BYTES))
            .put("allowCredentials", JSONArray())
            .put("rpId", rpId)
            .put("userVerification", "discouraged")
            .toString()
        val credential = try {
            credentialManager.getCredential(
                context,
                GetCredentialRequest(listOf(GetRestoreCredentialOption(requestJson))),
            ).credential
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            log("GET FAILED rpId=$rpId ${e.javaClass.name} type=${e.type} message=${e.message}")
            return
        } catch (e: Exception) {
            log("GET FAILED rpId=$rpId ${e.javaClass.name} message=${e.message}")
            return
        }
        if (credential !is RestoreCredential) {
            log("GET returned ${credential.javaClass.name}")
            return
        }
        val responseJson = credential.authenticationResponseJson
        log("GOT rpId=$rpId response=$responseJson")
        val response = JSONObject(responseJson).optJSONObject("response")
        val userHandle = response?.optString("userHandle").orEmpty()
        val clientData = response?.optString("clientDataJSON")
            ?.let { String(Base64.decode(it, BASE64_URL)) }
        log("clientDataJSON=$clientData")
        val expected = if (secretFile.exists()) secretFile.readText().substringAfter(' ') else null
        log(
            when {
                expected == null -> "USER HANDLE $userHandle, no secret file to compare with"
                normalize(userHandle) == normalize(expected) -> "USER HANDLE MATCHES the secret"
                else -> "USER HANDLE DIFFERS: got $userHandle, expected $expected"
            },
        )
    }

    suspend fun clear() {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
            credentialManager.clearCredentialState(
                ClearCredentialStateRequest(
                    ClearCredentialStateRequest.TYPE_CLEAR_RESTORE_CREDENTIAL,
                ),
            )
            secretFile.delete()
            log("CLEARED")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log("CLEAR FAILED ${e.javaClass.name} message=${e.message}")
        }
    }

    private fun creationOptions(rpId: String, userId: String): String = JSONObject()
        .put("challenge", randomBase64Url(CHALLENGE_BYTES))
        .put("rp", JSONObject().put("name", "Grocy").put("id", rpId))
        .put(
            "user",
            JSONObject().put("id", userId).put("name", "grocy").put("displayName", "Grocy"),
        )
        .put(
            "pubKeyCredParams",
            JSONArray().put(JSONObject().put("type", "public-key").put("alg", ES256)),
        )
        .put("attestation", "none")
        .put("excludeCredentials", JSONArray())
        .put(
            "authenticatorSelection",
            JSONObject()
                .put("requireResidentKey", true)
                .put("residentKey", "required")
                .put("userVerification", "required"),
        )
        .toString()

    companion object {
        const val TAG = "RestoreSpike"
        const val DEFAULT_RP_ID = "patrickzedler.com"

        // Ours, a domain that is not ours (shows whether Asset Links are checked), the package
        private val PROBE_RP_IDS = listOf(
            "patrickzedler.com",
            "example.com",
            "com.patrickzedler.grocy",
            "localhost",
        )

        private const val SECRET_FILE = "restore_spike_secret.txt"
        private const val GMS_PACKAGE = "com.google.android.gms"
        private const val SECRET_BYTES = 32
        private const val CHALLENGE_BYTES = 32
        private const val ES256 = -7
        private const val BASE64_URL = Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP

        fun logToLogcat(message: String) {
            Log.i(TAG, message)
        }

        private fun randomBase64Url(bytes: Int): String =
            Base64.encodeToString(ByteArray(bytes).also(SecureRandom()::nextBytes), BASE64_URL)

        // Same bytes whatever padding or alphabet the response uses
        private fun normalize(base64: String): String =
            Base64.encodeToString(Base64.decode(base64, BASE64_URL), BASE64_URL)

        @Suppress("DEPRECATION")
        private fun android.content.pm.PackageInfo.longVersionCodeCompat(): Long =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                longVersionCode
            } else {
                versionCode.toLong()
            }
    }
}

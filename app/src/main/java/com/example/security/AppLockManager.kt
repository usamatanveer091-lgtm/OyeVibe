package com.example.security

import android.content.Context
import android.util.Base64
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import java.security.MessageDigest
import java.security.SecureRandom

enum class BiometricAvailability {
  READY,
  NOT_ENROLLED,
  UNAVAILABLE,
}

data class AppLockConfig(
  val isEnabled: Boolean = false,
  val fingerprintEnabled: Boolean = false,
  val securityQuestion: String = "",
  val hasRecoveryQuestion: Boolean = false,
)

class AppLockManager(context: Context) {

  private val prefs = context.applicationContext.getSharedPreferences(
    PREFS_NAME,
    Context.MODE_PRIVATE,
  )

  companion object {
    private const val PREFS_NAME = "oyevibe_app_lock_prefs"
    private const val ALLOWED_BIOMETRICS =
      BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

    val PRESET_RECOVERY_QUESTIONS = listOf(
      "What is your favourite city?",
      "What is your best friend's name?",
      "What was your childhood nickname?",
      "What is your favourite food?",
    )
  }

  fun getConfig(uid: String): AppLockConfig {
    if (uid.isBlank()) return AppLockConfig()
    val hash = prefs.getString(key(uid, "pw_hash"), null)
    val enabled = !hash.isNullOrBlank()
    val fp = enabled && prefs.getBoolean(key(uid, "fp_enabled"), false)
    val question = prefs.getString(key(uid, "rec_q"), "") ?: ""
    val answerHash = prefs.getString(key(uid, "rec_a_hash"), null)
    return AppLockConfig(
      isEnabled = enabled,
      fingerprintEnabled = fp,
      securityQuestion = question,
      hasRecoveryQuestion = question.isNotBlank() && !answerHash.isNullOrBlank(),
    )
  }

  fun isLockEnabled(uid: String): Boolean = getConfig(uid).isEnabled

  fun savePasswordAndRecovery(
    uid: String,
    password: String,
    enableFingerprint: Boolean,
    securityQuestion: String,
    securityAnswer: String,
  ) {
    if (uid.isBlank()) return
    val pwSalt = generateSalt()
    val pwHash = sha256(pwSalt, password)
    val editor = prefs.edit()
      .putString(key(uid, "pw_salt"), pwSalt)
      .putString(key(uid, "pw_hash"), pwHash)
      .putBoolean(key(uid, "fp_enabled"), enableFingerprint)

    val cleanQ = securityQuestion.trim()
    val cleanA = normalizeAnswer(securityAnswer)
    if (cleanQ.isNotEmpty() && cleanA.isNotEmpty()) {
      val ansSalt = generateSalt()
      val ansHash = sha256(ansSalt, cleanA)
      editor
        .putString(key(uid, "rec_q"), cleanQ)
        .putString(key(uid, "rec_a_salt"), ansSalt)
        .putString(key(uid, "rec_a_hash"), ansHash)
    }
    editor.apply()
  }

  fun setFingerprintEnabled(uid: String, enabled: Boolean) {
    if (uid.isBlank() || !isLockEnabled(uid)) return
    prefs.edit().putBoolean(key(uid, "fp_enabled"), enabled).apply()
  }

  fun verifyPassword(uid: String, candidate: String): Boolean {
    if (uid.isBlank() || candidate.isEmpty()) return false
    val salt = prefs.getString(key(uid, "pw_salt"), null) ?: return false
    val expected = prefs.getString(key(uid, "pw_hash"), null) ?: return false
    val actual = sha256(salt, candidate)
    return constantTimeEquals(expected, actual)
  }

  fun verifyRecoveryAnswer(uid: String, candidate: String): Boolean {
    if (uid.isBlank()) return false
    val normalized = normalizeAnswer(candidate)
    if (normalized.isEmpty()) return false
    val salt = prefs.getString(key(uid, "rec_a_salt"), null) ?: return false
    val expected = prefs.getString(key(uid, "rec_a_hash"), null) ?: return false
    val actual = sha256(salt, normalized)
    return constantTimeEquals(expected, actual)
  }

  fun disableAppLock(uid: String) {
    if (uid.isBlank()) return
    prefs.edit()
      .remove(key(uid, "pw_salt"))
      .remove(key(uid, "pw_hash"))
      .remove(key(uid, "fp_enabled"))
      .remove(key(uid, "rec_q"))
      .remove(key(uid, "rec_a_salt"))
      .remove(key(uid, "rec_a_hash"))
      .apply()
  }

  fun canUseBiometric(context: Context): BiometricAvailability {
    val manager = BiometricManager.from(context)
    return when (manager.canAuthenticate(ALLOWED_BIOMETRICS)) {
      BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.READY
      BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NOT_ENROLLED
      else -> BiometricAvailability.UNAVAILABLE
    }
  }

  fun launchBiometricPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    negativeButtonText: String = "Use App Password",
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
  ) {
    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
      activity,
      executor,
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          super.onAuthenticationSucceeded(result)
          onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          super.onAuthenticationError(errorCode, errString)
          if (
            errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
            errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
            errorCode != BiometricPrompt.ERROR_CANCELED
          ) {
            onError(errString.toString())
          }
        }

        override fun onAuthenticationFailed() {
          super.onAuthenticationFailed()
          onError("Fingerprint not recognized. Try again.")
        }
      },
    )

    val info = BiometricPrompt.PromptInfo.Builder()
      .setTitle(title)
      .setSubtitle(subtitle)
      .setNegativeButtonText(negativeButtonText)
      .setAllowedAuthenticators(ALLOWED_BIOMETRICS)
      .setConfirmationRequired(false)
      .build()

    try {
      prompt.authenticate(info)
    } catch (e: Exception) {
      onError(e.localizedMessage ?: "Unable to start fingerprint scanner.")
    }
  }

  suspend fun verifySignedInGoogleAccount(
    context: Context,
    expectedEmail: String?,
  ): Result<Unit> {
    return try {
      val credentialManager = CredentialManager.create(context)
      val googleOption = GetSignInWithGoogleOption.Builder(
        context.getString(R.string.default_web_client_id)
      ).build()
      val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleOption)
        .build()
      val result = credentialManager.getCredential(context = context, request = request)
      val credential = result.credential
      if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val tokenCred = GoogleIdTokenCredential.createFrom(credential.data)
        if (!expectedEmail.isNullOrBlank() &&
          !tokenCred.id.equals(expectedEmail, ignoreCase = true)
        ) {
          return Result.failure(
            IllegalStateException("Selected Google account (${tokenCred.id}) does not match $expectedEmail.")
          )
        }
        Result.success(Unit)
      } else {
        Result.failure(IllegalStateException("Unexpected credential response."))
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w("AppLock", "Google recovery verification cancelled", e)
      Result.failure(IllegalStateException("Verification cancelled."))
    } catch (e: Exception) {
      Log.w("AppLock", "Google recovery verification failed", e)
      Result.failure(e)
    }
  }

  private fun key(uid: String, suffix: String) = "${uid}_$suffix"

  private fun normalizeAnswer(raw: String): String =
    raw.trim().lowercase().replace(Regex("\\s+"), " ")

  private fun generateSalt(): String {
    val bytes = ByteArray(16)
    SecureRandom().nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.NO_WRAP)
  }

  private fun sha256(salt: String, input: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val hash = digest.digest("$salt:$input".toByteArray(Charsets.UTF_8))
    return Base64.encodeToString(hash, Base64.NO_WRAP)
  }

  private fun constantTimeEquals(a: String, b: String): Boolean {
    if (a.length != b.length) return false
    var result = 0
    for (i in a.indices) {
      result = result or (a[i].code xor b[i].code)
    }
    return result == 0
  }
}

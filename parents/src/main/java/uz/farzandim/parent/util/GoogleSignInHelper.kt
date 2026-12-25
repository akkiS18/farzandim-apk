package uz.farzandim.parent.util

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import uz.farzandim.parent.BuildConfig

object GoogleSignInHelper {
    suspend fun signIn(context: Context): Result<String> {
        val serverClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (serverClientId.isBlank()) {
            return Result.failure(
                Exception("Google bilan kirish hali sozlanmagan (GOOGLE_WEB_CLIENT_ID mavjud emas). Hozircha maktab hisobi yoki kod bilan kiring.")
            )
        }

        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .setServerClientId(serverClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val result = credentialManager.getCredential(
                request = request,
                context = context
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                if (googleIdToken.isBlank()) {
                    Result.failure(Exception("Google ID token bo'sh qaytdi"))
                } else {
                    Result.success(googleIdToken)
                }
            } else {
                Result.failure(Exception("Google hisobidan kutilmagan javob olindi"))
            }
        } catch (_: GetCredentialCancellationException) {
            Result.failure(Exception("Google bilan kirish bekor qilindi"))
        } catch (_: NoCredentialException) {
            Result.failure(Exception("Qurilmada Google hisobi topilmadi. Sozlamalardan Google hisobingizni qo'shing."))
        } catch (e: GetCredentialException) {
            Result.failure(Exception(e.errorMessage?.toString()?.takeIf { it.isNotBlank() } ?: "Google Play xizmatlari orqali kirib bo'lmadi"))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Google bilan kirishda xatolik yuz berdi"))
        }
    }
}

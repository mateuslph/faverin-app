package com.mlptech.faverin

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

class GoogleAuthManager(
    private val context: Context,
    private val webClientId: String
) {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val credentialManager = CredentialManager.create(context)

    val usuarioAtual: FirebaseUser?
        get() = auth.currentUser

    suspend fun entrarComGoogle(): Result<FirebaseUser> = runCatching {
        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()

        val result = try {
            credentialManager.getCredential(
                request = request,
                context = context
            )
        } catch (e: GetCredentialCancellationException) {
            error("Login cancelado pelo usuário.")
        } catch (e: NoCredentialException) {
            error(
                "Nenhuma conta Google disponível ou SHA-1/Web Client ID divergente no Firebase. " +
                        "Verifique se há uma conta Google ativa no aparelho e se o SHA-1 da chave de assinatura está cadastrado."
            )
        }

        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential =
                GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = auth.signInWithCredential(firebaseCredential).await()
            authResult.user ?: error("Usuário Firebase nulo após autenticação.")
        } else {
            error("Tipo de credencial inválido retornado pelo Google.")
        }
    }

    suspend fun sair() {
        auth.signOut()
        runCatching {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        }
    }
}
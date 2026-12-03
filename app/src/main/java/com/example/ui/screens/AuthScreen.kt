package com.example.ui.screens

import android.content.Context
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.AcousticAmber
import com.example.ui.theme.EditorialBrandTitleStyle
import com.example.ui.theme.EditorialCardTitleStyle
import com.example.ui.theme.EditorialHeroTitleStyle
import com.example.ui.theme.MatrixEmerald
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OpticalCyan
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.SignalCrimson
import com.example.ui.theme.TelemetryBorder
import com.example.ui.theme.TelemetryTextPrimary
import com.example.ui.theme.TelemetryTextSecondary
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

suspend fun handleSignInResult(result: GetCredentialResponse) {
    val credential = result.credential
    if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCredential =
            GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
        FirebaseAuth.getInstance().signInWithCredential(firebaseCredential).await()
    } else {
        throw IllegalStateException("Unexpected credential type: ${credential.type}")
    }
}

suspend fun attemptAutoSignIn(
    activityContext: Context,
    credentialManager: CredentialManager
): Boolean {
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(activityContext.getString(R.string.default_web_client_id))
        .setAutoSelectEnabled(true)
        .build()

    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    return try {
        val result = credentialManager.getCredential(
            request = request,
            context = activityContext
        )
        handleSignInResult(result)
        true
    } catch (_: NoCredentialException) {
        false
    } catch (_: GetCredentialCancellationException) {
        false
    } catch (e: GetCredentialException) {
        Log.w("Auth", "Silent auto sign-in skipped", e)
        false
    } catch (e: Exception) {
        Log.w("Auth", "Silent auto sign-in failed", e)
        false
    }
}

suspend fun signOut(context: Context, credentialManager: CredentialManager) {
    withContext(NonCancellable) {
        FirebaseAuth.getInstance().signOut()
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.w("Auth", "Failed to clear credential state", e)
        }
    }
}

@Composable
fun AuthScreen(
    modifier: Modifier = Modifier
) {
    val activityContext = LocalContext.current
    val credentialManager = remember { CredentialManager.create(activityContext) }
    val coroutineScope = rememberCoroutineScope()
    var isSigningIn by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(activityContext, credentialManager)
    }

    LiquidGlassBackdrop {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                accentTint = OpticalCyan,
                contentPadding = 22.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(OpticalCyan.copy(alpha = 0.16f))
                                .border(1.dp, OpticalCyan, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = "Omnishare Optical & Acoustic Transport",
                                tint = OpticalCyan,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(id = R.string.app_name),
                                style = EditorialBrandTitleStyle,
                                color = TelemetryTextPrimary
                            )
                            Text(
                                text = "Air-Gapped Optical QR & Acoustic Transfer Suite",
                                style = MaterialTheme.typography.bodySmall,
                                color = TelemetryTextSecondary
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPillBadge("47 GB/s • 60–120 FPS QR", OpticalCyan)
                        StatusPillBadge("100 GB/s Audible FSK", AcousticAmber)
                    }

                    Text(
                        text = "Sign in with Google to synchronize your forensic transfer ledger and cryptographic SHA-256 history across your devices via Firebase Firestore.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TelemetryTextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AuthFeatureRow(
                            icon = Icons.Default.QrCode2,
                            title = "Rateless LT Fountain & Peeling Decoder",
                            subtitle = "Simplex 60–120 FPS QR code loop and 16-MFSK audible transfer",
                            accent = OpticalCyan
                        )
                        AuthFeatureRow(
                            icon = Icons.Default.CloudSync,
                            title = "Cloud-Synced Forensic Transfer Ledger",
                            subtitle = "Real-time Firestore backup of every sent & verified file manifest",
                            accent = MatrixEmerald
                        )
                        AuthFeatureRow(
                            icon = Icons.Default.Lock,
                            title = "Zero-Trust Security & PBKDF2 AES-256-GCM",
                            subtitle = "Per-packet IEEE 802.3 CRC32 and canonical SHA-256 integrity",
                            accent = AcousticAmber
                        )
                    }

                    authErrorMessage?.let { errorMsg ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SignalCrimson.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, SignalCrimson.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = SignalCrimson,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isSigningIn) return@Button
                            authErrorMessage = null
                            isSigningIn = true
                            coroutineScope.launch {
                                val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(
                                    serverClientId = activityContext.getString(R.string.default_web_client_id)
                                ).build()

                                val request = GetCredentialRequest.Builder()
                                    .addCredentialOption(signInWithGoogleOption)
                                    .build()

                                try {
                                    val result = credentialManager.getCredential(
                                        request = request,
                                        context = activityContext
                                    )
                                    handleSignInResult(result)
                                } catch (_: GetCredentialCancellationException) {
                                    // User dismissed picker; return cleanly without showing an error
                                } catch (e: GetCredentialException) {
                                    Log.e("Auth", "Interactive sign-in failed", e)
                                    authErrorMessage = e.message ?: "Google Sign-In failed. Please try again."
                                } catch (e: Exception) {
                                    Log.e("Auth", "Sign-in credential exchange failed", e)
                                    authErrorMessage = e.message ?: "Unable to complete Google Sign-In."
                                } finally {
                                    isSigningIn = false
                                }
                            }
                        },
                        enabled = !isSigningIn,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OpticalCyan,
                            contentColor = ObsidianVoid
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                color = ObsidianVoid,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Signing in with Google...",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = OutfitFamily,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Sensors,
                                contentDescription = "Sign in with Google",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Sign in with Google",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = OutfitFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianSurface.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, TelemetryBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(11.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = EditorialCardTitleStyle,
                    color = TelemetryTextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TelemetryTextSecondary
                )
            }
        }
    }
}

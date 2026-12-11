package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.ui.theme.DashboardCharcoal
import com.example.ui.theme.MidnightAsphalt
import com.example.ui.theme.MutedSand
import com.example.ui.theme.PineSage
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.WarmCream
import com.example.viewmodel.GameUiState

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    firebaseAvailable: Boolean = true,
    onPlayOffline: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(firebaseAvailable) {
        if (firebaseAvailable && credentialManager != null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = { /* Show interactive Sign in with Google button */ },
                scope = scope
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_title_hero_1796975536753),
            contentDescription = "Vintage RV parked at a golden mountain overlook",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MidnightAsphalt.copy(alpha = 0.88f),
                            MidnightAsphalt.copy(alpha = 0.56f),
                            Color.Transparent
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 36.dp, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.widthIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = SunsetAmber.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = SunsetAmber.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(50)
                    )
                ) {
                    Text(
                        text = "A SOLO RV ROAD TRIP",
                        style = MaterialTheme.typography.labelSmall,
                        color = SunsetAmber,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Text(
                    text = "THE LAST MILE",
                    style = MaterialTheme.typography.displayLarge,
                    color = WarmCream
                )

                Text(
                    text = "Restore your father's camper, trace five quiet regions from pine lakes to home, and finish the journal he left behind.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedSand
                )

                Spacer(modifier = Modifier.height(6.dp))

                if (firebaseAvailable && credentialManager != null) {
                    Button(
                        onClick = {
                            isLoading = true
                            errorMsg = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMsg = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SunsetAmber,
                            contentColor = MidnightAsphalt
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MidnightAsphalt,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Connecting Cloud Save…", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Sign in with Google", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Text(
                        text = "Cloud Save syncs Adrian's journey, journal pages, and postcards across devices.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSand.copy(alpha = 0.8f)
                    )
                } else {
                    Button(
                        onClick = onPlayOffline,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SunsetAmber,
                            contentColor = MidnightAsphalt
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("play_offline_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Drive in Local Mode", style = MaterialTheme.typography.labelLarge)
                    }

                    Text(
                        text = "Cloud Save & Maya AI require Firebase config (app/google-services.json) in the build. You can still drive the full 120-mile road trip locally.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSand.copy(alpha = 0.85f)
                    )
                }

                if (errorMsg != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmCream,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TitleOverlayScreen(
    uiState: GameUiState,
    userDisplayName: String,
    onContinueJourney: () -> Unit,
    onNewJourney: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_title_hero_1796975536753),
            contentDescription = "The Last Mile golden-hour landscape backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            MidnightAsphalt.copy(alpha = 0.90f),
                            MidnightAsphalt.copy(alpha = 0.55f),
                            MidnightAsphalt.copy(alpha = 0.15f)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 36.dp, vertical = 22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.widthIn(max = 430.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudDone,
                        contentDescription = "Cloud save active",
                        tint = PineSage,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Cloud Save · $userDisplayName",
                        style = MaterialTheme.typography.labelMedium,
                        color = PineSage
                    )
                }

                Text(
                    text = "THE LAST MILE",
                    style = MaterialTheme.typography.displayLarge,
                    color = WarmCream
                )

                Text(
                    text = "“Take the old camper north until the pines drown out the clock.”",
                    style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                    color = MutedSand
                )

                if (uiState.hasCloudSave && !uiState.isLoadingSave) {
                    Surface(
                        color = DashboardCharcoal.copy(alpha = 0.80f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.border(
                            1.dp,
                            WarmCream.copy(alpha = 0.12f),
                            RoundedCornerShape(12.dp)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = uiState.currentBiome.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WarmCream
                                )
                                Text(
                                    text = "Day ${uiState.dayNumber} · Mile ${"%.1f".format(uiState.routeMiles)} / 120 · ${uiState.formattedClock}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SunsetAmber
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onContinueJourney,
                        enabled = !uiState.isLoadingSave,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SunsetAmber,
                            contentColor = MidnightAsphalt
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("start_journey_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.hasCloudSave) "Continue Road Trip" else "Begin Journey",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (uiState.hasCloudSave) {
                        OutlinedButton(
                            onClick = onNewJourney,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("new_journey_button")
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = null,
                                tint = WarmCream,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Trip", color = WarmCream)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("title_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = MutedSand, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Settings", color = WarmCream)
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MutedSand, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out", color = MutedSand)
                    }
                }
            }
        }
    }
}

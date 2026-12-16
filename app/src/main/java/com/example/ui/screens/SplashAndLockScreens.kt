package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BrandCyanGlow
import com.example.ui.theme.BrandDeepTeal
import com.example.ui.theme.BrandEmeraldGlow
import kotlinx.coroutines.delay

@Composable
fun StartupSplashScreen(
    onFinished: () -> Unit,
) {
    var revealed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.78f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 220f),
        label = "splash_logo_scale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "splash_logo_alpha",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "splash_glow")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_pulse",
    )

    LaunchedEffect(Unit) {
        revealed = true
        delay(2400L)
        onFinished()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BrandDeepTeal,
                        Color(0xFF063247),
                        Color(0xFF04222F),
                    )
                )
            )
            .safeDrawingPadding(),
    ) {
        val isLandscapeCompact = maxWidth >= 560.dp && maxHeight < 460.dp
        val outerSize = if (isLandscapeCompact) 138.dp else 188.dp
        val glowSize = if (isLandscapeCompact) 128.dp else 174.dp
        val logoSize = if (isLandscapeCompact) 104.dp else 144.dp

        val emblem: @Composable () -> Unit = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(outerSize),
            ) {
                Box(
                    modifier = Modifier
                        .size(glowSize)
                        .scale(glowPulse)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    BrandEmeraldGlow.copy(alpha = 0.35f),
                                    BrandCyanGlow.copy(alpha = 0.12f),
                                    Color.Transparent,
                                )
                            )
                        )
                )
                Image(
                    painter = painterResource(id = R.drawable.img_gurda_saathi_logo_1797157922195),
                    contentDescription = "Gurda Saathi logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(logoSize)
                        .scale(scale)
                        .clip(RoundedCornerShape(if (isLandscapeCompact) 24.dp else 34.dp)),
                )
            }
        }

        val textBlock: @Composable (Alignment.Horizontal) -> Unit = { horizAlign ->
            Column(horizontalAlignment = horizAlign) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = if (horizAlign == Alignment.CenterHorizontally) TextAlign.Center else TextAlign.Start,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFA7F3D0),
                    textAlign = if (horizAlign == Alignment.CenterHorizontally) TextAlign.Center else TextAlign.Start,
                )
                Spacer(Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = "Calm Care • Fluids • Labs • Medicines • Comfort",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD0ECFF),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (isLandscapeCompact) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    modifier = Modifier.alpha(alpha),
                ) {
                    emblem()
                    textBlock(Alignment.Start)
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.alpha(alpha),
                ) {
                    emblem()
                    Spacer(Modifier.height(24.dp))
                    textBlock(Alignment.CenterHorizontally)
                }
            }
        }
    }
}

@Composable
fun BiometricLockScreen(
    hasPinConfigured: Boolean,
    pinLength: Int,
    hasBiometricAvailable: Boolean,
    errorMessage: String?,
    onVerifyPin: (String) -> Boolean,
    onRequestFingerprint: () -> Unit,
) {
    var enteredPin by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val displayError = localError ?: errorMessage

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BrandDeepTeal,
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.background,
                    )
                )
            )
            .safeDrawingPadding(),
    ) {
        val isLandscapeCompact = maxWidth >= 560.dp && maxHeight < 620.dp && hasPinConfigured

        val appendDigit: (String) -> Unit = { digit ->
            localError = null
            if (enteredPin.length < pinLength) {
                val candidate = enteredPin + digit
                enteredPin = candidate
                if (candidate.length == pinLength) {
                    val ok = onVerifyPin(candidate)
                    if (!ok) {
                        localError = "Incorrect PIN code. Please try again."
                        enteredPin = ""
                    }
                }
            }
        }

        val headerAndBiometricBlock: @Composable () -> Unit = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = if (isLandscapeCompact) Modifier.fillMaxWidth() else Modifier,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_gurda_saathi_logo_1797157922195),
                    contentDescription = "Gurda Saathi logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(if (isLandscapeCompact) 52.dp else 64.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
                Spacer(Modifier.height(if (isLandscapeCompact) 8.dp else 12.dp))
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.biometric_prompt_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (hasPinConfigured && hasBiometricAvailable) {
                        "Enter your PIN code or use fingerprint to unlock"
                    } else if (hasPinConfigured) {
                        "Enter your ${pinLength}-digit PIN code to unlock"
                    } else {
                        stringResource(R.string.biometric_prompt_subtitle)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                if (!displayError.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = displayError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }

                if (hasPinConfigured) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(pinLength.coerceIn(4, 6)) { index ->
                            val filled = index < enteredPin.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (filled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                            )
                        }
                    }
                }

                if (hasBiometricAvailable && isLandscapeCompact) {
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            localError = null
                            onRequestFingerprint()
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("unlock_biometric_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.size(8.dp))
                        Text("Fingerprint")
                    }
                }
            }
        }

        val keypadBlock: @Composable () -> Unit = {
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("CLR", "0", "DEL"),
            )
            val keyWidth = if (isLandscapeCompact) 66.dp else 74.dp
            val keyHeight = if (isLandscapeCompact) 48.dp else 52.dp

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                rows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        row.forEach { key ->
                            FilledTonalButton(
                                onClick = {
                                    when (key) {
                                        "CLR" -> {
                                            localError = null
                                            enteredPin = ""
                                        }
                                        "DEL" -> {
                                            localError = null
                                            if (enteredPin.isNotEmpty()) {
                                                enteredPin = enteredPin.dropLast(1)
                                            }
                                        }
                                        else -> appendDigit(key)
                                    }
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .size(width = keyWidth, height = keyHeight)
                                    .testTag("pin_key_$key"),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text(
                                    text = when (key) {
                                        "CLR" -> "Clear"
                                        "DEL" -> "⌫"
                                        else -> key
                                    },
                                    maxLines = 1,
                                    style = if (key.length == 1) MaterialTheme.typography.titleMedium
                                    else MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier.widthIn(max = if (isLandscapeCompact) 660.dp else 440.dp),
            ) {
                if (isLandscapeCompact) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            headerAndBiometricBlock()
                        }
                        keypadBlock()
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        headerAndBiometricBlock()
                        if (hasPinConfigured) {
                            Spacer(Modifier.height(16.dp))
                            keypadBlock()
                        }
                        if (hasBiometricAvailable) {
                            Spacer(Modifier.height(18.dp))
                            Button(
                                onClick = {
                                    localError = null
                                    onRequestFingerprint()
                                },
                                modifier = Modifier
                                    .height(50.dp)
                                    .testTag("unlock_biometric_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(Modifier.size(8.dp))
                                Text("Unlock with Fingerprint")
                            }
                        }
                    }
                }
            }
        }
    }
}
